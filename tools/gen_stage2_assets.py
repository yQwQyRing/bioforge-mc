"""阶段2 基因工程物品贴图：限制酶、重组质粒、失败培养物、缓冲液。

方块模型与 GUI 由 gen_gene_editor_assets.py 生成；多方块部件由 gen_multiblock_assets.py 生成。
PNG 写入严格遵循 color type 与实际通道数一致。
"""
import os
import struct
import zlib

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
PREVIEW = r'E:\工作站\BioForge\docs\assets-stage2-items.html'


def png_bytes(px):
    channels = len(px[0][0])
    color_type = 2 if channels == 3 else 6
    raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in px)

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)

    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, color_type, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9))
            + chunk(b'IEND', b''))


class Canvas:
    def __init__(self, bg=(0, 0, 0, 0)):
        color = tuple(bg) if len(bg) == 4 else (bg[0], bg[1], bg[2], 255)
        self.px = [[color for _ in range(16)] for _ in range(16)]

    def set(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[y][x] = tuple(c) if len(c) == 4 else (c[0], c[1], c[2], 255)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def disc(self, cx, cy, r, c):
        for y in range(16):
            for x in range(16):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    self.set(x, y, c)


def d_restriction_enzyme(c):
    c.rect(6, 1, 9, 3, (90, 95, 105))
    c.rect(5, 3, 10, 14, (228, 232, 235))
    c.rect(5, 8, 10, 13, (155, 80, 190))
    c.rect(5, 9, 10, 9, (200, 140, 225))
    c.rect(4, 4, 11, 4, (180, 185, 190))
    c.rect(3, 10, 4, 12, (245, 245, 240))
    c.set(5, 11, (60, 60, 70))


def d_recombinant_plasmid(c):
    for x in range(16):
        for y in range(16):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if 20 <= d <= 34:
                c.set(x, y, (70, 130, 190))
            if 32 <= d <= 40:
                c.set(x, y, (45, 90, 140))
    c.rect(2, 6, 5, 8, (200, 80, 80))
    c.rect(10, 4, 13, 6, (90, 200, 110))
    c.rect(9, 11, 12, 13, (220, 175, 70))
    c.set(7, 7, (230, 235, 240))
    c.set(8, 8, (230, 235, 240))


def d_failed_culture(c):
    c.rect(3, 3, 12, 14, (195, 195, 185))
    c.rect(4, 4, 11, 13, (110, 125, 95))
    c.rect(4, 2, 11, 3, (150, 155, 145))
    c.disc(6, 7, 2, (65, 80, 50))
    c.disc(10, 10, 2, (70, 55, 45))
    for x, y in ((5, 12), (9, 6), (11, 5), (4, 9)):
        c.disc(x, y, 1, (45, 50, 40))


items = {
    'restriction_enzyme': d_restriction_enzyme,
    'recombinant_plasmid': d_recombinant_plasmid,
    'failed_culture': d_failed_culture,
}

for name, draw in items.items():
    c = Canvas()
    draw(c)
    path = os.path.join(ROOT, 'textures', 'item', name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(png_bytes(c.px))
    with open(os.path.join(ROOT, 'models', 'item', name + '.json'), 'w', encoding='utf-8') as f:
        import json
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'bioforge:item/' + name}}, f, indent=2)

print('stage2 item textures:', ', '.join(items))
