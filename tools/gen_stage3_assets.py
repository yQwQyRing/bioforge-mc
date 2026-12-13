"""阶段3 生物发酵工程资产：发酵罐、控制器、搅拌片、发酵 GUI。

复用阶段1共享材质（mat_steel/mat_glass/mat_blue 等），不新增方块贴图。
PNG 写入遵循 color type 与通道数一致，避免紫黑纹理。
"""
import json
import os
import struct
import zlib

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
MATS = ['mat_dark', 'mat_white', 'mat_steel', 'mat_glass', 'mat_blue',
        'mat_green', 'mat_red', 'mat_brass', 'mat_lens', 'mat_frame']


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def face(texture, uv=(0, 0, 16, 16)):
    return {'texture': texture, 'uv': list(uv)}


def all_faces(texture):
    return {d: face(texture) for d in ('north', 'south', 'east', 'west', 'up', 'down')}


def element(from_, to, texture):
    return {'from': list(from_), 'to': list(to), 'faces': all_faces(texture)}


def block_model(elements):
    textures = {m: 'bioforge:block/' + m for m in MATS}
    textures['particle'] = 'bioforge:block/mat_steel'
    return {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements}


def simple_block(name):
    write_json(os.path.join(ROOT, 'blockstates', name + '.json'),
               {'variants': {'': {'model': 'bioforge:block/' + name}}})
    write_json(os.path.join(ROOT, 'models', 'item', name + '.json'),
               {'parent': 'bioforge:block/' + name})


# ---------- 发酵罐：圆柱罐体 + 上下法兰 + 观察窗 ----------
tank_elements = [
    element((1, 0, 1), (15, 1.5, 15), '#mat_dark'),
    element((0, 1.5, 0), (16, 14.5, 16), '#mat_steel'),
    element((1, 2, 1), (15, 14, 15), '#mat_white'),
    element((0, 14.5, 0), (16, 16, 16), '#mat_dark'),
    element((2, 15.5, 2), (14, 16.5, 14), '#mat_brass'),
    # 正面液位观察窗
    {'from': [3, 4, 0.1], 'to': [13, 12, 0.9], 'faces': all_faces('#mat_glass')},
    {'from': [3, 4, 0.05], 'to': [13, 7.2, 0.8], 'faces': all_faces('#mat_green')},
]
write_json(os.path.join(ROOT, 'models', 'block', 'fermentation_tank.json'),
           block_model(tank_elements))
simple_block('fermentation_tank')

# ---------- 控制器：机架 + 屏幕 + 按钮 ----------
controller_elements = [
    element((0, 0, 0), (16, 2, 16), '#mat_dark'),
    element((1, 2, 1), (15, 14, 15), '#mat_steel'),
    element((2, 4, 0.2), (14, 11, 1.0), '#mat_dark'),
    element((3, 5, 0.1), (13, 10, 0.9), '#mat_blue'),
    element((3, 5, 0.05), (8, 6.5, 0.85), '#mat_green'),
    element((10, 7, 0.05), (12, 9, 0.85), '#mat_red'),
    element((3, 12, 0.2), (13, 13.2, 1.0), '#mat_frame'),
    element((5, 14, 5), (11, 15, 11), '#mat_brass'),
]
write_json(os.path.join(ROOT, 'models', 'block', 'bioreactor_controller.json'),
           block_model(controller_elements))
simple_block('bioreactor_controller')


# ---------- 搅拌片 16x16 贴图 ----------
def png_bytes(px):
    channels = len(px[0][0])
    color_type = 2 if channels == 3 else 6
    raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in px)

    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack(
            '>I', zlib.crc32(tag + data) & 0xFFFFFFFF)

    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, color_type, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9))
            + chunk(b'IEND', b''))


class Canvas16:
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


blade = Canvas16()
# 中心轴
blade.rect(7, 2, 8, 14, (150, 155, 160, 255))
blade.rect(6, 1, 9, 2, (205, 210, 215, 255))
# 三片斜桨叶
for y in range(4, 8):
    blade.rect(3 + (y - 4), y, 5 + (y - 4), y, (185, 190, 195, 255))
