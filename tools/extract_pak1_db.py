import subprocess
import struct
import io
import os
import sys
import sqlite3
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

remote_path = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak"

idx_off = 251570797
idx_sz = 89424
cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"]
idx_raw = decrypt_aes(subprocess.run(cmd, capture_output=True).stdout, AES_KEY)
r = io.BytesIO(idx_raw)
mlen = struct.unpack('<i', r.read(4))[0]
mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
entry_count = struct.unpack('<I', r.read(4))[0]
seed = struct.unpack('<Q', r.read(8))[0]
has_path = struct.unpack('<I', r.read(4))[0]
if has_path: r.seek(16 + 20, io.SEEK_CUR)
has_dir = struct.unpack('<I', r.read(4))[0]
doff, dsz = struct.unpack('<QQ', r.read(16))
r.seek(20, io.SEEK_CUR)

num_encoded = struct.unpack("<I", r.read(4))[0]
encoded_len = struct.unpack("<I", r.read(4))[0]
encoded_bytes = r.read(encoded_len)

cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={doff} count={dsz} 2>/dev/null"]
dir_raw = decrypt_aes(subprocess.run(cmd, capture_output=True).stdout, AES_KEY)
dr = io.BytesIO(dir_raw)
dir_count = struct.unpack('<I', dr.read(4))[0]

files = []
for _ in range(dir_count):
    dlen = struct.unpack('<i', dr.read(4))[0]
    dname = dr.read(abs(dlen)).decode('utf-8', errors='ignore').rstrip('\x00')
    fcount = struct.unpack('<I', dr.read(4))[0]
    for _ in range(fcount):
        flen = struct.unpack('<i', dr.read(4))[0]
        fname = dr.read(abs(flen)).decode('utf-8', errors='ignore').rstrip('\x00')
        enc_idx = struct.unpack('<i', dr.read(4))[0]
        files.append((dname + fname, enc_idx))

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

target_files = [x for x in files if "lang_hot_patch" in x[0] or "common_param" in x[0]]
for fn, eoff in target_files:
    comp, is_enc, foff, fsz, csz = parse_entry(eoff)
    print(f"Target: {fn} -> Comp: {comp}, Enc: {is_enc}, Offset: {foff}, Size: {fsz}, CSize: {csz}")
    
    # Extract file payload
    read_sz = (csz + 15) & ~15 if is_enc else csz
    # Skip FPakEntry header (53 bytes if uncompressed)
    # Actually let's read the full block from foff
    hdr_cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={foff} count=53 2>/dev/null"]
    hdr = subprocess.run(hdr_cmd, capture_output=True).stdout
    # In UE4, file data begins after hdr
    # Let's inspect the data
    data_cmd = ["adb", "exec-out", f"dd if='{remote_path}' bs=1 skip={foff+53} count={read_sz} 2>/dev/null"]
    raw_data = subprocess.run(data_cmd, capture_output=True).stdout
    if is_enc:
        # Decrypt first 2048 bytes or all?
        if len(raw_data) >= 2048:
            dec = decrypt_aes(raw_data[:2048], AES_KEY) + raw_data[2048:csz]
        else:
            dec = decrypt_aes(raw_data[:16], AES_KEY)
    else:
        dec = raw_data[:csz]
    print(f"  Header bytes: {dec[:16]}")
    out_name = f"tools/{os.path.basename(os.path.dirname(fn))}_{os.path.basename(fn)}"
    with open(out_name, "wb") as out_f:
        out_f.write(dec)
    try:
        conn = sqlite3.connect(out_name)
        tables = [t[0] for t in conn.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()]
        print(f"  Valid SQLite! Tables: {tables}")
        conn.close()
    except Exception as e:
        print(f"  SQLite check error: {e}")
