#!/usr/bin/env python3
"""Writes a tiny synthetic Xbox 360 disc image (XDVDFS) with a fake
default.xex, for testing the ISO reader without real game files."""
import struct, sys

SECTOR = 2048

def xex():
    b = bytearray(0x400)
    b[0:4] = b"XEX2"
    struct.pack_into(">I", b, 0x14, 1)
    struct.pack_into(">II", b, 0x18, 0x00040006, 0x100)
    # media id, version 2.0.1234.5, base version, title id, platform, table, disc 1 of 2
    struct.pack_into(">IIIIBBBBI", b, 0x100, 0x11223344, 0x204D205, 0x20000000, 0x4D5308D6, 0, 0, 1, 2, 0)
    return bytes(b)

def entry(left, right, sector, size, attr, name):
    n = name.encode()
    e = struct.pack("<HHIIBB", left, right, sector, size, attr, len(n)) + n
    return e + b"\0" * (-len(e) % 4)

def main(path, partition=0):
    data = xex()
    other = b"hello"
    # Root directory: default.xex (root), with a right child "media" file.
    first = entry(0, 0, 0, 0, 0, "default.xex")
    second_off = len(first) // 4
    d = entry(0, second_off, 34, len(data), 0x80, "default.xex") + entry(0, 0, 35, len(other), 0x80, "readme.txt")
    d += b"\xff" * (-len(d) % SECTOR)
    img = bytearray(partition + 36 * SECTOR)
    hdr = b"MICROSOFT*XBOX*MEDIA" + struct.pack("<II", 33, len(d))
    img[partition + 32 * SECTOR: partition + 32 * SECTOR + len(hdr)] = hdr
    img[partition + 33 * SECTOR: partition + 33 * SECTOR + len(d)] = d
    img[partition + 34 * SECTOR: partition + 34 * SECTOR + len(data)] = data
    img[partition + 35 * SECTOR: partition + 35 * SECTOR + len(other)] = other
    open(path, "wb").write(img)

if __name__ == "__main__":
    main(sys.argv[1], int(sys.argv[2], 0) if len(sys.argv) > 2 else 0)
