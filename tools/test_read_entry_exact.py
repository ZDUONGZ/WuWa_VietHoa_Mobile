import struct
import io
import os
import sys
from pyuepak.file_io import Reader
from pyuepak.version import PakVersion
from pyuepak.utils import COMPRESSION
from pyuepak.entry import Entry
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
    f.seek(-204, 2)
    footer = f.read(204)
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
    print(f"Pak Version: {ver}")

    f.seek(idx_off)
    cipher = Cipher(algorithms.AES(AES_KEY), modes.ECB(), backend=default_backend())
    dec = cipher.decryptor()
    raw_idx = dec.update(f.read(idx_sz)) + dec.finalize()

    r = Reader(raw_idx)
    mount = r.string()
    entry_count = r.uint32()
    seed = r.uint64()
    print(f"Mount: {mount}, Count: {entry_count}")

    has_path = r.uint32()
    if has_path:
        r.uint64(); r.uint64(); r.sha1()

    has_dir = r.uint32()
    doff = r.uint64()
    dsz = r.uint64()
    r.sha1()

    encoded_len = r.int32()
    print(f"encoded_len: {encoded_len} (expect {entry_count * 13})")
    encoded_bytes = r.read(encoded_len)

    # Read directory index
    f.seek(doff)
    dec = cipher.decryptor()
    raw_dir = dec.update(f.read(dsz)) + dec.finalize()
    dr = Reader(raw_dir)
    dir_count = dr.uint32()

    files = {}
    for _ in range(dir_count):
        dname = dr.string().strip("/")
        if dname: dname += "/"
        fcount = dr.uint32()
        for _ in range(fcount):
            fname = dr.string()
            enc_idx = dr.int32()
            files[dname + fname] = enc_idx

    print(f"Total files in directory: {len(files)}")
    
    # Check en/lang_role.db
    target = "en/lang_role.db"
    if target in files:
        enc_idx = files[target]
        print(f"Found {target} at enc_idx={enc_idx}")
        # Parse entry
        chunk = encoded_bytes[enc_idx : enc_idx + 13]
        print(f"13 bytes: {chunk.hex()}")
        val = struct.unpack("<I", chunk[:4])[0]
        off = struct.unpack("<I", chunk[9:13])[0]
        mid = chunk[4:9]
        print(f"val=0x{val:08x}, mid={mid.hex()}, off={off}")
        f.seek(off)
        hdr = f.read(53)
        foff, csz, usz, comp = struct.unpack("<QQQI", hdr[:28])
        sha1 = hdr[28:48].hex()
        is_enc = hdr[48]
        bsz = struct.unpack("<I", hdr[49:53])[0]
        print(f"File Header: foff={foff}, csz={csz}, usz={usz}, comp={comp}, is_enc={is_enc}, bsz={bsz}")
        aligned_sz = (csz + 15) & ~15
        enc_data = f.read(aligned_sz)
        dec_data = decrypt_aes(enc_data, AES_KEY)[:usz]
        print(f"Decrypted: len={len(dec_data)}, header={dec_data[:16]}")
        test_out = r"d:\Dự án Việt Hóa WuWa\test_lang_role.db"
        with open(test_out, "wb") as out:
            out.write(dec_data)
        print("Wrote test_lang_role.db successfully, size:", len(dec_data))
        sys.exit(0)

        # Now read file from pak
        pak_reader = Reader(f)
        data = entry.read_file(pak_reader, PakVersion.V11, AES_KEY)
        print(f"Data read: {len(data)} bytes, Header: {data[:16]}")
        
        # Test SQLite
        import sqlite3
        test_out = r"d:\Dự án Việt Hóa WuWa\test_lang_role.db"
        with open(test_out, "wb") as out:
            out.write(data)
        
        try:
            conn = sqlite3.connect(test_out)
            c = conn.cursor()
            c.execute("SELECT name FROM sqlite_master WHERE type='table';")
            print("Tables:", c.fetchall())
            c.execute("PRAGMA integrity_check;")
            print("Integrity:", c.fetchall())
            conn.close()
            print("🎉 SUCCESS!! SQLite DB is valid!")
        except Exception as e:
            print("❌ SQLite Error:", e)
        finally:
            if os.path.exists(test_out):
                os.remove(test_out)
