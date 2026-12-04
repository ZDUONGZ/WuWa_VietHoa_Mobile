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

def read_pak_files(remote_path):
    # Get size
    cmd = ["adb", "shell", f"stat -c %s '{remote_path}'"]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        print(f"Error stat: {res.stderr}")
        return []
    size = int(res.stdout.strip())
    
    # Read footer (last 204 bytes)
    skip = size - 204
    cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={skip} count=204 2>/dev/null"]
    footer = subprocess.run(cmd, capture_output=True).stdout
    if len(footer) < 204:
        print(f"Footer read failed: {len(footer)} bytes")
        return []
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
    if magic != 0x5a6f12e1:
        print(f"Invalid magic: {hex(magic)}")
        return []
        
    print(f"[{remote_path.split('/')[-1]}] Size: {size/1024/1024:.1f}MB, Ver: {ver}, IdxOff: {idx_off}, IdxSz: {idx_sz}")
    
    # Read Index
    cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"]
    idx_raw = subprocess.run(cmd, capture_output=True).stdout
    if len(idx_raw) < idx_sz:
        print(f"Index read truncated: {len(idx_raw)} < {idx_sz}")
        return []
        
    if len(idx_raw) % 16 == 0:
        try: idx_raw = decrypt_aes(idx_raw, AES_KEY)
        except Exception as e: print("Decrypt err:", e)
        
    r = io.BytesIO(idx_raw)
    mlen = struct.unpack("<i", r.read(4))[0]
    mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
    entry_count = struct.unpack("<I", r.read(4))[0]
    seed = struct.unpack("<Q", r.read(8))[0]
    has_path = struct.unpack("<I", r.read(4))[0]
    if has_path: r.seek(16 + 20, io.SEEK_CUR)
    has_dir = struct.unpack("<I", r.read(4))[0]
    if not has_dir:
        print("No dir index")
        return []
    doff, dsz = struct.unpack("<QQ", r.read(16))
    
    # Read Dir Index
    cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={doff} count={dsz} 2>/dev/null"]
    dir_raw = subprocess.run(cmd, capture_output=True).stdout
    if len(dir_raw) % 16 == 0:
        try: dir_raw = decrypt_aes(dir_raw, AES_KEY)
        except Exception as e: print("Decrypt dir err:", e)
        
    dr = io.BytesIO(dir_raw)
    dir_count = struct.unpack("<I", dr.read(4))[0]
    file_paths = []
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            enc_idx = struct.unpack("<i", dr.read(4))[0]
            file_paths.append(dname.lstrip("/") + fname)
            
    print(f"  Total files in index: {len(file_paths)}")
    db_files = [f for f in file_paths if f.endswith(".db") or "configdb" in f.lower()]
    print(f"  DB files in this pak: {len(db_files)}")
    for dbf in db_files[:20]:
        print(f"    - {dbf}")
    return file_paths

for pak in [
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk0-Android_ASTC.pak",
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak"
]:
    read_pak_files(pak)
