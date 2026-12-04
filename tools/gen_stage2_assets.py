"""阶段2 基因工程资产：生物安全柜 / 冷藏模块模型、新物品贴图、离线预览页。
复用阶段1的共享材质贴图，不改动阶段1脚本与预览页。
PNG 写入严格遵循 color type 与实际通道数一致（避免 Minecraft 解码器拒绝加载）。
"""
import os
import zlib
import struct
import json
import base64

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
PREVIEW = r'E:\工作站\BioForge\docs\assets-stage2-preview.html'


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

    def avg(self):
        vals = [p for row in self.px for p in row]
        return tuple(round(sum(v[i] for v in vals) / len(vals)) for i in range(3))


# ---------- 阶段2 新物品贴图 ----------
item_textures = {}


def item(name, draw):
    c = Canvas((0, 0, 0))
    draw(c)
    c.save(os.path.join(ROOT, 'textures', 'item', name + '.png'))
    item_textures[name] = c


def d_restriction_enzyme(c):
    """限制酶：带紫色液体与标签的滴瓶。"""
    c.rect(6, 1, 9, 3, (90, 95, 105))          # 瓶盖
    c.rect(5, 3, 10, 14, (228, 232, 235))      # 瓶身
    c.rect(5, 8, 10, 13, (155, 80, 190))       # 酶液
    c.rect(5, 9, 10, 9, (200, 140, 225))
    c.rect(4, 4, 11, 4, (180, 185, 190))
    c.rect(3, 10, 4, 12, (245, 245, 240))      # 标签
    c.set(5, 11, (60, 60, 70))


def d_recombinant_plasmid(c):
    """重组质粒：环状 DNA，带三段彩色插入片段。"""
    for x in range(16):
        for y in range(16):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if 20 <= d <= 34:
                c.set(x, y, (70, 130, 190))
            if 32 <= d <= 40:
                c.set(x, y, (45, 90, 140))
    c.rect(2, 6, 5, 8, (200, 80, 80))          # yield_up
    c.rect(10, 4, 13, 6, (90, 200, 110))       # bioluminescent
    c.rect(9, 11, 12, 13, (220, 175, 70))      # stress_tolerant
    c.set(7, 7, (230, 235, 240))
    c.set(8, 8, (230, 235, 240))


def d_failed_culture(c):
    """失败培养物：浑浊灰绿培养液与杂菌斑点。"""
    c.rect(3, 3, 12, 14, (195, 195, 185))
    c.rect(4, 4, 11, 13, (110, 125, 95))
    c.rect(4, 2, 11, 3, (150, 155, 145))
    c.disc(6, 7, 2, (65, 80, 50))
    c.disc(10, 10, 2, (70, 55, 45))
    for x, y in ((5, 12), (9, 6), (11, 5), (4, 9)):
        c.disc(x, y, 1, (45, 50, 40))


item('restriction_enzyme', d_restriction_enzyme)
item('recombinant_plasmid', d_recombinant_plasmid)
item('failed_culture', d_failed_culture)


# ---------- 多方块模型 ----------
def E(frm, to, mat):
    return {'from': frm, 'to': to, 'mat': mat}


def full_faces(tex):
    return {f: {'texture': tex, 'uv': [0, 0, 16, 16]}
            for f in ('north', 'south', 'east', 'west', 'up', 'down')}


NEW_BLOCKS = {
    # 生物安全柜：钢制柜体 + 前玻璃观察窗 + 顶部风机 + UV 灯 + 工作台 + 控制面板
    'gene_editor': [
        E([1, 0, 1], [15, 2, 15], 'mat_dark'),
        E([1, 2, 1], [15, 11, 2], 'mat_white'),
        E([1, 2, 14], [15, 11, 15], 'mat_white'),
        E([1, 2, 2], [2, 11, 14], 'mat_white'),
        E([14, 2, 2], [15, 11, 14], 'mat_white'),
        E([2, 2, 2], [14, 10, 14], 'mat_glass'),
        E([2, 10, 2], [14, 12, 14], 'mat_steel'),
        E([1, 12, 1], [15, 15, 15], 'mat_white'),
        E([4, 14, 4], [12, 15, 12], 'mat_dark'),
        E([6, 12, 6], [10, 14, 10], 'mat_steel'),
        E([2, 3, 0], [5, 5, 0.6], 'mat_blue'),
        E([6, 3, 0.6], [7, 4, 0.9], 'mat_green'),
        E([8, 3, 0.6], [9, 4, 0.9], 'mat_red'),
        E([11, 3, 0], [14, 5, 0.6], 'mat_lens'),
    ],
    # 冷藏模块：保温箱体 + 制冷面板 + 通风百叶 + 温度显示
    'cryo_module': [
        E([1, 0, 1], [15, 13, 15], 'mat_white'),
        E([1, 1, 0], [15, 12, 0.7], 'mat_blue'),
        E([2, 3, 0.7], [14, 10, 0.9], 'mat_steel'),
        E([3, 4, 0.7], [13, 4.6, 1.0], 'mat_dark'),
        E([3, 6, 0.7], [13, 6.6, 1.0], 'mat_dark'),
        E([3, 8, 0.7], [13, 8.6, 1.0], 'mat_dark'),
        E([3, 11, 0], [8, 12, 0.6], 'mat_green'),
        E([9, 11, 0], [14, 12, 0.6], 'mat_lens'),
        E([2, 13, 2], [14, 15, 14], 'mat_steel'),
    ],
}


