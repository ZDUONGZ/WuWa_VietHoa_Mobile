import os
import sys
import struct
import io

sys.stdout.reconfigure(encoding='utf-8')

def unpack_pak(pak_path: str, out_dir: str):
    if not os.path.exists(pak_path):
        print(f"❌ Không tìm thấy file: {pak_path}")
        return False

    os.makedirs(out_dir, exist_ok=True)
    pak_name = os.path.basename(pak_path)
    print(f"📦 Đang giải nén: {pak_name} -> {out_dir}")

    with open(pak_path, "rb") as f:
        # 1. Read footer (last 204 bytes)
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        if magic != 0x5A6F12E1:
            print(f"❌ File không phải định dạng Unreal Engine PAK (Magic: {hex(magic)})")
            return False

        # 2. Read main index header
        f.seek(idx_off)
        idx_data = f.read(idx_sz)
        r = io.BytesIO(idx_data)

        # Mount point
        mlen = struct.unpack("<i", r.read(4))[0]
        mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        entry_count = struct.unpack("<I", r.read(4))[0]
        path_hash_seed = struct.unpack("<Q", r.read(8))[0]

        has_path = struct.unpack("<I", r.read(4))[0]
        if has_path:
            poff, psz = struct.unpack("<QQ", r.read(16))
            r.seek(20, io.SEEK_CUR)

        has_dir = struct.unpack("<I", r.read(4))[0]
        if not has_dir:
            print("❌ Không tìm thấy bảng mục lục thư mục (full directory index)")
            return False

        dir_off, dir_sz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR)

        # 3. Read directory index to get exact relative file paths in order
        f.seek(dir_off)
        dir_bytes = f.read(dir_sz)
        dr = io.BytesIO(dir_bytes)
        dir_count = struct.unpack("<I", dr.read(4))[0]

        file_paths = []
        for _ in range(dir_count):
            dlen = struct.unpack("<i", dr.read(4))[0]
            dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
            fcount = struct.unpack("<I", dr.read(4))[0]
            for _ in range(fcount):
                flen = struct.unpack("<i", dr.read(4))[0]
                fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
                enc_off = struct.unpack("<i", dr.read(4))[0]
                file_paths.append(dname + fname)

        print(f"📋 Tìm thấy {len(file_paths)} files trong mục lục index.")

        # 4. Extract all files sequentially using 53-byte FPakEntry headers
        f.seek(0)
        pos = 0
        extracted_count = 0

        for i, rel_path in enumerate(file_paths):
            f.seek(pos)
            hdr = f.read(53)
            if len(hdr) < 53:
                break
            size = struct.unpack("<Q", hdr[8:16])[0]
            file_data = f.read(size)

            out_file = os.path.join(out_dir, rel_path.replace("/", os.sep))
            os.makedirs(os.path.dirname(out_file), exist_ok=True)
            with open(out_file, "wb") as out_f:
                out_f.write(file_data)

            extracted_count += 1
            pos = pos + 53 + size

    print(f"✅ Đã giải nén THÀNH CÔNG {extracted_count}/{len(file_paths)} files vào: {out_dir}\n")
    return True

if __name__ == "__main__":
    target_pak = sys.argv[1] if len(sys.argv) > 1 else r"d:\Dự án Việt Hóa WuWa\WuWaVH_HanViet_99_P.pak"
    target_out = sys.argv[2] if len(sys.argv) > 2 else r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet"
    unpack_pak(target_pak, target_out)
