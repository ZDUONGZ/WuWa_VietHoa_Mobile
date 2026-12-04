import subprocess
import struct
import io
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

# Check all paks in Saved/Resources/3.7.0/Resource/Base/ and 3.7.18/
cmd = ["adb", "shell", "find /sdcard/Android/data/com.kurogame.wutheringwaves.global/files/ -name '*.pak'"]
res = subprocess.run(cmd, capture_output=True, text=True)
all_paks = [p.strip() for p in res.stdout.splitlines() if p.strip()]

print(f"Total paks found: {len(all_paks)}")

# We want to find which pak has lang_multi_text.db
for remote_path in all_paks:
    fname = remote_path.split("/")[-1]
    if "Video" in remote_path or "WuWa" in fname: continue
    
    # Check size
    cmd_sz = ["adb", "shell", f"stat -c %s '{remote_path}'"]
    out_sz = subprocess.run(cmd_sz, capture_output=True, text=True).stdout.strip()
    if not out_sz.isdigit(): continue
    size = int(out_sz)
    if size < 1000000: continue # Skip small paks < 1MB
    
    skip = size - 204
    cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={skip} count=204 2>/dev/null"]
    footer = subprocess.run(cmd, capture_output=True).stdout
    if len(footer) < 204: continue
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
    if magic != 0x5a6f12e1 or idx_sz > 5000000: continue
    
    cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"]
    idx_raw = subprocess.run(cmd, capture_output=True).stdout
    if len(idx_raw) < idx_sz: continue
    if len(idx_raw) % 16 == 0:
        try: idx_raw = decrypt_aes(idx_raw, AES_KEY)
        except: pass
    
    r = io.BytesIO(idx_raw)
    try:
        mlen = struct.unpack('<i', r.read(4))[0]
        mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
        entry_count = struct.unpack('<I', r.read(4))[0]
        seed = struct.unpack('<Q', r.read(8))[0]
        has_path = struct.unpack('<I', r.read(4))[0]
        if has_path: r.seek(16 + 20, io.SEEK_CUR)
        has_dir = struct.unpack('<I', r.read(4))[0]
        doff, dsz = struct.unpack('<QQ', r.read(16))
        
        cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={doff} count={dsz} 2>/dev/null"]
        dir_raw = subprocess.run(cmd, capture_output=True).stdout
        if len(dir_raw) % 16 == 0:
            try: dir_raw = decrypt_aes(dir_raw, AES_KEY)
            except: pass
        dr = io.BytesIO(dir_raw)
        dir_count = struct.unpack('<I', dr.read(4))[0]
        has_multi = False
        for _ in range(dir_count):
            dlen = struct.unpack('<i', dr.read(4))[0]
            dname = dr.read(abs(dlen)).decode('utf-8', errors='ignore').rstrip('\x00')
            fcount = struct.unpack('<I', dr.read(4))[0]
            for _ in range(fcount):
                flen = struct.unpack('<i', dr.read(4))[0]
                fn = dr.read(abs(flen)).decode('utf-8', errors='ignore').rstrip('\x00')
                dr.seek(4, io.SEEK_CUR)
                if "multi_text" in fn:
                    has_multi = True
                    print(f"🎯 FOUND {dname}{fn} in {fname} ({remote_path})!")
        if has_multi:
            break
    except Exception as e:
        pass
