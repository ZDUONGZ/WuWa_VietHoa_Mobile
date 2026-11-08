import struct
import io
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
    print(f"Mount: {mount}, entry_count: {entry_count}")

    # Inspect the rest of raw_idx
    print("Remaining bytes in raw_idx:", len(raw_idx) - r.tell())
    has_path = struct.unpack("<I", r.read(4))[0]
    if has_path:
        poff, psz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR) # hash
        print(f"Path hash index: off={poff}, sz={psz}")

    has_dir = struct.unpack("<I", r.read(4))[0]
    if has_dir:
        doff, dsz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR) # hash
        print(f"Dir index: off={doff}, sz={dsz}")

    # Read encoded entries
    enc_entries_count = struct.unpack("<I", r.read(4))[0]
    print(f"Encoded entries count in main index: {enc_entries_count}")
    enc_bytes_len = struct.unpack("<I", r.read(4))[0]
    print(f"Encoded bytes len: {enc_bytes_len}")
