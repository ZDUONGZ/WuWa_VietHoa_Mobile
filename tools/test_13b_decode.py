import struct

# Look at Entry 0, 1, 2:
# Entry 0: 000000f0 0200 500100 00000000 (offset=0, size=86016)
# Entry 1: 000000f0 0200 500000 35500100 (offset=86069, size=20480)
# Entry 2: 000000f0 0200 300000 6aa00100 (offset=106602, size=12288)

entries = [
    bytes.fromhex("000000f0020050010000000000"),
    bytes.fromhex("000000f0020050000035500100"),
    bytes.fromhex("000000f002003000006aa00100"),
]

for i, e in enumerate(entries):
    val = struct.unpack("<I", e[:4])[0]
    # The last 4 bytes:
    off = struct.unpack("<I", e[9:13])[0]
    # Bytes 4 to 9:
    # 0200 500000
    mid = e[4:9]
    print(f"Entry {i}: val=0x{val:08x}, mid={mid.hex()}, off={off}")
