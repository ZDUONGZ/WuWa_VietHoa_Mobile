import struct
import io
import sys
import glob
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

def inspect(pak_path):
    print(f"\n==========================================")
    print(f"📦 Examining: {pak_path}")
    with open(pak_path, 'rb') as f:
        f.seek(-204, 2)
        footer = f.read(204)
        magic, ver, idx_off, idx_sz = struct.unpack('<IIQQ', footer[:24])
        is_encrypted = footer[44] != 0
        print(f"Magic: {hex(magic)}, Ver: {ver}, IdxOff: {idx_off}, IdxSz: {idx_sz}, Encrypted: {is_encrypted}")
        if magic != 0x5a6f12e1:
            print("❌ Invalid Pak Magic!")
            return

        f.seek(idx_off)
        raw_idx = f.read(idx_sz)
        if is_encrypted:
            raw_idx = decrypt_aes(raw_idx, AES_KEY)
            print("🔓 Index decrypted successfully!")

        r = io.BytesIO(raw_idx)
        mlen = struct.unpack('<i', r.read(4))[0]
        mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
        entry_count = struct.unpack('<I', r.read(4))[0]
        seed = struct.unpack('<Q', r.read(8))[0]
        print(f"Mount: {mount}, Entry count: {entry_count}")

        has_path = struct.unpack('<I', r.read(4))[0]
        if has_path:
            poff, psz = struct.unpack('<QQ', r.read(16))
            r.seek(20, io.SEEK_CUR)

        has_dir = struct.unpack('<I', r.read(4))[0]
        if not has_dir:
            print("No directory index.")
            return

        doff, dsz = struct.unpack('<QQ', r.read(16))
        print(f"Dir index at off={doff}, sz={dsz}")

        f.seek(doff)
        raw_dir = f.read(dsz)
        if is_encrypted:
            raw_dir = decrypt_aes(raw_dir, AES_KEY)

        dr = io.BytesIO(raw_dir)
        dir_count = struct.unpack('<I', dr.read(4))[0]
        files = []
        for _ in range(dir_count):
            dlen = struct.unpack('<i', dr.read(4))[0]
            dname = dr.read(abs(dlen)).decode('utf-8', errors='ignore').rstrip('\x00')
            fcount = struct.unpack('<I', dr.read(4))[0]
            for _ in range(fcount):
                flen = struct.unpack('<i', dr.read(4))[0]
                fname = dr.read(abs(flen)).decode('utf-8', errors='ignore').rstrip('\x00')
                enc_off = struct.unpack('<i', dr.read(4))[0]
                files.append(dname + fname)

        print(f"Total files in pak: {len(files)}")
        db_files = [x for x in files if x.endswith('.db')]
        print(f"SQLite DB files found: {len(db_files)}")
        if db_files:
            print("DB samples:")
            for x in db_files[:10]:
                print(f"  - {x}")
        else:
            print("Sample files:")
            for x in files[:5]:
                print(f"  - {x}")

for p in glob.glob('extracted/*.pak'):
    inspect(p)
