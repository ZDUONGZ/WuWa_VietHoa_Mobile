pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
with open(pak_path, "rb") as f:
    for off in [0, 86069, 106602, 118943]:
        f.seek(off)
        header = f.read(53)
        print(f"Offset {off} header hex: {header[:32].hex()}")
        # Check SQLite header: "SQLite format 3\000" = 53514c69746520666f726d6174203300
        # In pak, header might be 53 bytes FPakEntry or raw data
        idx = header.find(b"SQLite format 3")
        print(f"  SQLite header found at rel pos: {idx}")
