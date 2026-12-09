#!/usr/bin/env python3
"""
Kuro Games UE4 Pak packer for WuWa Android 3.8+ (Global).

Official Kuro Android .pak differences from vanilla UE4 / pyuepak:
1. Primary index (bEncryptedIndex=1), PathHashIndex, and DirectoryIndex are AES-256-ECB encrypted.
2. EncodedPakEntries uses 13 bytes per entry instead of 12:
   <IBII = (flags, kuro_byte, uncompressed_size, offset) — SIZE comes before OFFSET!
   - ConfigDB (.db): flags=0xF0000000, kuro_byte=0x02, inline hdr_flag=0x09, first 2048 bytes AES-ECB encrypted.
   - Normal assets (.ufont, etc.): flags=0xE0000000, kuro_byte=0x00, inline hdr_flag=0x00, unencrypted.
"""

from __future__ import annotations

import hashlib
import shutil
import struct
import sys
from collections import defaultdict
from pathlib import Path

from cryptography.hazmat.backends import default_backend
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from pyuepak.utils import fnv64_path, split_path_child

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

ROOT = Path(__file__).resolve().parent.parent
RELEASE_DIR = ROOT / "release_files"
ASSETS_FONTS_DIR = ROOT / "app" / "src" / "main" / "assets" / "fonts"
RES_FONT_DIR = ROOT / "app" / "src" / "main" / "res" / "font"

AES_KEY = bytes.fromhex("6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E")
PAK_MAGIC = 0x5A6F12E1
DEFAULT_SEED = 0x739046A4


def aes_ecb_encrypt(data: bytes) -> bytes:
    assert len(data) % 16 == 0, f"AES-ECB input must be 16-byte aligned, got {len(data)}"
    cipher = Cipher(algorithms.AES(AES_KEY), modes.ECB(), backend=default_backend())
    enc = cipher.encryptor()
    return enc.update(data) + enc.finalize()


def aes_ecb_decrypt(data: bytes) -> bytes:
    assert len(data) % 16 == 0, f"AES-ECB input must be 16-byte aligned, got {len(data)}"
    cipher = Cipher(algorithms.AES(AES_KEY), modes.ECB(), backend=default_backend())
    dec = cipher.decryptor()
    return dec.update(data) + dec.finalize()


def encrypt_kuro_db_2048(data: bytes) -> bytes:
    """Encrypts first 2048 bytes with Kuro's AES-ECB key (matching pakchunk2 ConfigDB format)."""
    if len(data) <= 2048:
        aligned = (len(data) + 15) & ~15
        enc = aes_ecb_encrypt(data.ljust(aligned, b"\x00"))
        return enc[: len(data)]
    return aes_ecb_encrypt(data[:2048]) + data[2048:]


def _fstring(text: str) -> bytes:
    raw = text.encode("utf-8") + b"\x00"
    return struct.pack("<i", len(raw)) + raw