def nudge(frm, to, k):
    d = round(k * 0.013, 3)
    return ([round(v + d, 3) for v in frm], [round(v + d, 3) for v in to])


for name, elems in NEW_BLOCKS.items():
    parts = [E([0, 0, 0], [16, 0.5, 16], 'mat_dark')] + elems
    obj = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
    for i, e in enumerate(parts):
        obj['textures'][e['mat']] = 'bioforge:block/' + e['mat']
        frm, to = nudge(e['from'], e['to'], i)
        obj['elements'].append({'from': frm, 'to': to,
                                'faces': full_faces('#' + e['mat'])})
    obj['textures']['particle'] = 'bioforge:block/' + elems[0]['mat']
    path = os.path.join(ROOT, 'models', 'block', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)

    state_path = os.path.join(ROOT, 'blockstates', name + '.json')
    os.makedirs(os.path.dirname(state_path), exist_ok=True)
    with open(state_path, 'w', encoding='utf-8') as f:
        json.dump({'variants': {'': {'model': 'bioforge:block/' + name}}}, f, indent=2)

    item_path = os.path.join(ROOT, 'models', 'item', name + '.json')
    with open(item_path, 'w', encoding='utf-8') as f:
        json.dump({'parent': 'bioforge:block/' + name}, f, indent=2)

for name in item_textures:
    path = os.path.join(ROOT, 'models', 'item', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'bioforge:item/' + name}}, f, indent=2)


# ---------- 预览页 ----------
def shade(c, k):
    return '#%02x%02x%02x' % tuple(min(255, round(v * k)) for v in c)


# 从阶段1脚本生成的共享材质读取平均色，用于 SVG 投影
material_avg = {}
for mat in ('mat_steel', 'mat_dark', 'mat_white', 'mat_glass', 'mat_blue',
            'mat_green', 'mat_red', 'mat_brass', 'mat_lens'):
    path = os.path.join(ROOT, 'textures', 'block', mat + '.png')
    if not os.path.exists(path):
        continue
    raw = open(path, 'rb').read()
    # 只用于预览配色，固定 sample：读取 PNG 解码较繁琐，用预设近似值
    material_avg[mat] = {
        'mat_steel': (185, 190, 195), 'mat_dark': (48, 50, 55),
        'mat_white': (235, 235, 232), 'mat_glass': (185, 210, 225),
        'mat_blue': (55, 105, 170), 'mat_green': (30, 70, 45),
        'mat_red': (180, 45, 45), 'mat_brass': (175, 140, 70),
        'mat_lens': (60, 100, 160),
    }[mat]


def svg_for(name, elems):
    scale, ox, oy = 6.5, 100, 135

    def proj(x, y, z):
        return (ox + (x - z) * scale, oy + (x + z) * 0.5 * scale - y * scale)

    out = []
    for e in sorted(elems, key=lambda e: sum(e['from'])):
        x0, y0, z0 = e['from']
        x1, y1, z1 = e['to']
        base = material_avg[e['mat']]
        quads = [
            ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], 1.0),
            ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], 0.78),
            ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], 0.62),
        ]
        for pts, k in quads:
            p = ' '.join('%.1f,%.1f' % proj(*v) for v in pts)
            out.append(f'<polygon points="{p}" fill="{shade(base,k)}" '
                       f'stroke="#333" stroke-width="0.7"/>')
    return f'<svg viewBox="0 0 200 160" width="200" height="160">' + ''.join(out) + '</svg>'


def b64(name, folder):
    return base64.b64encode(open(os.path.join(ROOT, 'textures', folder, name + '.png'), 'rb').read()).decode()


html = ['<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">'
        '<title>BioForge 阶段2 资产预览</title>',
        '<style>body{font-family:system-ui,sans-serif;background:#f6f6f4;color:#222;margin:24px}',
        'h1{font-size:22px}h2{font-size:16px;margin-top:32px;border-bottom:1px solid #ccc;padding-bottom:6px}',
        '.grid{display:flex;flex-wrap:wrap;gap:16px}.card{background:#fff;border:1px solid #ddd;'
        'border-radius:8px;padding:12px;text-align:center;width:200px}',
        '.card img{width:128px;height:128px;image-rendering:pixelated;background:#eee;border:1px solid #ccc}',
        '.card svg{background:#fafafa;border:1px solid #ddd;border-radius:4px}',
        '.label{font-size:12px;margin-top:8px}',
        'p.note{color:#666;font-size:13px;max-width:900px}</style></head><body>',
        '<h1>BioForge 阶段2 资产预览（基因工程）</h1>',
        '<p class="note">生物安全柜为钢制柜体+玻璃观察窗+顶部风机+UV灯与控制面板；'
        '冷藏模块为保温箱体+制冷面板+通风百叶。两个方块均已加底板并做微量错层防 Z-fighting。'
        '模型预览由实际方块模型 JSON 的几何体投影生成。</p>',
        '<h2>多方块结构</h2><div class="grid">']
for name, elems in NEW_BLOCKS.items():
    html.append(f'<div class="card">{svg_for(name, elems)}<div class="label">{name}</div></div>')
html.append('</div><h2>新物品贴图</h2><div class="grid">')
for name in item_textures:
    html.append(f'<div class="card"><img src="data:image/png;base64,{b64(name,"item")}">'
                f'<div class="label">{name}.png</div></div>')
html.append('</div></body></html>')
with open(PREVIEW, 'w', encoding='utf-8') as f:
    f.write(''.join(html))

print('stage2 blocks:', len(NEW_BLOCKS), 'items:', len(item_textures))
