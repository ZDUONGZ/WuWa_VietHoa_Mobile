import os
import sys
from pyuepak.pak import PakFile
from pyuepak.utils import COMPRESSION

sys.stdout.reconfigure(encoding='utf-8')

KEY = "0x6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E"
pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
out_dir = r"d:\Dự án Việt Hóa WuWa\latest_en_extracted\Client\Content\Aki\ConfigDB\en"

os.makedirs(out_dir, exist_ok=True)

print("📦 Đang mở và giải mã pakchunk2...")
pak = PakFile()
pak.set_key(KEY)

# Manually read footer and fix compressions before reading index
pak.reader.reopen()
pak.reader = pak.reader.__class__(pak_path)
pak._footer.read(pak.reader)
# Fix compressions list:
pak._footer.compresion = [COMPRESSION.NONE, COMPRESSION.OODLE, COMPRESSION.ZLIB]
print("Fixed footer compressions:", pak._footer.compresion)

pak.version = pak._footer.version
pak._index.read(pak.reader, pak._footer, pak.key)
pak.reader.close()

all_files = pak.list_files()
print(f"📋 Tổng số file trong mục lục: {len(all_files)}")

en_files = [f for f in all_files if f.startswith("en/") or "/en/" in f]
print(f"🇬🇧 Số lượng file tiếng Anh ('en/'): {len(en_files)}")

extracted = 0
for rel_path in en_files:
    fname = os.path.basename(rel_path)
    target_path = os.path.join(out_dir, fname)
    try:
        data = pak.read_file(rel_path)
        with open(target_path, "wb") as f:
            f.write(data)
        extracted += 1
        if extracted <= 5 or extracted % 20 == 0:
            print(f"  -> Trích xuất: {fname} ({len(data)} bytes)")
    except Exception as e:
        print(f"  ❌ Lỗi giải nén {fname}: {e}")

print(f"\n🎉 HOÀN THÀNH: Đã trích xuất {extracted}/{len(en_files)} file SQLite tiếng Anh vào:\n{out_dir}")
