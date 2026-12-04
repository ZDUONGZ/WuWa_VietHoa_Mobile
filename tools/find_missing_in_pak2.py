import struct
import io
import os
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"

with open(pak_path, "rb") as f:
    f.seek(-204, 2)
    footer = f.read(204)
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
    f.seek(idx_off)
    raw_idx = decrypt_aes(f.read(idx_sz), AES_KEY)
    r = io.BytesIO(raw_idx)
    mlen = struct.unpack("<i", r.read(4))[0]
    mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
    entry_count = struct.unpack("<I", r.read(4))[0]
    seed = struct.unpack("<Q", r.read(8))[0]
    has_path = struct.unpack("<I", r.read(4))[0]
    if has_path: r.seek(16 + 20, io.SEEK_CUR)
    has_dir = struct.unpack("<I", r.read(4))[0]
    doff, dsz = struct.unpack("<QQ", r.read(16))
    f.seek(doff)
    raw_dir = decrypt_aes(f.read(dsz), AES_KEY)
    dr = io.BytesIO(raw_dir)
    dir_count = struct.unpack("<I", dr.read(4))[0]

    missing = {'lang_speaker.db', 'lang_multi_text_1sthalf.db', 'lang_common_param.db', 'lang_hot_patch.db', 'lang_flow_text.db', 'lang_subtitle_text.db', 'lang_occupation.db', 'lang_monsterDisplay.db', 'lang_custom_sequence.db', 'lang_multi_text.db'}
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            dr.seek(4, io.SEEK_CUR)
            for m in missing:
                if m.lower() in fname.lower():
                    print(f"Found {m}: {mount}{dname}{fname}")
