import os
import sys
import sqlite3
import struct
import io
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
out_dir = r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en"
os.makedirs(out_dir, exist_ok=True)

print("1. Đang mở mục lục pakchunk2...")
with open(pak_path, "rb") as f:
    f.seek(-204, 2)
    footer = f.read(204)
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
    f.seek(idx_off)
    raw_idx = decrypt_aes(f.read(idx_sz), AES_KEY)
    r = io.BytesIO(raw_idx)
    mlen = struct.unpack("<i", r.read(4))[0]
    mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
    entry_count = struct.unpack("<I", r.read(4))[0]
    r.read(8) # seed
    has_path = struct.unpack("<I", r.read(4))[0]
    if has_path:
        poff, psz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR)
    has_dir = struct.unpack("<I", r.read(4))[0]
    doff, dsz = struct.unpack("<QQ", r.read(16))
    f.seek(doff)
    raw_dir = decrypt_aes(f.read(dsz), AES_KEY)
    dr = io.BytesIO(raw_dir)
    dir_count = struct.unpack("<I", dr.read(4))[0]

    files = []
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            enc_off = struct.unpack("<i", dr.read(4))[0]
            full_path = mount + dname + fname
            files.append((dname + fname, enc_off))

    # Read entry offsets from main index
    # After mount, count, seed, etc., entries are stored:
    # In UE4 pak V11/V12, entries are at index start or referenced by offset.
    print(f"Tổng số file: {len(files)}")
    en_files = [x for x in files if x[0].startswith("en/") or "/en/" in x[0]]
    print(f"Số file tiếng Anh: {len(en_files)}")