def write_kuro_pak(
    entries: list[tuple[str, bytes, bool]],
    out_path: Path,
    mount_point: str,
) -> None:
    """
    entries: list of (rel_path, plain_bytes, is_kuro_db)
    """
    buf = bytearray()
    meta: list[tuple[str, int, int, int, int]] = []

    for rel_path, plain_bytes, is_kuro_db in entries:
        payload = encrypt_kuro_db_2048(plain_bytes) if is_kuro_db else plain_bytes
        flags = 0xF0000000 if is_kuro_db else 0xE0000000
        kuro_b4 = 0x02 if is_kuro_db else 0x00
        hdr_flag = 0x09 if is_kuro_db else 0x00

        offset = len(buf)
        size = len(payload)
        assert size <= 0xFFFFFFFF and offset <= 0xFFFFFFFF, "32-bit encoded pak entry overflow"

        sha1 = hashlib.sha1(payload).digest()
        inline_hdr = struct.pack("<QQQI", 0, size, size, 0) + sha1 + struct.pack("<BI", hdr_flag, 0)
        assert len(inline_hdr) == 53
        buf.extend(inline_hdr)
        buf.extend(payload)
        meta.append((rel_path, offset, size, flags, kuro_b4))

    enc_entries = bytearray()
    entry_offsets: list[tuple[str, int]] = []
    for rel_path, offset, size, flags, kuro_b4 in meta:
        eo = len(enc_entries)
        entry_offsets.append((rel_path, eo))
        enc_entries.extend(struct.pack("<IBII", flags, kuro_b4, size, offset))

    phi = bytearray(struct.pack("<I", len(entry_offsets)))
    for rel_path, eo in entry_offsets:
        phi.extend(struct.pack("<QI", fnv64_path(rel_path, DEFAULT_SEED), eo))
    phi.extend(struct.pack("<I", 0))

    fdi_map: dict[str, dict[str, int]] = defaultdict(dict)
    for rel_path, eo in entry_offsets:
        cur = rel_path
        while True:
            split = split_path_child(cur)
            if split is None:
                break
            parent, _ = split
            cur = parent
            fdi_map.setdefault(parent, {})
        parent, fname = split_path_child(rel_path)
        fdi_map[parent][fname] = eo

    fdi = bytearray(struct.pack("<I", len(fdi_map)))
    for dname, files in fdi_map.items():
        fdi.extend(_fstring(dname))
        fdi.extend(struct.pack("<I", len(files)))
        for fname, eo in files.items():
            fdi.extend(_fstring(fname))
            fdi.extend(struct.pack("<i", eo))

    phi_disk = bytes(phi).ljust((len(phi) + 15) & ~15, b"\x00")
    fdi_disk = bytes(fdi).ljust((len(fdi) + 15) & ~15, b"\x00")
    phi_sha1 = hashlib.sha1(phi_disk).digest()
    fdi_sha1 = hashlib.sha1(fdi_disk).digest()
    phi_enc = aes_ecb_encrypt(phi_disk)
    fdi_enc = aes_ecb_encrypt(fdi_disk)

    idx_offset = len(buf)
    mp_bytes = _fstring(mount_point)
    idx_plain_len = len(mp_bytes) + 4 + 8 + 40 + 40 + 4 + len(enc_entries) + 4
    idx_disk_len = (idx_plain_len + 15) & ~15

    phi_offset = idx_offset + idx_disk_len
    fdi_offset = phi_offset + len(phi_enc)

    idx = bytearray()
    idx.extend(mp_bytes)
    idx.extend(struct.pack("<IQ", len(meta), DEFAULT_SEED))
    idx.extend(struct.pack("<IQQ", 1, phi_offset, len(phi_enc)))
    idx.extend(phi_sha1)
    idx.extend(struct.pack("<IQQ", 1, fdi_offset, len(fdi_enc)))
    idx.extend(fdi_sha1)
    idx.extend(struct.pack("<i", len(enc_entries)))
    idx.extend(enc_entries)
    idx.extend(struct.pack("<I", 0))
    assert len(idx) == idx_plain_len

    idx_disk = bytes(idx).ljust(idx_disk_len, b"\x00")
    idx_sha1 = hashlib.sha1(idx_disk).digest()
    idx_enc = aes_ecb_encrypt(idx_disk)

    buf.extend(idx_enc)
    buf.extend(phi_enc)
    buf.extend(fdi_enc)

    footer = bytearray()
    footer.extend(b"\x00" * 16)
    footer.extend(struct.pack("<BIIQQ", 1, PAK_MAGIC, 12, idx_offset, len(idx_enc)))
    footer.extend(idx_sha1)
    footer.extend(b"\x00" * (32 * 5))
    assert len(footer) == 221
    buf.extend(footer)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_bytes(buf)


