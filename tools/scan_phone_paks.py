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

def adb_read_bytes(path, offset, size):
    cmd = f"adb exec-out \"dd if='{path}' bs=1 skip={offset} count={size} status=none\""
    p = subprocess.run(cmd, shell=True, capture_output=True)
    return p.stdout

def adb_read_tail(path, size=204):
    cmd = f"adb exec-out \"tail -c {size} '{path}'\""
    p = subprocess.run(cmd, shell=True, capture_output=True)
    return p.stdout

def check_remote_pak(pak_path):
    footer = adb_read_tail(pak_path, 204)
    if len(footer) < 204:
        return
    footer = footer[-204:]
    magic, ver, idx_off, idx_sz = struct.unpack('<IIQQ', footer[:24])
    if magic != 0x5a6f12e1:
        return
    is_encrypted = footer[44] != 0
    raw_idx = adb_read_bytes(pak_path, idx_off, idx_sz)
    if len(raw_idx) != idx_sz:
        return
    if is_encrypted:
        raw_idx = decrypt_aes(raw_idx, AES_KEY)

    r = io.BytesIO(raw_idx)
    mlen = struct.unpack('<i', r.read(4))[0]
    mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
    entry_count = struct.unpack('<I', r.read(4))[0]
    seed = struct.unpack('<Q', r.read(8))[0]
    has_path = struct.unpack('<I', r.read(4))[0]
    if has_path:
        r.seek(16 + 20, io.SEEK_CUR)
    has_dir = struct.unpack('<I', r.read(4))[0]
    if not has_dir:
        return
    doff, dsz = struct.unpack('<QQ', r.read(16))
    raw_dir = adb_read_bytes(pak_path, doff, dsz)
    if len(raw_dir) != dsz:
        return
    if is_encrypted:
        raw_dir = decrypt_aes(raw_dir, AES_KEY)

    dr = io.BytesIO(raw_dir)
    dir_count = struct.unpack('<I', dr.read(4))[0]
    dbs = []
    total_files = 0
    for _ in range(dir_count):
        dlen = struct.unpack('<i', dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode('utf-8', errors='ignore').rstrip('\x00')
        fcount = struct.unpack('<I', dr.read(4))[0]
        total_files += fcount
        for _ in range(fcount):
            flen = struct.unpack('<i', dr.read(4))[0]
            fname = dr.read(abs(flen)).decode('utf-8', errors='ignore').rstrip('\x00')
            dr.seek(4, io.SEEK_CUR)
            full_name = dname + fname
            if full_name.endswith('.db'):
                dbs.append(full_name)

    pak_name = pak_path.split('/')[-1]
    print(f"📦 {pak_name}: {total_files} files, {len(dbs)} DBs")
    if dbs:
        for x in dbs[:15]:
            print(f"   -> {x}")
    return dbs

if __name__ == "__main__":
    check_remote_pak("/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak")
    check_remote_pak("/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk3-Android_ASTC.pak")
    check_remote_pak("/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk108-Android_ASTC.pak")
