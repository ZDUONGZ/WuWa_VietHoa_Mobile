import os
import sys
from pathlib import Path
from pyuepak.pak import PakFile
from pyuepak.version import PakVersion

sys.stdout.reconfigure(encoding='utf-8')

in_dir = Path(r"d:\Dự án Việt Hóa WuWa\latest_en")
out_pak = Path(r"d:\Dự án Việt Hóa WuWa\WuWaVHEN_NoHotpatch_99_P.pak")

print("📦 Đóng gói pak loại trừ lang_hot_patch.db và JavaScript...")
pak = PakFile()
pak.set_version(PakVersion.V12)
pak.set_mount_point("../../../")

files = [
    p for p in in_dir.rglob("*") 
    if p.is_file() 
    and "JavaScript" not in p.parts 
    and p.name != "lang_hot_patch.db"
]

for fpath in files:
    rel = fpath.relative_to(in_dir).as_posix()
    with open(fpath, "rb") as f:
        pak.add_file(rel, f.read())

pak.write(str(out_pak))
print(f"✅ Đã đóng gói {len(files)} files vào {out_pak.name} ({out_pak.stat().st_size / 1024 / 1024:.2f} MB)")
