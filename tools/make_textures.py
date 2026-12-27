"""Creates the 16x16 casino card texture. Standard library only."""
import struct
import zlib
from pathlib import Path

PALETTE = {
    ".": (0, 0, 0, 0),
    "K": (92, 60, 8, 255),      # outline
    "G": (240, 184, 32, 255),   # gold
    "L": (255, 231, 122, 255),  # highlight
    "D": (190, 134, 18, 255),   # shadow
    "R": (200, 24, 32, 255),    # red seven
}

ART = [
    "................",
    "..KKKKKKKKKKKK..",
    "..KLLLLLLLLLGK..",
    "..KLGGGGGGGGDK..",
    "..KLGRRRRRRGDK..",
    "..KLGRRRRRRGDK..",
    "..KLGGGGGRRGDK..",
    "..KLGGGGRRGGDK..",
    "..KLGGGRRGGGDK..",
    "..KLGGGRRGGGDK..",
    "..KLGGGRRGGGDK..",
    "..KLGGGRRGGGDK..",
    "..KLGGGGGGGGDK..",
    "..KGDDDDDDDDDK..",
    "..KKKKKKKKKKKK..",
    "................",
]


def chunk(tag, data):
    return (struct.pack(">I", len(data)) + tag + data
            + struct.pack(">I", zlib.crc32(tag + data)))


def main():
    assert len(ART) == 16 and all(len(row) == 16 for row in ART)
    raw = b"".join(b"\x00" + bytes(v for c in row for v in PALETTE[c]) for row in ART)
    png = (b"\x89PNG\r\n\x1a\n"
           + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw))
           + chunk(b"IEND", b""))
    out = (Path(__file__).resolve().parent.parent
           / "src/main/resources/assets/luckycasino/textures/item/casino_card.png")
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(png)
    print(out)


if __name__ == "__main__":
    main()
