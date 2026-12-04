import subprocess
import struct
import io
import os
import sys
import sqlite3
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

remote_path = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak"

# Read index of pakchunk1
idx_off = 251570797
idx_sz = 89424
cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"]
idx_raw = decrypt_aes(subprocess.run(cmd, capture_output=True).stdout, AES_KEY)
r = io.BytesIO(idx_raw)
mlen = struct.unpack('<i', r.read(4))[0]
mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
entry_count = struct.unpack('<I', r.read(4))[0]
seed = struct.unpack('<Q', r.read(8))[0]
has_path = struct.unpack('<I', r.read(4))[0]
if has_path: r.seek(16 + 20, io.SEEK_CUR)
has_dir = struct.unpack('<I', r.read(4))[0]
doff, dsz = struct.unpack('<QQ', r.read(16))

cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={doff} count={dsz} 2>/dev/null"]
dir_raw = decrypt_aes(subprocess.run(cmd, capture_output=True).stdout, AES_KEY)
dr = io.BytesIO(dir_raw)
dir_count = struct.unpack('<I', dr.read(4))[0]

entries = []
for _ in range(dir_count):
    dlen = struct.unpack('<i', dr.read(4))[0]
    dname = dr.read(abs(dlen)).decode('utf-8', errors='ignore').rstrip('\x00')
    fcount = struct.unpack('<I', dr.read(4))[0]
    for _ in range(fcount):
        flen = struct.unpack('<i', dr.read(4))[0]
        fname = dr.read(abs(flen)).decode('utf-8', errors='ignore').rstrip('\x00')
        enc_idx = struct.unpack('<i', dr.read(4))[0]
        entries.append((dname.lstrip('/') + fname, enc_idx))

print(f"Total files in pakchunk1: {len(entries)}")
# Find offset of enc_idx in idx_raw
# In UE4 FPakEntry:
# Offset (8), Size (8), UncompressedSize (8), CompressionMethod (4), Hash (20), CompressionBlocks (array), Encrypted (1), BlockSize (4)
# Let's inspect the first entry
for fpath, idx in entries:
    if "lang_hot_patch" in fpath:
        print(f"Target: {fpath}, idx={idx}")
