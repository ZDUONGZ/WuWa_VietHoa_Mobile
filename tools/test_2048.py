import sqlite3
import os
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')
def decrypt_aes(data, key):
    c = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    d = c.decryptor()
    return d.update(data) + d.finalize()

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
with open(pak_path, "rb") as f:
    f.seek(139228174 + 53)
    raw = f.read(32768)

part1 = decrypt_aes(raw[:2048], AES_KEY)
part2 = raw[2048:]
full_db = part1 + part2

test_db = r"d:\Dự án Việt Hóa WuWa\test_fixed_role.db"
with open(test_db, "wb") as out:
    out.write(full_db)

conn = sqlite3.connect(test_db)
print("Integrity check:", conn.execute("PRAGMA integrity_check;").fetchall())
tables = conn.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()
print("Tables:", tables)
for t in tables:
    tname = t[0]
    count = conn.execute(f"SELECT count(*) FROM `{tname}`;").fetchone()[0]
    print(f"  Table `{tname}`: {count} rows")
conn.close()
os.remove(test_db)
