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
    if has_path:
        poff, psz = struct.unpack("<QQ", r.read(16))
        r.seek(20, io.SEEK_CUR)

    has_dir = struct.unpack("<I", r.read(4))[0]
    doff, dsz = struct.unpack("<QQ", r.read(16))
    r.seek(20, io.SEEK_CUR)

    num_encoded = struct.unpack("<I", r.read(4))[0]
    encoded_len = struct.unpack("<I", r.read(4))[0]
    encoded_bytes = r.read(encoded_len)

    f.seek(doff)
    raw_dir = decrypt_aes(f.read(dsz), AES_KEY)
    dr = io.BytesIO(raw_dir)
    dir_count = struct.unpack("<I", dr.read(4))[0]

    files = []
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            enc_idx = struct.unpack("<i", dr.read(4))[0]
            files.append((dname + fname, enc_idx))

    print(f"Decoded {len(files)} files.")

    def parse_entry(offset):
        data = struct.unpack("<I", encoded_bytes[offset:offset+4])[0]
        comp_idx = (data >> 23) & 0x3F
        is_enc = bool(data & (1 << 22))
        block_count = (data >> 6) & 0xFFFF
        block_sz = data & 0x3F
        pos = offset + 4
        if block_sz == 0x3F:
            block_sz = struct.unpack("<I", encoded_bytes[pos:pos+4])[0]
            pos += 4
        else:
            block_sz <<= 11

        def read_var(bit):
            nonlocal pos
            if data & (1 << bit) != 0:
                v = struct.unpack("<I", encoded_bytes[pos:pos+4])[0]
                pos += 4
                return v
            else:
                v = struct.unpack("<Q", encoded_bytes[pos:pos+8])[0]
                pos += 8
                return v

        foff = read_var(31)
        fsz = read_var(30)
        csz = fsz if comp_idx == 0 else read_var(29)
        return comp_idx, is_enc, foff, fsz, csz

    en_files = [x for x in files if x[0].startswith("en/") or "/en/" in x[0]]
    for fn, eoff in en_files[:5]:
        comp, is_enc, foff, fsz, csz = parse_entry(eoff)
        print(f"File: {fn} -> Comp: {comp}, Enc: {is_enc}, Offset: {foff}, Size: {fsz}, CompSize: {csz}")
