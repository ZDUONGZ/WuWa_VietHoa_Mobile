import struct
import io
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

def unpack_pak2(pak_path, out_dir):
    print(f"📦 Đang xử lý: {pak_path}")
    with open(pak_path, "rb") as f:
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        print(f"Magic: {hex(magic)}, IdxOff: {idx_off}, IdxSz: {idx_sz}")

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

        print(f"Mount: {mount}, Total files: {entry_count}")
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
                files.append((dname + fname, enc_off))

        print(f"📋 Tìm thấy {len(files)} file trong directory index.")
        en_files = [x for x in files if x[0].startswith("en/") or "/en/" in x[0]]
        print(f"🇬🇧 Số lượng file tiếng Anh ('en/'): {len(en_files)}")

        # Đọc chi tiết từng file
        # Trong Pak V12: enc_off trỏ tới FPakEntry (53 bytes hoặc encoded trong main index)
        # Hãy xem 1 file en mẫu:
        for fn, eoff in en_files[:5]:
            print(f"  - {fn}: enc_off={eoff}")

unpack_pak2(r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak", r"d:\Dự án Việt Hóa WuWa\extracted_en_base")
