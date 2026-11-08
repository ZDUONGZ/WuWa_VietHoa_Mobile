import sqlite3
import os
import sys
import struct
import io
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    c = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    d = c.decryptor()
    return d.update(data) + d.finalize()

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"

def decrypt_kuro_file(raw_data: bytes) -> bytes:
    if len(raw_data) <= 2048:
        aligned = (len(raw_data) + 15) & ~15
        # if raw_data is already aligned
        dec = decrypt_aes(raw_data[:aligned], AES_KEY)
        return dec[:len(raw_data)]
    else:
        part1 = decrypt_aes(raw_data[:2048], AES_KEY)
        return part1 + raw_data[2048:]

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
    seed = struct.unpack("<Q", r.read(8))[0]

    has_path = struct.unpack("<I", r.read(4))[0]
    if has_path: r.seek(16 + 20, io.SEEK_CUR)

    has_dir = struct.unpack("<I", r.read(4))[0]
    doff, dsz = struct.unpack("<QQ", r.read(16))
    r.seek(20, io.SEEK_CUR)

    encoded_len = struct.unpack("<i", r.read(4))[0]
    encoded_bytes = r.read(encoded_len)

    f.seek(doff)
    raw_dir = decrypt_aes(f.read(dsz), AES_KEY)
    dr = io.BytesIO(raw_dir)
    dir_count = struct.unpack("<I", dr.read(4))[0]

    files = []
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00").strip("/")
        if dname: dname += "/"
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            enc_idx = struct.unpack("<i", dr.read(4))[0]
            files.append((dname + fname, enc_idx))

    print(f"Total files: {len(files)}")
    test_files = [x for x in files if x[0].startswith("en/")][:5]
    
    for fpath, enc_idx in test_files:
        chunk = encoded_bytes[enc_idx : enc_idx + 13]
        off = struct.unpack("<I", chunk[9:13])[0]
        f.seek(off)
        hdr = f.read(53)
        foff, csz, usz, comp = struct.unpack("<QQQI", hdr[:28])
        raw_data = f.read(csz)
        dec_data = decrypt_kuro_file(raw_data)
        
        # Test SQLite
        test_db = r"d:\Dự án Việt Hóa WuWa\temp_test.db"
        with open(test_db, "wb") as out:
            out.write(dec_data)
        try:
            conn = sqlite3.connect(test_db)
            integ = conn.execute("PRAGMA integrity_check;").fetchall()
            tables = conn.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()
            total_rows = sum(conn.execute(f"SELECT count(*) FROM `{t[0]}`;").fetchone()[0] for t in tables)
            print(f"✅ {fpath} ({usz:,} bytes): {integ[0][0]}, {len(tables)} tables, {total_rows:,} rows")
            conn.close()
        finally:
            if os.path.exists(test_db):
                os.remove(test_db)
