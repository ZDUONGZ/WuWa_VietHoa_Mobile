import subprocess
import struct
import io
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

# Pull pakchunk1 from phone? It is 240MB, or we can just dd the file directly!
remote_pak = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak"

# 1. Read footer
cmd = ["adb", "exec-out", f"dd if='{remote_pak}' bs=1 skip=251828398 count=204 2>/dev/null"]
footer = subprocess.run(cmd, capture_output=True).stdout
# If size changed:
cmd_sz = ["adb", "shell", f"stat -c %s '{remote_pak}'"]
size = int(subprocess.run(cmd_sz, capture_output=True, text=True).stdout.strip())
skip = size - 204
cmd = ["adb", "exec-out", f"dd if='{remote_pak}' bs=1 skip={skip} count=204 2>/dev/null"]
footer = subprocess.run(cmd, capture_output=True).stdout
magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])

# 2. Read index
cmd = ["adb", "exec-out", f"dd if='{remote_pak}' bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"]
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

cmd = ["adb", "exec-out", f"dd if='{remote_pak}' bs=1 skip={doff} count={dsz} 2>/dev/null"]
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

for fn, eoff in files:
    if fn == "Aki/ConfigDB/en/lang_hot_patch.db":
        comp, is_enc, foff, fsz, csz = parse_entry(eoff)
        print(f"Found {fn}: offset={foff}, size={fsz}, comp={comp}, enc={is_enc}")
        
        # Read the file data
        read_sz = (csz + 15) & ~15 if is_enc else csz
        cmd = ["adb", "exec-out", f"dd if='{remote_pak}' bs=1 skip={foff+53} count={read_sz} 2>/dev/null"]
        payload = subprocess.run(cmd, capture_output=True).stdout
        if is_enc:
            if len(payload) >= 2048:
                payload = decrypt_aes(payload[:2048], AES_KEY) + payload[2048:csz]
            else:
                payload = decrypt_aes(payload[:16], AES_KEY)
        
        with open("tools/clean_3718_lang_hot_patch.db", "wb") as f:
            f.write(payload[:fsz])
        print("Saved tools/clean_3718_lang_hot_patch.db!")
        
        conn = sqlite3.connect("tools/clean_3718_lang_hot_patch.db")
        c = conn.cursor()
        for tbl in [r[0] for r in c.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()]:
            c.execute(f"SELECT COUNT(*) FROM `{tbl}`")
            print(f"Table {tbl}: {c.fetchone()[0]} rows")
            c.execute(f"SELECT Id, Content FROM `{tbl}` LIMIT 10")
            for r in c.fetchall():
                print(f"  {r[0]}: {r[1]}")
        conn.close()
        break
