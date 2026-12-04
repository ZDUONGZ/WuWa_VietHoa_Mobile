import os
import sys
import shutil
import struct
import sqlite3
import tempfile
from pathlib import Path

sys.stdout.reconfigure(encoding='utf-8')

try:
    from pyuepak.pak import PakFile
    from pyuepak.version import PakVersion
except ImportError:
    print("❌ Lỗi: pyuepak chưa được cài đặt!")
    sys.exit(1)

def pack_folder(in_dir: Path, out_pak: Path, version=PakVersion.V12, mount="../../../"):
    print(f"\n📦 Đang đóng gói: {in_dir.name} -> {out_pak.name}")
    print(f"   Chuẩn: {version.name} (UE 4.26+), Mount Point: '{mount}'")
    
    pak = PakFile()
    pak.set_version(version)
    pak.set_mount_point(mount)
    
    files = sorted([p for p in in_dir.rglob("*") if p.is_file()])
    for fpath in files:
        rel = fpath.relative_to(in_dir).as_posix()
        with open(fpath, "rb") as f:
            pak.add_file(rel, f.read())
            
    out_pak.parent.mkdir(parents=True, exist_ok=True)
    pak.write(str(out_pak))
    
    size_mb = out_pak.stat().st_size / (1024 * 1024)
    print(f"✅ Đã đóng gói xong {len(files)} files -> {out_pak.name} ({size_mb:.2f} MB)")
    return len(files)

def verify_pak(pak_path: Path, expected_sample: dict):
    print(f"🔍 Kiểm tra tính toàn vẹn của: {pak_path.name}")
    with open(pak_path, "rb") as f:
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        assert magic == 0x5a6f12e1, f"Sai Magic: {hex(magic)}"
        assert ver == 12, f"Sai Version: {ver} (Cần V12)"
        print(f"   Footer hợp lệ: Magic={hex(magic)}, Ver={ver}, IdxOff={idx_off}, IdxSz={idx_sz}")
        
    pak = PakFile()
    pak.read(str(pak_path))
    files = pak.list_files()
    print(f"   Tổng số files trong pak: {len(files)}")
    
    # Check sample db content
    for rel_path, check_func in expected_sample.items():
        assert rel_path in files, f"Không tìm thấy {rel_path} trong pak!"
        data = pak.read_file(rel_path)
        with tempfile.NamedTemporaryFile(delete=False) as tmp:
            tmp.write(data)
            tmp_p = tmp.name
        conn = sqlite3.connect(tmp_p)
        check_func(conn)
        conn.close()
        os.unlink(tmp_p)
    print(f"   Kiểm tra dữ liệu mẫu: OK!")

def main():
    root = Path(r"d:\Dự án Việt Hóa WuWa")
    latest_en = root / "latest_en"
    latest_hv = root / "latest_hanviet"
    
    pak_en = root / "WuWaVHEN_99_P.pak"
    pak_en_alt = root / "WuWaVH_EN_99_P.pak"
    pak_hv = root / "WuWaVHHanViet_99_P.pak"
    pak_hv_alt = root / "WuWaVH_HanViet_99_P.pak"
    
    # 1. Pack International EN
    pack_folder(latest_en, pak_en, PakVersion.V12, "../../../")
    shutil.copy2(pak_en, pak_en_alt)
    print(f"📋 Đã nhân bản: {pak_en_alt.name}")
    
    # Verify EN
    def check_en(conn):
        cur = conn.cursor()
        cur.execute("SELECT Content FROM GuideTips WHERE Id = 21;")
        txt = cur.fetchone()[0]
        assert "Yangyang" in txt, f"Dữ liệu EN không đúng: {txt}"
        print(f"   Sample GuideTips (EN): {txt.splitlines()[0]}")
        
    verify_pak(pak_en, {"Client/Content/Aki/ConfigDB/en/lang_guide_new.db": check_en})
    
    # 2. Pack Sino-Vietnamese HanViet
    pack_folder(latest_hv, pak_hv, PakVersion.V12, "../../../")
    shutil.copy2(pak_hv, pak_hv_alt)
    print(f"📋 Đã nhân bản: {pak_hv_alt.name}")
    
    # Verify HanViet
    def check_hv(conn):
        cur = conn.cursor()
        cur.execute("SELECT Content FROM GuideTips WHERE Id = 21;")
        txt = cur.fetchone()[0]
        assert "Ương Ương" in txt, f"Dữ liệu HanViet không đúng: {txt}"
        print(f"   Sample GuideTips (Hán Việt): {txt.splitlines()[0]}")
        
    verify_pak(pak_hv, {"Client/Content/Aki/ConfigDB/en/lang_guide_new.db": check_hv})
    
    print("\n🎉 HOÀN TẤT BIÊN DỊCH VÀ XÁC MINH CẢ 2 BẢN MOD .PAK TIẾNG VIỆT 3.7.18!")

if __name__ == "__main__":
    main()
