import struct
import io
import os
import sys
from pyuepak.file_io import Reader
from pyuepak.entry import Entry
from pyuepak.utils import COMPRESSION
from pyuepak.version import PakVersion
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
    r = Reader(raw_idx)
    mount = r.string()
    entry_count = r.uint32()
    seed = r.uint64()

    r.uint32() # has_path
    poff = r.uint64()
    psz = r.uint64()
    r.sha1()

    r.uint32() # has_dir
    doff = r.uint64()
    dsz = r.uint64()
    r.sha1()

    f.seek(doff)
    raw_dir = decrypt_aes(f.read(dsz), AES_KEY)
    dr = Reader(raw_dir)
    dir_count = dr.uint32()
    directories = {}
    for _ in range(dir_count):
        dname = dr.string()
        fcount = dr.uint32()
        files = {}
        for _ in range(fcount):
            fname = dr.utf8string() if ver >= 12 else dr.string()
            files[fname] = dr.int32()
        directories[dname] = files

    size = r.int32()
    encoded_entries = r.read(size)
    print(f"Encoded entries buffer: {len(encoded_entries)} bytes")

    compressions = [COMPRESSION.NONE, COMPRESSION.OODLE, COMPRESSION.ZLIB, COMPRESSION.GZIP]

    success = 0
    fail = 0
    with Reader(encoded_entries) as er:
        for dir_name, files in directories.items():
            for file_name, offset in files.items():
                if offset >= 0:
                    er.set_pos(offset)
                    entry = Entry()
                    try:
                        entry.read_encoded(er, PakVersion.V12, compressions)
                        success += 1
                        if "en/" in dir_name and success <= 5:
                            print(f"  OK: {dir_name}{file_name} -> off={entry.offset}, sz={entry.size}")
                    except Exception as e:
                        fail += 1
                        if fail <= 5:
                            # Let's inspect data uint32
                            er.set_pos(offset)
                            raw4 = er.uint32()
                            cname = (raw4 >> 23) & 0x3F
                            print(f"  FAIL: {dir_name}{file_name} at off {offset}: err={e}, data=0x{raw4:08x}, cname={cname}")

    print(f"Total: {success} succeeded, {fail} failed.")
