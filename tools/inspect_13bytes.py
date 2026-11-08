import struct
import io
import sys
from pyuepak.file_io import Reader
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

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
    r = Reader(raw_idx)
    r.string()
    r.uint32()
    r.uint64()

    r.uint32()
    r.uint64()
    r.uint64()
    r.sha1()

    r.uint32()
    r.uint64()
    r.uint64()
    r.sha1()

    size = r.int32()
    encoded = r.read(size)

    for i in range(10):
        chunk = encoded[i*13 : (i+1)*13]
        print(f"Entry {i} (13 bytes): {chunk.hex()}")
