"""阶段3 预留的结构部件资产：钢架 / 观察窗 / 铜管。

阶段2 的质粒构建仪已改为单方块，工程师锤、冷藏模块与整体机柜模型均已废弃。
本脚本只生成阶段3发酵罐可能复用的结构部件，复用阶段1共享材质贴图。
"""
import json
import os
import struct
import zlib

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'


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
    def __init__(self, bg=(0, 0, 0)):
        self.px = [[tuple(bg) for _ in range(16)] for _ in range(16)]

    def set(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[y][x] = tuple(c)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx - dy
        while True:
            self.set(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x0 += sx
            if e2 < dx:
                err += dx
                y0 += sy

    def disc(self, cx, cy, r, c):
        for y in range(16):
            for x in range(16):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    self.set(x, y, c)

    def save(self, path):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(png_bytes(self.px))


def mat_frame(c):
    c.rect(0, 0, 15, 15, (105, 110, 116))
    c.rect(0, 0, 15, 3, (170, 175, 180))
    c.rect(0, 12, 15, 15, (170, 175, 180))
    c.rect(6, 0, 9, 15, (140, 145, 150))
    for x in (2, 13):
        for y in (1, 14):
            c.disc(x, y, 1, (210, 212, 215))


def mat_glass(c):
    c.rect(0, 0, 15, 15, (140, 175, 195))
    c.rect(0, 0, 15, 1, (70, 80, 88))
    c.rect(0, 14, 15, 15, (70, 80, 88))
    c.rect(0, 0, 1, 15, (70, 80, 88))
    c.rect(14, 0, 15, 15, (70, 80, 88))
    c.line(2, 14, 11, 2, (215, 235, 245))
    c.line(4, 14, 13, 3, (200, 225, 240))


def mat_pipe(c):
    c.rect(0, 0, 15, 15, (190, 120, 60))
    c.rect(0, 0, 15, 2, (225, 165, 95))
    c.rect(0, 13, 15, 15, (150, 90, 40))
    c.rect(5, 0, 5, 15, (235, 180, 110))
    for y in (4, 11):
        c.rect(0, y, 15, y, (140, 85, 40))


for name, draw in (('mat_frame', mat_frame), ('mat_glass', mat_glass), ('mat_pipe', mat_pipe)):
    c = Canvas()
    draw(c)
    c.save(os.path.join(ROOT, 'textures', 'block', name + '.png'))


def E(frm, to, mat):
    return {'from': frm, 'to': to, 'mat': mat}


def full_faces(tex):
    return {f: {'texture': tex, 'uv': [0, 0, 16, 16]}
            for f in ('north', 'south', 'east', 'west', 'up', 'down')}


def nudge(frm, to, k):
    d = round(k * 0.013, 3)
    return ([round(v + d, 3) for v in frm], [round(v + d, 3) for v in to])


PART_BLOCKS = {
    'machine_frame': [
        E([0, 0, 0], [16, 2, 16], 'mat_frame'),
        E([0, 14, 0], [16, 16, 16], 'mat_frame'),
        E([0, 2, 0], [2, 14, 16], 'mat_frame'),
        E([14, 2, 0], [16, 14, 16], 'mat_frame'),
    ],
    'machine_glass': [
        E([0, 0, 0], [16, 1, 16], 'mat_frame'),
        E([0, 15, 0], [16, 16, 16], 'mat_frame'),
        E([1, 1, 1], [15, 15, 15], 'mat_glass'),
    ],
    'machine_pipe': [
        E([6, 0, 6], [10, 16, 10], 'mat_pipe'),
        E([3, 0, 3], [13, 2, 13], 'mat_frame'),
        E([3, 14, 3], [13, 16, 13], 'mat_frame'),
    ],
}


def build_model(name, elems, base_mat):
    parts = [E([0, 0, 0], [16, 0.5, 16], 'mat_dark')] + elems
    obj = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
    for i, e in enumerate(parts):
        obj['textures'][e['mat']] = 'bioforge:block/' + e['mat']
        frm, to = nudge(e['from'], e['to'], i)
        obj['elements'].append({'from': frm, 'to': to,
                                'faces': full_faces('#' + e['mat'])})
    obj['textures']['particle'] = 'bioforge:block/' + base_mat
    with open(os.path.join(ROOT, 'models', 'block', name + '.json'), 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


for name, elems in PART_BLOCKS.items():
    build_model(name, elems, elems[0]['mat'])
    with open(os.path.join(ROOT, 'blockstates', name + '.json'), 'w', encoding='utf-8') as f:
        json.dump({'variants': {'': {'model': 'bioforge:block/' + name}}}, f, indent=2)
    with open(os.path.join(ROOT, 'models', 'item', name + '.json'), 'w', encoding='utf-8') as f:
        json.dump({'parent': 'bioforge:block/' + name}, f, indent=2)

print('stage3 structure part assets generated:', ', '.join(PART_BLOCKS))
