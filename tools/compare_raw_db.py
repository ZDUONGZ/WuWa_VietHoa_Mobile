import os

old_path = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db"
new_path = r"d:\Dự án Việt Hóa WuWa\latest_en_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db"

with open(old_path, "rb") as f1, open(new_path, "rb") as f2:
    d1 = f1.read(512)
    d2 = f2.read(512)
    print("Old size:", os.path.getsize(old_path), "New size:", os.path.getsize(new_path))
    print("Old first 64:", d1[:64].hex())
    print("New first 64:", d2[:64].hex())
    matches = sum(1 for a, b in zip(d1, d2) if a == b)
    print(f"Matching bytes in first 512: {matches}/512")
