import os
import sys
from pathlib import Path
from pyuepak.pak import PakFile
from pyuepak.version import PakVersion

sys.stdout.reconfigure(encoding='utf-8')

clean_names = set(os.listdir(r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en"))

in_dir = Path(r"d:\Dự án Việt Hóa WuWa\latest_en")
out_pak = Path(r"d:\Dự án Việt Hóa WuWa\test_100_plus_multitext.pak")

pak = PakFile()
pak.set_version(PakVersion.V12)
pak.set_mount_point("../../../")

files = []
# 100 clean + lang_multi_text.db
targets = clean_names | {"lang_multi_text.db"}

for fname in targets:
    p = in_dir / "Client" / "Content" / "Aki" / "ConfigDB" / "en" / fname
    if p.exists():
        rel = p.relative_to(in_dir).as_posix()
        with open(p, "rb") as f:
            pak.add_file(rel, f.read())
        files.append(fname)

pak.write(str(out_pak))
print(f"Packed {len(files)} databases into {out_pak.name} ({out_pak.stat().st_size / 1024 / 1024:.2f} MB)")
