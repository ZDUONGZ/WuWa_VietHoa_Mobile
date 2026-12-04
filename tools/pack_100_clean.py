import os
import sys
from pathlib import Path
from pyuepak.pak import PakFile
from pyuepak.version import PakVersion

sys.stdout.reconfigure(encoding='utf-8')

# Pack all 100 clean databases from latest_en that belong to clean_3718_en
clean_names = set(os.listdir(r"d:\Dự án Việt Hóa WuWa\clean_3718_en\Client\Content\Aki\ConfigDB\en"))

in_dir = Path(r"d:\Dự án Việt Hóa WuWa\latest_en")
out_pak = Path(r"d:\Dự án Việt Hóa WuWa\test_100_clean.pak")

pak = PakFile()
pak.set_version(PakVersion.V12)
pak.set_mount_point("../../../")

files = []
for fname in clean_names:
    p = in_dir / "Client" / "Content" / "Aki" / "ConfigDB" / "en" / fname
    if p.exists():
        rel = p.relative_to(in_dir).as_posix()
        with open(p, "rb") as f:
            pak.add_file(rel, f.read())
        files.append(fname)

pak.write(str(out_pak))
print(f"Packed {len(files)} clean 3.7.18 databases into {out_pak.name} ({out_pak.stat().st_size / 1024 / 1024:.2f} MB)")
