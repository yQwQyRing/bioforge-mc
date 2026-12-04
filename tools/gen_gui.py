"""生成 BioForge 加工机器 GUI 背景贴图（176x166）。纯标准库写 PNG。"""
import os
import struct
import zlib

W, H = 176, 166
OUT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge\textures\gui\processor.png'

BORDER = (34, 38, 43, 255)
PANEL = (238, 239, 235, 255)
HEADER = (55, 105, 170, 255)
SLOT_BG = (205, 208, 210, 255)
SLOT_BORDER = (120, 126, 132, 255)
OUTPUT_BORDER = (170, 130, 55, 255)
TRACK = (88, 94, 100, 255)
TRACK_INNER = (218, 221, 218, 255)
SEPARATOR = (160, 165, 168, 255)


class Canvas:
    def __init__(self):
        self.px = [[BORDER for _ in range(W)] for _ in range(H)]

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, y0), min(H, y1 + 1)):
            for x in range(max(0, x0), min(W, x1 + 1)):
                self.px[y][x] = color

    def hline(self, y, x0, x1, color):
        self.rect(x0, y, x1, y, color)

    def save(self, path):
        raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in self.px)

        def chunk(tag, data):
            return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF)

        png = (b'\x89PNG\r\n\x1a\n'
               + chunk(b'IHDR', struct.pack('>IIBBBBB', W, H, 8, 6, 0, 0, 0))
               + chunk(b'IDAT', zlib.compress(raw, 9))
               + chunk(b'IEND', b''))
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(png)


def slot(canvas, x, y, output=False):
    border = OUTPUT_BORDER if output else SLOT_BORDER
    canvas.rect(x - 1, y - 1, x + 18, y + 18, border)
    canvas.rect(x, y, x + 17, y + 17, SLOT_BG)
    canvas.rect(x, y, x + 17, y, (235, 236, 234, 255))
    canvas.rect(x, y + 17, x + 17, y + 17, (180, 184, 186, 255))


c = Canvas()
c.rect(2, 2, 173, 163, PANEL)
c.rect(3, 3, 172, 19, HEADER)
c.hline(20, 3, 172, BORDER)
c.hline(21, 3, 172, (95, 140, 195, 255))

# 机器槽：原料 / 试剂 / 产物 / 副产物
slot(c, 44, 34)
slot(c, 80, 34)
slot(c, 116, 34, output=True)
slot(c, 116, 70, output=True)

# 进度条轨道（运行时用绿色填充覆盖内部）
c.rect(41, 53, 133, 65, TRACK)
c.rect(42, 54, 132, 62, TRACK_INNER)
for x in range(42, 133, 9):
    c.rect(x, 63, x, 64, TRACK)

c.hline(78, 4, 171, SEPARATOR)

# 玩家背包与快捷栏
for row in range(3):
    for col in range(9):
        slot(c, 8 + col * 18, 84 + row * 18)
for col in range(9):
    slot(c, 8 + col * 18, 142)

c.rect(4, 164, 171, 164, BORDER)
c.save(OUT)
print('generated', OUT)
