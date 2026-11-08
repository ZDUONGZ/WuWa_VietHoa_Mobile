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

def read_remote_pak_fonts(remote_path):
    # get file size
    cmd = f'adb shell "stat -c %s \\"{remote_path}\\""'
    res = subprocess.run(cmd, shell=True, capture_output=True, text=True)
    if res.returncode != 0 or not res.stdout.strip().isdigit():
        return
    size = int(res.stdout.strip())
    if size < 204:
        return
    
    # read last 204 bytes
    cmd = f'adb shell "tail -c 204 \\"{remote_path}\\""'
    # tail on binary might have newline issues, better use dd:
    skip = size - 204
    cmd = f'adb shell "dd if=\\"{remote_path}\\" bs=1 skip={skip} count=204 2>/dev/null"'
    raw_footer = subprocess.run(cmd, shell=True, capture_output=True).stdout
    if len(raw_footer) < 204:
        return
    raw_footer = raw_footer[-204:]
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", raw_footer[:24])
    if magic != 0x5a6f12e1:
        return
    
    # read index
    cmd = f'adb shell "dd if=\\"{remote_path}\\" bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"'
    idx_bytes = subprocess.run(cmd, shell=True, capture_output=True).stdout
    if len(idx_bytes) % 16 == 0:
        try:
            idx_bytes = decrypt_aes(idx_bytes, AES_KEY)
        except Exception:
            pass
    r = io.BytesIO(idx_bytes)
    mlen = struct.unpack("<i", r.read(4))[0]
    mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
    entry_count = struct.unpack("<I", r.read(4))[0]
    r.read(8) # seed
    has_path = struct.unpack("<I", r.read(4))[0]
    if has_path:
        poff, psz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR)
    has_dir = struct.unpack("<I", r.read(4))[0]
    if not has_dir:
        return
    doff, dsz = struct.unpack("<QQ", r.read(16))
    
    # read directory
    cmd = f'adb shell "dd if=\\"{remote_path}\\" bs=1 skip={doff} count={dsz} 2>/dev/null"'
    dir_bytes = subprocess.run(cmd, shell=True, capture_output=True).stdout
    if len(dir_bytes) % 16 == 0:
        try:
            dir_bytes = decrypt_aes(dir_bytes, AES_KEY)
        except Exception:
            pass
    dr = io.BytesIO(dir_bytes)
    dir_count = struct.unpack("<I", dr.read(4))[0]
    found = []
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            enc_off = struct.unpack("<i", dr.read(4))[0]
            full = mount + dname + fname
            lower = full.lower()
            if "font" in lower or lower.endswith(".ttf") or lower.endswith(".otf"):
                found.append(full)
    if found:
        print(f"🎯 {remote_path}: {len(found)} fonts!")
        for x in found:
            print(f"   {x}")
    else:
        print(f"  {remote_path.split('/')[-1]}: {entry_count} files, 0 fonts")

paks = [
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk0-Android_ASTC.pak",
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk108-Android_ASTC.pak",
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk3-Android_ASTC.pak",
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak",
    "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk41-Android_ASTC.pak"
]

for p in paks:
    read_remote_pak_fonts(p)
