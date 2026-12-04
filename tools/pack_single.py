import os
import sys
from pathlib import Path
from pyuepak.pak import PakFile
from pyuepak.version import PakVersion

sys.stdout.reconfigure(encoding='utf-8')

in_dir = Path(r"d:\Dự án Việt Hóa WuWa\latest_en")
out_pak = Path(r"d:\Dự án Việt Hóa WuWa\test_single.pak")

pak = PakFile()
pak.set_version(PakVersion.V12)
pak.set_mount_point("../../../")

# Only 1 file: lang_accesspath.db
single_file = in_dir / "Client" / "Content" / "Aki" / "ConfigDB" / "en" / "lang_accesspath.db"
rel = single_file.relative_to(in_dir).as_posix()
with open(single_file, "rb") as f:
    pak.add_file(rel, f.read())

pak.write(str(out_pak))
print(f"Packed 1 file into {out_pak.name}")
