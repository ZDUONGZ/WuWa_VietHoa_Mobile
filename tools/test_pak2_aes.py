import subprocess
import struct
import io
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

pak_path = '/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Resources/3.7.0/Resource/Base/pakchunk2-Android_ASTC.pak'
cmd = f"adb exec-out \"tail -c 204 '{pak_path}'\""
footer = subprocess.run(cmd, shell=True, capture_output=True).stdout[-204:]
magic, ver, idx_off, idx_sz = struct.unpack('<IIQQ', footer[:24])

cmd_idx = f"adb exec-out \"dd if='{pak_path}' bs=1 skip={idx_off} count={idx_sz} status=none\""
raw_idx = subprocess.run(cmd_idx, shell=True, capture_output=True).stdout
raw_idx = decrypt_aes(raw_idx, AES_KEY)
print("Decrypted raw_idx successfully!")
r = io.BytesIO(raw_idx)
mlen = struct.unpack('<i', r.read(4))[0]
mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
entry_count = struct.unpack('<I', r.read(4))[0]
seed = struct.unpack('<Q', r.read(8))[0]
print(f"Mount: {mount}, entry_count: {entry_count}, seed: {hex(seed)}")

struct.unpack('<I', r.read(4)) # has_path
struct.unpack('<I', r.read(4)) # has_dir
doff, dsz = struct.unpack('<QQ', r.read(16))
print(f"Dir index at off={doff}, sz={dsz}")

cmd_dir = f"adb exec-out \"dd if='{pak_path}' bs=1 skip={doff} count={dsz} status=none\""
raw_dir = subprocess.run(cmd_dir, shell=True, capture_output=True).stdout
raw_dir = decrypt_aes(raw_dir, AES_KEY)
dr = io.BytesIO(raw_dir)
dir_count = struct.unpack('<I', dr.read(4))[0]
dbs = []
for _ in range(dir_count):
    dlen = struct.unpack('<i', dr.read(4))[0]
    dname = dr.read(abs(dlen)).decode('utf-8', errors='ignore').rstrip('\x00')
    fcount = struct.unpack('<I', dr.read(4))[0]
    for _ in range(fcount):
        flen = struct.unpack('<i', dr.read(4))[0]
        fname = dr.read(abs(flen)).decode('utf-8', errors='ignore').rstrip('\x00')
        dr.seek(4, io.SEEK_CUR)
        fn = dname + fname
        if fn.endswith('.db'):
            dbs.append(fn)

print(f"Total DBs in pakchunk2: {len(dbs)}")
for db in dbs[:20]:
    print("  ->", db)