def verify_kuro_pak(pak_path: Path, expected_count: int, expected_kuro_b4: int) -> None:
    raw = pak_path.read_bytes()
    pos = len(raw) - 221 + 17
    b_enc = raw[pos - 1]
    magic, ver, ioff, isz = struct.unpack("<IIQQ", raw[pos : pos + 24])
    assert b_enc == 1 and magic == PAK_MAGIC and ver == 12
    idx = aes_ecb_decrypt(raw[ioff : ioff + isz])
    ml = struct.unpack("<i", idx[:4])[0]
    off = 4 + abs(ml)
    ecnt, _ = struct.unpack("<IQ", idx[off : off + 12])
    assert ecnt == expected_count, f"{pak_path.name}: expected {expected_count}, got {ecnt}"
    elen = struct.unpack("<i", idx[-4 - 13 * ecnt - 4 : -4 - 13 * ecnt])[0] if False else None
    # Verify last 13*ecnt + 4 bytes before trailing uint32(0)
    tail_idx = idx[:].rstrip(b"\x00")
    # parse exact
    p = off + 12
    p += 4 + 36  # phi
    p += 4 + 36  # fdi
    elen = struct.unpack("<i", idx[p : p + 4])[0]
    assert elen == 13 * ecnt, f"Unexpected encoded bytes len {elen} != {13 * ecnt}"
    eb = idx[p + 4 : p + 4 + elen]
    for i in range(ecnt):
        fl, b4, sz, eoff = struct.unpack("<IBII", eb[i * 13 : (i + 1) * 13])
        assert b4 == expected_kuro_b4
        hdr = raw[eoff : eoff + 53]
        _, csz, usz, comp = struct.unpack("<QQQI", hdr[:28])
        assert csz == sz and usz == sz and comp == 0
        if expected_kuro_b4 == 0x02:
            pay = raw[eoff + 53 : eoff + 53 + min(sz, 16)]
            assert aes_ecb_decrypt(pay[:16])[:15] == b"SQLite format 3"


def pack_configdb(src_dir: Path, out_pak: Path) -> None:
    db_files = sorted(src_dir.glob("*.db"))
    assert len(db_files) > 0, f"No .db files in {src_dir}"
    entries = [(f"en/{f.name}", f.read_bytes(), True) for f in db_files]
    write_kuro_pak(entries, out_pak, mount_point="../../../Client/Content/Aki/ConfigDB/")
    verify_kuro_pak(out_pak, len(db_files), 0x02)
    print(f"✅ Packed {len(db_files)} encrypted DBs -> {out_pak.name} ({out_pak.stat().st_size / 1024 / 1024:.2f} MB)")


def pack_all() -> None:
    pack_configdb(ROOT / "latest_en" / "Client" / "Content" / "Aki" / "ConfigDB" / "en", RELEASE_DIR / "WuWaVHEN_99_P.pak")
    pack_configdb(ROOT / "latest_hanviet" / "Client" / "Content" / "Aki" / "ConfigDB" / "en", RELEASE_DIR / "WuWaVHHanViet_99_P.pak")

    font_specs = [
        ("Font_BeVietnamPro_100_P.pak", RES_FONT_DIR / "be_vietnam_pro_medium.ttf", True),
        ("Font_Gloria_100_P.pak", ASSETS_FONTS_DIR / "SVN-Gloria-Hallelujah.otf", True),
        ("Font_Montserrat_100_P.pak", RES_FONT_DIR / "montserrat_medium.otf", True),
        ("Font_Brunette_100_P.pak", ASSETS_FONTS_DIR / "SVN-Brunette.otf", False),
        ("Font_Heathergreen_100_P.pak", ASSETS_FONTS_DIR / "SVN-Heathergreen.otf", False),
    ]
    for pak_name, font_src, bundle in font_specs:
        out_pak = RELEASE_DIR / pak_name
        write_kuro_pak(
            [("Aki/UI/Framework/LGUI/Font/LaguSansBold.ufont", font_src.read_bytes(), False)],
            out_pak,
            mount_point="../../../Client/Content/",
        )
        verify_kuro_pak(out_pak, 1, 0x00)
        print(f"✅ Packed font -> {pak_name} ({out_pak.stat().st_size / 1024:.1f} KB)")
        if bundle:
            shutil.copy2(out_pak, ASSETS_FONTS_DIR / pak_name)


if __name__ == "__main__":
    pack_all()
