import struct
import io
import sqlite3
import os
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
with open(pak_path, "rb") as f:
    f.seek(0)
    hdr = f.read(53)
    off, sz, usz, comp = struct.unpack("<QQQI", hdr[:28])
    print(f"Header 0: off={off}, sz={sz}, usz={usz}, comp={comp}")
    aligned_sz = (sz + 15) & ~15
    enc_data = f.read(aligned_sz)
    dec_data = decrypt_aes(enc_data, AES_KEY)[:sz]
    print(f"Decrypted header: {dec_data[:16]}")
    
    test_db = r"d:\Dự án Việt Hóa WuWa\test_entry0.db"
    with open(test_db, "wb") as out_f:
        out_f.write(dec_data)
    
    conn = sqlite3.connect(test_db)
    cur = conn.cursor()
    cur.execute("SELECT name FROM sqlite_master WHERE type='table';")
    tables = cur.fetchall()
    print("Tables:", tables)
    cur.execute("PRAGMA integrity_check;")
    print("Integrity check:", cur.fetchall())
    conn.close()
    os.remove(test_db)
