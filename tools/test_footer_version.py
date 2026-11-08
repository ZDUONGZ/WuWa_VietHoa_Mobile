import struct
from pyuepak.file_io import Reader
from pyuepak.footer import Footer, check_pak_version

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
r = Reader(pak_path)
ver = check_pak_version(r)
print("Detected version:", ver)

f = Footer()
f.read(r)
print("Footer version:", f.version)
print("Footer compressions:", f.compresion)
print("Footer is_encrypted:", f.is_encrypted)
r.close()
