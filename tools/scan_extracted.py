import os
import sys
import struct
import io
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

def scan_pak(pak_path):
    with open(pak_path, "rb") as f:
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        if magic != 0x5a6f12e1:
            return []
        f.seek(idx_off)
        idx_bytes = f.read(idx_sz)
        if len(idx_bytes) % 16 == 0:
            try:
                idx_bytes = decrypt_aes(idx_bytes, AES_KEY)
            except Exception:
                pass
        r = io.BytesIO(idx_bytes)
        mlen = struct.unpack("<i", r.read(4))[0]
        mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        entry_count = struct.unpack("<I", r.read(4))[0]
        seed = struct.unpack("<Q", r.read(8))[0]
        has_path = struct.unpack("<I", r.read(4))[0]
        if has_path:
            poff, psz = struct.unpack("<QQ", r.read(16))
            r.seek(20, io.SEEK_CUR)
        has_dir = struct.unpack("<I", r.read(4))[0]
        doff, dsz = struct.unpack("<QQ", r.read(16))
        f.seek(doff)
        dir_bytes = f.read(dsz)
        if len(dir_bytes) % 16 == 0:
            try:
                dir_bytes = decrypt_aes(dir_bytes, AES_KEY)
            except Exception:
                pass
        dr = io.BytesIO(dir_bytes)
        dir_count = struct.unpack("<I", dr.read(4))[0]
        files = []
        for _ in range(dir_count):
            dlen = struct.unpack("<i", dr.read(4))[0]
            dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
            fcount = struct.unpack("<I", dr.read(4))[0]
            for _ in range(fcount):
                flen = struct.unpack("<i", dr.read(4))[0]
                fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
                enc_off = struct.unpack("<i", dr.read(4))[0]
                full = mount + dname + fname
                files.append(full)
        return files

for f in os.listdir("extracted"):
    if f.endswith(".pak"):
        p = os.path.join("extracted", f)
        files = scan_pak(p)
        print(f"=== {f}: {len(files)} files ===")
        fonts = [x for x in files if "font" in x.lower() or x.lower().endswith(".ttf") or x.lower().endswith(".otf")]
        if fonts:
            print(f"  Found {len(fonts)} fonts:")
            for x in fonts[:10]:
                print(f"    {x}")
        else:
            print("  No fonts found.")
            # print sample 5 files
            for x in files[:5]:
                print(f"    sample: {x}")
