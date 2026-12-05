"""生成 BioForge 加工机器 GUI 背景（176x166），仿 Minecraft 原版功能方块。"""
import os
import struct
import zlib

W, H = 176, 166
OUT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge\textures\gui\processor.png'

PANEL = (198, 198, 198, 255)
FRAME_LIGHT = (255, 255, 255, 255)
FRAME_DARK = (90, 90, 90, 255)
SLOT_BG = (198, 198, 198, 255)
SLOT_BORDER = (139, 139, 139, 255)
SLOT_SHADE = (122, 122, 122, 255)
SLOT_LIGHT = (255, 255, 255, 255)
TRACK = (139, 139, 139, 255)
TRACK_INNER = (198, 198, 198, 255)
SEPARATOR = (139, 139, 139, 255)


class Canvas:
    def __init__(self):
        self.px = [[PANEL for _ in range(W)] for _ in range(H)]

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, y0), min(H, y1 + 1)):
            for x in range(max(0, x0), min(W, x1 + 1)):
                self.px[y][x] = color

    def hline(self, y, x0, x1, color):
        self.rect(x0, y, x1, y, color)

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


c = Canvas()
c.rect(0, 0, W - 1, 1, FRAME_LIGHT)
c.rect(0, 0, 1, H - 1, FRAME_LIGHT)
c.rect(0, H - 2, W - 1, H - 1, FRAME_DARK)
c.rect(W - 2, 0, W - 1, H - 1, FRAME_DARK)

# 原料 / 试剂 / 产物 / 副产物
for x, y in ((44, 34), (80, 34), (116, 34), (116, 70)):
    c.slot(x, y)

# 熔炉式进度轨道，运行时填充橙黄
c.rect(41, 53, 133, 65, TRACK)
c.rect(42, 54, 132, 64, TRACK_INNER)

c.hline(78, 4, 171, SEPARATOR)

for row in range(3):
    for col in range(9):
        c.slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    c.slot(8 + col * 18, 142)

c.save(OUT)
print('generated', OUT)

# 基因提取器 GUI：同样的原版灰阶底，机器槽改为组织样本 + 产物。
EXTRACTOR_OUT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge\textures\gui\gene_extractor.png'
g = Canvas()
g.rect(0, 0, W - 1, 1, FRAME_LIGHT)
g.rect(0, 0, 1, H - 1, FRAME_LIGHT)
g.rect(0, H - 2, W - 1, H - 1, FRAME_DARK)
g.rect(W - 2, 0, W - 1, H - 1, FRAME_DARK)
g.slot(44, 34)
g.slot(100, 34)
g.hline(78, 4, 171, SEPARATOR)
for row in range(3):
    for col in range(9):
        g.slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    g.slot(8 + col * 18, 142)
g.save(EXTRACTOR_OUT)
print('generated', EXTRACTOR_OUT)
