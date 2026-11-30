"""Draws the BBS FSP icon: a pixel art canvas on an easel with a brush, as a PNG of any size.

Usage: python3 scripts/make-icon.py <out.png> <size>   (size a multiple of 32)
"""
import struct
import sys
import zlib

# 32x32, one character per pixel.
ART = [
    "................................",
    "................................",
    "...............BB...............",
    "...............BB...............",
    "...WWWWWWWWWWWWWWWWWWWWWWWWWW...",
    "...WffffffffffffffffffffffffW...",
    "...WfccccccccccccccccccccccfW...",
    "...WfcRRcccccccccccccccccccfW...",
    "...WfccRRcccccccccccCCccMMcfW...",
    "...WfcccRRccccccccccCCccMMcfW...",
    "...WfccccRRcccccccccCCccMMcfW...",
    "...WfcccccRRRRRRRRccCCccMMcfW...",
    "...WfcccccccccccccccCCcccccfW...",
    "...WfcccccccccccccccCCcccccfW...",
    "...WfcccccccccccccccCCcccccfW...",
    "...WfcLLLLLLLLLLLLLLLLLLLLcfW...",
    "...WfcLLLLLLLLLLLLLLLLLLLLcfW...",
    "...WfcccccccccccccccCCcccccfW...",
    "...WfccccccccccccccccccccccfW...",
    "...WffffffffffffffffffffffffW...",
    "...WWWWWWWWWWWWWWWWWWWWWWWWWW...",
    "......BB.......BB.......BB......",
    "......BB.......BB.......BB......",
    ".....BB........BB........BB.....",
    ".....BB........BB......t.BB.....",
    "....BB.........BB.....tt..BB....",
    "....BB.........BB....hh....BB...",
    "...BB..........BB...hh.....BB...",
    "...BB..........BB..hh.......BB..",
    "..BB...........BB.hh........BB..",
    "..BB...........BB.h..........BB.",
    "................................",
]

COLORS = {
    ".": (29, 34, 48, 255),     # background
    "W": (110, 70, 34, 255),    # frame
    "f": (150, 100, 52, 255),   # frame inner edge
    "c": (238, 234, 222, 255),  # canvas
    "R": (230, 40, 40, 255),    # red stroke
    "C": (0, 230, 240, 255),    # cyan band
    "M": (240, 0, 220, 255),    # magenta band
    "L": (60, 70, 230, 255),    # blue band
    "B": (122, 78, 38, 255),    # easel legs
    "h": (200, 160, 90, 255),   # brush handle
    "t": (230, 40, 40, 255),    # brush tip
}


def write_png(path, size):
    scale = size // 32
    rows = []

    for y in range(size):
        line = ART[y // scale]
        row = bytearray([0])

        for x in range(size):
            char = line[x // scale] if x // scale < len(line) else "."
            row.extend(COLORS.get(char, COLORS["."]))

        rows.append(bytes(row))

    def chunk(kind, data):
        body = kind + data

        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)

    with open(path, "wb") as out:
        out.write(b"\x89PNG\r\n\x1a\n")
        out.write(chunk(b"IHDR", header))
        out.write(chunk(b"IDAT", zlib.compress(b"".join(rows), 9)))
        out.write(chunk(b"IEND", b""))


if __name__ == "__main__":
    write_png(sys.argv[1], int(sys.argv[2]))
