import struct

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
with open(pak_path, "rb") as f:
    pos = 0
    for i in range(10):
        f.seek(pos)
        hdr = f.read(53)
        off, csize, usize, comp = struct.unpack("<QQQI", hdr[:28])
        sha1 = hdr[28:48].hex()
        is_enc = hdr[48]
        block_size = struct.unpack("<I", hdr[49:53])[0]
        print(f"File {i}: off={off}, csize={csize}, usize={usize}, comp={comp}, enc={is_enc}, bsz={block_size}")
        aligned = (csize + 15) & ~15 if is_enc else csize
        pos += 53 + aligned
