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
r.seek(20, io.SEEK_CUR)

# Now r is at the start of encoded entries!
# Each entry is bitfield encoded or raw FPakEntry (V12 bitfield)
# Let's inspect the raw bytes of entries
entries_bytes = r.read()
print(f"Remaining entries bytes: {len(entries_bytes)}, entry_count: {entry_count}")

# In UE4 V12 FPakEntry bitfield:
# Let's see: size of entries_bytes / entry_count ~ 89424 / 3454 = 25 bytes per entry
# In V12:
# Flag (uint32)
# Bit 0-30: Offset
# Bit 31: Has offset 64
# etc.
# But wait! We already know the header of each file in the PAK is 53 bytes!
# In pakchunk1, files are stored sequentially!
# Let's check if we can read the header at pos 0 in pakchunk1!
