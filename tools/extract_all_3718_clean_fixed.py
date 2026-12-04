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

def unpack_pak2_en_fixed(pak_path: str, out_dir: str):
    if not os.path.exists(pak_path):
        print(f"❌ Không tìm thấy file: {pak_path}")
        return False

    os.makedirs(out_dir, exist_ok=True)
    pak_name = os.path.basename(pak_path)
    print(f"📦 Đang giải nén và giải mã chuẩn 2048-bytes từ: {pak_name}")

    with open(pak_path, "rb") as f:
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        if magic != 0x5a6f12e1:
            print(f"❌ Magic không hợp lệ: {hex(magic)}")
            return False

        f.seek(idx_off)
        raw_idx = decrypt_aes(f.read(idx_sz), AES_KEY)
        r = io.BytesIO(raw_idx)
        mlen = struct.unpack("<i", r.read(4))[0]
        mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        entry_count = struct.unpack("<I", r.read(4))[0]
        seed = struct.unpack("<Q", r.read(8))[0]

        has_path = struct.unpack("<I", r.read(4))[0]
        if has_path:
            r.seek(16 + 20, io.SEEK_CUR)

        has_dir = struct.unpack("<I", r.read(4))[0]
        doff, dsz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR)

        f.seek(doff)
        raw_dir = decrypt_aes(f.read(dsz), AES_KEY)
        dr = io.BytesIO(raw_dir)
        dir_count = struct.unpack("<I", dr.read(4))[0]

        file_paths = []
        for _ in range(dir_count):
            dlen = struct.unpack("<i", dr.read(4))[0]
            dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
            fcount = struct.unpack("<I", dr.read(4))[0]
            for _ in range(fcount):
                flen = struct.unpack("<i", dr.read(4))[0]
                fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
                enc_idx = struct.unpack("<i", dr.read(4))[0]
                file_paths.append(dname.lstrip("/") + fname)

        print(f"📋 Tổng số files trong mục lục: {len(file_paths)}")

        f.seek(0)
        pos = 0
        extracted_en = 0
        valid_sqlite = 0

        for rel_path in file_paths:
            f.seek(pos)
            hdr = f.read(53)
            if len(hdr) < 53:
                break
            size = struct.unpack("<Q", hdr[8:16])[0]
            aligned_size = (size + 15) & ~15
            raw_data = f.read(aligned_size)[:size]

            if rel_path.startswith("en/") or "/en/" in rel_path or (rel_path.endswith(".db") and not rel_path.startswith("zh-")):
                if rel_path.startswith("en/"):
                    # Giải mã 2048 bytes đầu nếu kích thước >= 2048
                    if len(raw_data) >= 2048:
                        p1 = decrypt_aes(raw_data[:2048], AES_KEY)
                        p2 = raw_data[2048:]
                        decrypted_file = p1 + p2
                    else:
                        aligned = (len(raw_data) + 15) & ~15
                        pad = raw_data + b"\x00" * (aligned - len(raw_data))
                        decrypted_file = decrypt_aes(pad, AES_KEY)[:len(raw_data)]

                    fname = os.path.basename(rel_path)
                    out_file = os.path.join(out_dir, fname)
                    with open(out_file, "wb") as out_f:
                        out_f.write(decrypted_file)

                    # Kiểm tra tính toàn vẹn SQLite
                    try:
                        conn = sqlite3.connect(out_file)
                        res = conn.execute("PRAGMA integrity_check;").fetchone()[0]
                        conn.close()
                        if res == "ok":
                            valid_sqlite += 1
                    except Exception:
                        pass

                    extracted_en += 1
                    if extracted_en <= 5 or extracted_en % 20 == 0:
                        print(f"  -> Trích xuất & giải mã: {fname} ({size:,} bytes)")

            pos = pos + 53 + aligned_size

    print(f"\n🎉 HOÀN THÀNH: Trích xuất {extracted_en} files tiếng Anh mới nhất ({valid_sqlite}/{extracted_en} SQLite hợp lệ) vào:\n{out_dir}")
    return True

if __name__ == "__main__":
    target_pak = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
    target_out = r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en"
    unpack_pak2_en_fixed(target_pak, target_out)
