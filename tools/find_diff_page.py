import sys
sys.stdout.reconfigure(encoding='utf-8')

old_path = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db"
new_path = r"d:\Dự án Việt Hóa WuWa\latest_en_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db"

with open(old_path, "rb") as f1, open(new_path, "rb") as f2:
    page = 0
    while True:
        p1 = f1.read(4096)
        p2 = f2.read(4096)
        if not p1 or not p2:
            break
        diffs = sum(1 for a, b in zip(p1, p2) if a != b)
        print(f"Page {page} (offset {page*4096}): diffs={diffs}")
        if diffs > 0 and page == 0:
            print("  Page 0 diff positions:")
            for idx in range(len(p1)):
                if p1[idx] != p2[idx]:
                    print(f"    Byte {idx}: old={hex(p1[idx])}, new={hex(p2[idx])}")
        page += 1