for y in range(8, 12):
    blade.rect(11 - (y - 8), y, 13 - (y - 8), y, (185, 190, 195, 255))
blade.rect(6, 13, 9, 14, (110, 115, 120, 255))
os.makedirs(os.path.join(ROOT, 'textures', 'item'), exist_ok=True)
with open(os.path.join(ROOT, 'textures', 'item', 'agitator_blade.png'), 'wb') as f:
    f.write(png_bytes(blade.px))
write_json(os.path.join(ROOT, 'models', 'item', 'agitator_blade.json'),
           {'parent': 'minecraft:item/generated',
            'textures': {'layer0': 'bioforge:item/agitator_blade'}})

# ---------- 发酵 GUI 176x184 ----------
W, H = 176, 184
PANEL = (198, 198, 198, 255)
FRAME_LIGHT = (255, 255, 255, 255)
FRAME_DARK = (90, 90, 90, 255)
SLOT_BG = (198, 198, 198, 255)
SLOT_BORDER = (139, 139, 139, 255)
SLOT_SHADE = (122, 122, 122, 255)
SLOT_LIGHT = (255, 255, 255, 255)


class CanvasGui:
    def __init__(self):
        self.px = [[PANEL for _ in range(W)] for _ in range(H)]

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, y0), min(H, y1 + 1)):
            for x in range(max(0, x0), min(W, x1 + 1)):
                self.px[y][x] = color

    def slot(self, x, y):
        self.rect(x - 1, y - 1, x + 18, y + 18, SLOT_BORDER)
        self.rect(x, y, x + 17, y + 17, SLOT_BG)
        self.rect(x, y, x + 17, y, SLOT_SHADE)
        self.rect(x, y, x, y + 17, SLOT_SHADE)
        self.rect(x, y + 17, x + 17, y + 17, SLOT_LIGHT)
        self.rect(x + 17, y, x + 17, y + 17, SLOT_LIGHT)

    def save(self, path):
        raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in self.px)

        def chunk(tag, data):
            return struct.pack('>I', len(data)) + tag + data + struct.pack(
                '>I', zlib.crc32(tag + data) & 0xFFFFFFFF)

        png = (b'\x89PNG\r\n\x1a\n'
               + chunk(b'IHDR', struct.pack('>IIBBBBB', W, H, 8, 6, 0, 0, 0))
               + chunk(b'IDAT', zlib.compress(raw, 9))
               + chunk(b'IEND', b''))
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(png)


g = CanvasGui()
g.rect(0, 0, W - 1, 1, FRAME_LIGHT)
g.rect(0, 0, 1, H - 1, FRAME_LIGHT)
g.rect(0, H - 2, W - 1, H - 1, FRAME_DARK)
g.rect(W - 2, 0, W - 1, H - 1, FRAME_DARK)
for x, y in ((26, 34), (62, 34), (98, 34), (140, 54)):
    g.slot(x, y)
# 发酵进度轨道与培养液轨道
g.rect(25, 59, 99, 69, (139, 139, 139, 255))
g.rect(26, 60, 98, 68, (198, 198, 198, 255))
g.rect(25, 77, 99, 87, (139, 139, 139, 255))
g.rect(26, 78, 98, 86, (198, 198, 198, 255))
# 启动按钮外观（本地坐标 112,28 尺寸 56x20）
g.rect(111, 27, 169, 49, (90, 90, 90, 255))
g.rect(112, 28, 168, 48, (120, 170, 110, 255))
g.rect(112, 28, 168, 28, (180, 220, 175, 255))
g.rect(112, 48, 168, 48, (80, 120, 75, 255))
# 分隔线与玩家背包
g.rect(4, 88, 171, 88, (139, 139, 139, 255))
for row in range(3):
    for col in range(9):
        g.slot(8 + col * 18, 92 + row * 18)
for col in range(9):
    g.slot(8 + col * 18, 150)
g.save(os.path.join(ROOT, 'textures', 'gui', 'bioreactor.png'))

print('stage3 assets: fermentation_tank, bioreactor_controller, agitator_blade, bioreactor gui')
