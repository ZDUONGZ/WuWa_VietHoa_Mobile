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

def decrypt_kuro_file(raw_data: bytes) -> bytes:
    # Kuro Games partial encryption: only the first 2048 bytes are encrypted with AES-ECB
    if len(raw_data) <= 2048:
        aligned = (len(raw_data) + 15) & ~15
        dec = decrypt_aes(raw_data[:aligned], AES_KEY)
        return dec[:len(raw_data)]
    else:
        part1 = decrypt_aes(raw_data[:2048], AES_KEY)
        return part1 + raw_data[2048:]

def unpack_official_en(pak_path: str, out_dir: str):
    if not os.path.exists(pak_path):
        print(f"❌ File not found: {pak_path}")
        return False

    os.makedirs(out_dir, exist_ok=True)
    pak_name = os.path.basename(pak_path)
    print(f"📦 Đang giải nén 100 file database tiếng Anh từ {pak_name}...")

    with open(pak_path, "rb") as f:
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        if magic != 0x5a6f12e1:
            print("❌ Invalid pak magic!")
            return False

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

        en_files = []
        for _ in range(dir_count):
            dlen = struct.unpack("<i", dr.read(4))[0]
            dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00").strip("/")
            if dname: dname += "/"
            fcount = struct.unpack("<I", dr.read(4))[0]
            for _ in range(fcount):
                flen = struct.unpack("<i", dr.read(4))[0]
                fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
                enc_idx = struct.unpack("<i", dr.read(4))[0]
                full_path = dname + fname
                if full_path.startswith("en/"):
                    en_files.append((fname, enc_idx))

        print(f"🔍 Tìm thấy {len(en_files)} files trong thư mục en/")

        success = 0
        corrupt = 0
        for fname, enc_idx in en_files:
            chunk = encoded_bytes[enc_idx : enc_idx + 13]
            off = struct.unpack("<I", chunk[9:13])[0]
            f.seek(off)
            hdr = f.read(53)
            foff, csz, usz, comp = struct.unpack("<QQQI", hdr[:28])
            raw_data = f.read(csz)
            dec_data = decrypt_kuro_file(raw_data)

            out_path = os.path.join(out_dir, fname)
            with open(out_path, "wb") as out_f:
                out_f.write(dec_data)

            # Integrity check
            try:
                conn = sqlite3.connect(out_path)
                res = conn.execute("PRAGMA integrity_check;").fetchall()
                conn.close()
                if res and res[0][0] == "ok":
                    success += 1
                else:
                    print(f"⚠️ Warning integrity: {fname} -> {res}")
                    corrupt += 1
            except Exception as e:
                print(f"❌ Error checking {fname}: {e}")
                corrupt += 1

        print(f"\n✨ KẾT QUẢ: Đã trích xuất {success}/{len(en_files)} files hợp lệ 100% (Lỗi: {corrupt})")
        print(f"📁 Đã lưu tại: {out_dir}")
        return corrupt == 0

if __name__ == "__main__":
    target_pak = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
    target_out = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"
    unpack_official_en(target_pak, target_out)
