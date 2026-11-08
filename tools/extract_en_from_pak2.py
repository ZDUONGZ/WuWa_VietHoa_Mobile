import struct
import io
import os
import sys
import zlib
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

def extract_pak(pak_path, out_dir):
    os.makedirs(out_dir, exist_ok=True)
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
        if has_path:
            poff, psz = struct.unpack("<QQ", r.read(16))
            r.seek(20, io.SEEK_CUR)

        has_dir = struct.unpack("<I", r.read(4))[0]
        doff, dsz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR)

        # Encoded entries buffer
        num_encoded_entries = struct.unpack("<I", r.read(4))[0]
        encoded_entries_len = struct.unpack("<I", r.read(4))[0]
        encoded_entries_bytes = r.read(encoded_entries_len)
        print(f"Num encoded entries: {num_encoded_entries}, len: {encoded_entries_len}")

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
                enc_idx = struct.unpack("<i", dr.read(4))[0]
                files.append((dname + fname, enc_idx))

        print(f"Total files in index: {len(files)}")
        en_files = [x for x in files if x[0].startswith("en/") or "/en/" in x[0]]
        print(f"English DB files: {len(en_files)}")

        # Kiểm tra cấu trúc 1 encoded entry
        er = io.BytesIO(encoded_entries_bytes)
        print("Testing first 3 encoded entries...")
        for i in range(3):
            # FPakEntry encoded in UE4.26+ (usually bit-packed or byte array)
            entry_chunk = er.read(32)
            print(f" Entry {i} (32 bytes): {entry_chunk.hex()}")

extract_pak(r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak", r"d:\Dự án Việt Hóa WuWa\extracted_en")
