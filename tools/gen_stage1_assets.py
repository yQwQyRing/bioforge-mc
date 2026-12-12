"""阶段1资产 v2：按真实仪器结构重建方块模型，使用共享材质贴图，并生成预览页。"""
import os, zlib, struct, json, base64

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
PREVIEW = r'E:\工作站\BioForge\docs\assets-preview.html'


def png_bytes(px):
    # 物品贴图必须带 alpha 通道；RGB(2) 会让透明区域变成物品栏里的黑色方块。
    channels = len(px[0][0])
    color_type = 2 if channels == 3 else 6  # 2=RGB, 6=RGBA
    raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in px)
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)
    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, color_type, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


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


# ---------- 共享材质贴图 ----------
materials = {}


def material(name, draw):
    c = Canvas()
    draw(c)
    c.save(os.path.join(ROOT, 'textures', 'block', name + '.png'))
    materials[name] = c
    return c


def brush(base, dark, light):
    def f(c):
        c.rect(0, 0, 15, 15, base)
        for x in (1, 4, 7, 10, 13):
            c.line(x, 0, x, 15, dark)
        for x in (2, 8, 14):
            c.line(x, 0, x, 15, light)
    return f


material('mat_steel', brush((185, 190, 195), (160, 165, 170), (210, 215, 220)))
material('mat_dark', brush((48, 50, 55), (38, 40, 44), (66, 68, 74)))
material('mat_white', brush((235, 235, 232), (210, 210, 207), (250, 250, 248)))
material('mat_blue', lambda c: (c.rect(0, 0, 15, 15, (55, 105, 170)),
                               c.rect(0, 0, 15, 1, (95, 150, 210)),
                               c.rect(0, 14, 15, 15, (35, 75, 130))))
material('mat_glass', lambda c: (c.rect(0, 0, 15, 15, (185, 210, 225)),
                                c.line(2, 15, 10, 0, (225, 240, 250)),
                                c.line(4, 15, 12, 0, (225, 240, 250)),
                                c.rect(0, 0, 15, 0, (150, 180, 200))))
material('mat_green', lambda c: (c.rect(0, 0, 15, 15, (30, 70, 45)),
                                c.rect(2, 4, 13, 6, (110, 230, 130)),
                                c.rect(2, 9, 8, 11, (80, 190, 100))))
material('mat_red', lambda c: (c.rect(0, 0, 15, 15, (180, 45, 45)),
                              c.rect(3, 3, 12, 12, (230, 80, 80))))
material('mat_brass', lambda c: (c.rect(0, 0, 15, 15, (175, 140, 70)),
                                c.line(0, 4, 15, 4, (210, 180, 110)),
                                c.line(0, 11, 15, 11, (130, 100, 45))))
material('mat_lens', lambda c: (c.rect(0, 0, 15, 15, (40, 45, 50)),
                               c.disc(8, 8, 5, (60, 130, 190)),
                               c.disc(8, 8, 2, (150, 210, 240))))


# ---------- 物品贴图 ----------
item_textures = {}


def item(name, draw):
    c = Canvas()  # 透明底，物品栏直接透出原版槽位 UI
    draw(c)
    c.save(os.path.join(ROOT, 'textures', 'item', name + '.png'))
    item_textures[name] = c


def d_sampler(c):
    c.line(4, 13, 11, 3, (170, 175, 180)); c.line(5, 13, 12, 3, (110, 115, 120)); c.disc(12, 3, 2, (240, 240, 240))


def d_yeast(c):
    c.rect(3, 5, 12, 14, (130, 95, 55)); c.rect(4, 3, 11, 5, (215, 205, 175))
    for x, y in ((5, 7), (9, 6), (7, 9), (11, 10), (4, 11)): c.disc(x, y, 1, (240, 230, 190))


def d_microbe(c):
    c.disc(8, 8, 7, (225, 225, 225)); c.disc(8, 8, 5, (200, 205, 210))
    for x, y in ((6, 6), (10, 7), (7, 10), (11, 10)): c.disc(x, y, 1, (80, 160, 90))


def d_tissue(c):
    c.rect(5, 2, 10, 4, (150, 155, 160)); c.rect(4, 4, 11, 14, (225, 225, 230)); c.rect(5, 8, 10, 13, (170, 45, 45))


def d_ferment(c):
    c.rect(2, 4, 13, 14, (205, 185, 145)); c.rect(3, 2, 12, 4, (180, 160, 120))
    c.rect(5, 7, 10, 11, (245, 245, 245)); c.set(7, 6, (230, 230, 230))


def d_ethanol(c):
    c.rect(6, 1, 9, 3, (150, 155, 160)); c.rect(5, 3, 10, 14, (225, 235, 240)); c.rect(5, 8, 10, 13, (140, 200, 225))


def d_lactic(c):
    c.rect(5, 2, 10, 4, (200, 205, 210)); c.rect(4, 4, 11, 14, (245, 245, 240)); c.rect(5, 8, 10, 13, (235, 235, 220))


def d_medium(c):
    c.rect(7, 1, 9, 4, (200, 205, 210)); c.rect(4, 4, 12, 14, (230, 235, 235)); c.rect(5, 8, 11, 13, (190, 150, 80))


def d_identified(c):
    c.disc(8, 8, 7, (230, 230, 230)); c.disc(8, 8, 5, (205, 210, 215))
    c.disc(7, 7, 2, (80, 140, 200)); c.rect(3, 12, 8, 14, (250, 250, 245))


def d_crude(c):
    c.rect(2, 12, 13, 14, (180, 160, 120))
    for x, y in ((4, 11), (7, 10), (10, 11), (6, 8), (9, 8)): c.disc(x, y, 1, (210, 190, 150))


def d_spent(c):
    c.rect(4, 3, 11, 14, (150, 140, 120)); c.rect(5, 8, 10, 13, (95, 85, 65)); c.rect(4, 2, 11, 3, (190, 185, 170))


def d_spoiled(c):
    c.rect(4, 3, 11, 14, (160, 150, 130)); c.rect(5, 8, 10, 13, (80, 105, 60))
    for x, y in ((5, 7), (9, 6), (7, 5), (10, 9)): c.disc(x, y, 1, (100, 150, 80))


def d_nutrient(c):
    c.rect(6, 1, 9, 3, (120, 130, 135)); c.rect(5, 3, 10, 14, (235, 240, 235))
    c.rect(5, 7, 10, 13, (105, 195, 130)); c.rect(4, 4, 11, 4, (180, 190, 185))


def d_sample_crop(c):
    c.line(8, 14, 8, 6, (95, 145, 70))
    for x, y in ((7, 11), (9, 10), (7, 8), (9, 7)):
        c.disc(x, y, 2, (110, 180, 85))
    c.set(6, 10, (150, 210, 110)); c.set(10, 9, (150, 210, 110))


def d_culture(c):
    c.disc(8, 8, 7, (225, 230, 230)); c.disc(8, 8, 6, (190, 205, 210))
    c.disc(8, 8, 5, (205, 225, 205))
    for x, y in ((6, 6), (10, 7), (7, 10), (11, 10), (5, 9)):
        c.disc(x, y, 1, (80, 160, 95))


def d_plasmid(c, accent=None):
    for x in range(16):
        for y in range(16):
            d = (x - 7.5) ** 2 + (y - 7.5) ** 2
            if 18 <= d <= 32:
                c.set(x, y, (70, 130, 190))
            if 30 <= d <= 38:
                c.set(x, y, (45, 90, 140))
    if accent:
        c.rect(2, 6, 5, 8, accent)
        c.rect(10, 4, 13, 6, accent)


def d_gene_fragment(c):
    # 所有基因片段共用这张贴图；具体性状由物品标签（数据组件）区分。
    c.rect(1, 6, 14, 9, (235, 235, 230))
    c.rect(1, 6, 14, 6, (150, 155, 160))
    c.rect(1, 9, 14, 9, (150, 155, 160))
    for x, col in ((3, (205, 80, 80)), (6, (90, 180, 105)),
                   (9, (80, 130, 205)), (12, (205, 175, 70))):
        c.rect(x, 7, x + 1, 8, col)
    c.rect(2, 3, 6, 5, (120, 90, 180))


def d_strain(c, stable=False):
    c.disc(8, 8, 7, (230, 232, 228)); c.disc(8, 8, 6, (200, 210, 200))
    base = (80, 165, 90) if stable else (90, 150, 200)
    for x, y in ((6, 6), (10, 7), (7, 10), (11, 10), (5, 9)):
        c.disc(x, y, 2, base)
    if stable:
        c.rect(3, 12, 12, 14, (120, 190, 110))


def d_metabolite(c):
    c.rect(6, 1, 9, 3, (120, 125, 130)); c.rect(5, 3, 10, 14, (230, 235, 238))
    c.rect(5, 8, 10, 13, (200, 160, 80)); c.rect(4, 4, 11, 4, (180, 185, 190))


for n, d in [('sampler', d_sampler), ('wild_yeast', d_yeast), ('sample_microbe', d_microbe),
             ('tissue_sample', d_tissue), ('ferment_mix', d_ferment), ('ethanol', d_ethanol),
             ('lactic_acid', d_lactic), ('culture_medium', d_medium), ('identified_sample', d_identified),
             ('crude_product', d_crude), ('spent_broth', d_spent), ('spoiled_batch', d_spoiled),
             ('nutrient', d_nutrient), ('sample_crop', d_sample_crop), ('culture', d_culture),
             ('plasmid_empty', d_plasmid), ('gene_fragment', d_gene_fragment),
             ('metabolite', d_metabolite), ('strain_engineered', d_strain),
             ('strain_stable', lambda c: d_strain(c, True))]:
    item(n, d)

# 基因片段共用贴图：旧三个 ID 仍可读取旧存档，但外观与新 gene_fragment 一致。
gene_png = open(os.path.join(ROOT, 'textures', 'item', 'gene_fragment.png'), 'rb').read()
for legacy in ('gene_yield', 'gene_glow', 'gene_hardy'):
    with open(os.path.join(ROOT, 'textures', 'item', legacy + '.png'), 'wb') as f:
        f.write(gene_png)
    with open(os.path.join(ROOT, 'models', 'item', legacy + '.json'), 'w', encoding='utf-8') as f:
        json.dump({'parent': 'minecraft:item/generated',
                   'textures': {'layer0': 'bioforge:item/gene_fragment'}}, f, indent=2)

# ---------- 方块模型：按真实结构拆分多个部件 ----------
def E(frm, to, mat):
    return {'from': frm, 'to': to, 'mat': mat}


def full_faces(tex):
    return {f: {'texture': tex, 'uv': [0, 0, 16, 16]} for f in ('north', 'south', 'east', 'west', 'up', 'down')}


MACHINE_ELEMENTS = {
    'microscope_workbench': [
        E([2, 0, 2], [14, 1, 14], 'mat_dark'),
        E([3, 1, 3], [13, 2, 13], 'mat_white'),
        E([11, 1, 11], [14, 8, 14], 'mat_steel'),
        E([9, 8, 11], [13, 13, 14], 'mat_steel'),
        E([6, 11, 5], [11, 14, 10], 'mat_steel'),
        E([5, 13, 4], [7, 15, 6], 'mat_dark'),
        E([8, 13, 4], [10, 15, 6], 'mat_dark'),
        E([6, 9, 6], [9, 11, 9], 'mat_dark'),
        E([7, 8, 7], [8, 9, 8], 'mat_lens'),
        E([3, 5, 3], [11, 6, 11], 'mat_dark'),
        E([4, 6, 4], [6, 7, 6], 'mat_steel'),
        E([6, 2, 6], [9, 4, 9], 'mat_brass'),
    ],
    'autoclave': [
        E([1, 0, 1], [15, 13, 15], 'mat_steel'),
        E([1, 12, 0], [15, 15, 1], 'mat_white'),
        E([2, 13, 0], [5, 15, 0.6], 'mat_lens'),
        E([6, 13, 0.4], [7, 14, 0.7], 'mat_green'),
        E([8, 13, 0.4], [9, 14, 0.7], 'mat_red'),
        E([3, 3, 0], [13, 12, 0.8], 'mat_steel'),
        E([4, 4, 0.8], [12, 11, 1.0], 'mat_dark'),
        E([5, 5, 1.0], [11, 10, 1.2], 'mat_glass'),
        E([6, 6, 0.4], [10, 7, 1.4], 'mat_brass'),
    ],
    'shaker_incubator': [
        E([1, 0, 1], [15, 8, 15], 'mat_white'),
        E([11, 2, 0], [15, 6, 0.6], 'mat_white'),
        E([12, 3, 0.6], [13, 4, 0.9], 'mat_green'),
        E([14, 3, 0.6], [15, 4, 0.9], 'mat_red'),
        E([2, 8, 2], [14, 9, 14], 'mat_blue'),
        E([4, 9, 4], [7, 12, 7], 'mat_glass'),
        E([5, 12, 5], [6, 14, 6], 'mat_glass'),
        E([9, 9, 4], [12, 12, 7], 'mat_glass'),
        E([10, 12, 5], [11, 14, 6], 'mat_glass'),
        E([2, 9, 12], [14, 14, 13], 'mat_steel'),
    ],
    'centrifuge': [
        E([1, 0, 1], [15, 7, 15], 'mat_dark'),
        E([2, 2, 0], [14, 4, 0.6], 'mat_white'),
        E([3, 2, 0.6], [4, 3, 0.9], 'mat_green'),
        E([5, 2, 0.6], [6, 3, 0.9], 'mat_red'),
        E([1, 7, 1], [15, 9, 15], 'mat_steel'),
        E([3, 8, 3], [13, 9, 13], 'mat_glass'),
        E([7, 8, 7], [9, 10, 9], 'mat_steel'),
        E([5, 8, 7], [7, 9, 9], 'mat_lens'),
        E([9, 8, 7], [11, 9, 9], 'mat_lens'),
        E([7, 8, 5], [9, 9, 7], 'mat_lens'),
        E([7, 8, 9], [9, 9, 11], 'mat_lens'),
    ],
    'pcr_thermal_cycler': [
        E([1, 0, 1], [15, 6, 15], 'mat_dark'),
        E([3, 2, 0], [13, 4, 0.6], 'mat_white'),
        E([4, 2, 0.6], [5, 3, 0.9], 'mat_green'),
        E([6, 2, 0.6], [7, 3, 0.9], 'mat_red'),
        E([2, 6, 2], [14, 9, 14], 'mat_white'),
        E([4, 8, 1.4], [10, 9.5, 2], 'mat_green'),
        E([3, 6, 2], [5, 7, 2.2], 'mat_steel'),
        E([6, 6, 2], [8, 7, 2.2], 'mat_steel'),
        E([9, 6, 2], [11, 7, 2.2], 'mat_steel'),
    ],
    'fermentation_barrel': [
        E([1, 0, 1], [2, 14, 2], 'mat_steel'),
        E([14, 0, 1], [15, 14, 2], 'mat_steel'),
        E([1, 0, 14], [2, 14, 15], 'mat_steel'),
        E([14, 0, 14], [15, 14, 15], 'mat_steel'),
        E([2, 1, 2], [14, 2, 14], 'mat_steel'),
        E([3, 2, 3], [13, 12, 13], 'mat_glass'),
        E([2, 12, 2], [14, 14, 14], 'mat_steel'),
        E([5, 14, 5], [7, 15, 7], 'mat_brass'),
        E([9, 14, 5], [11, 15, 7], 'mat_red'),
        E([7, 0, 0], [9, 2, 2], 'mat_brass'),
    ],
}

def nudge(frm, to, k):
    """给每个部件加一个肉眼不可见的微小错层，避免共面 Z-fighting（贴图频闪）。
    步长取非整数倍，避免不同部件的原始坐标恰好抵消偏移后再次共面。"""
    d = round(k * 0.013, 3)
    return ([round(v + d, 3) for v in frm], [round(v + d, 3) for v in to])


for name, elems in MACHINE_ELEMENTS.items():
    # 第一块是完整底板，封住 y=0 平面，避免从下往上看到机器内部（底部透视）。
    parts = [E([0, 0, 0], [16, 0.5, 16], 'mat_dark')] + elems
    obj = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
    for i, e in enumerate(parts):
        tex = 'bioforge:block/' + e['mat']
        obj['textures'][e['mat']] = tex
        frm, to = nudge(e['from'], e['to'], i)
        obj['elements'].append({'from': frm, 'to': to, 'faces': full_faces('#' + e['mat'])})
    obj['textures']['particle'] = 'bioforge:block/' + elems[0]['mat']
    p = os.path.join(ROOT, 'models', 'block', name + '.json')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)

for name in list(MACHINE_ELEMENTS) + list(item_textures):
    p = os.path.join(ROOT, 'models', 'item', name + '.json')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    parent = 'bioforge:block/' + name if name in MACHINE_ELEMENTS else 'minecraft:item/generated'
    obj = {'parent': parent}
    if name not in MACHINE_ELEMENTS:
        obj['textures'] = {'layer0': 'bioforge:item/' + name}
    with open(p, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


# ---------- 预览页 ----------
def shade(c, k):
    return '#%02x%02x%02x' % tuple(min(255, round(v * k)) for v in c)


def svg_for(name, elems):
    scale = 6.5
    ox, oy = 100, 135

    def proj(x, y, z):
        return (ox + (x - z) * scale, oy + (x + z) * 0.5 * scale - y * scale)

    out = []
    for e in sorted(elems, key=lambda e: sum(e['from'])):
        x0, y0, z0 = e['from']
        x1, y1, z1 = e['to']
        base = materials[e['mat']].avg()
        quads = [
            ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], 1.0),
            ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], 0.78),
            ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], 0.62),
        ]
        for pts, k in quads:
            p = ' '.join('%.1f,%.1f' % proj(*v) for v in pts)
            out.append(f'<polygon points="{p}" fill="{shade(base,k)}" stroke="#333" stroke-width="0.7"/>')
    return f'<svg viewBox="0 0 200 160" width="200" height="160">' + ''.join(out) + '</svg>'


def b64(name, folder):
    return base64.b64encode(open(os.path.join(ROOT, 'textures', folder, name + '.png'), 'rb').read()).decode()


html = ['<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>BioForge 阶段1 模型预览 v2</title>',
        '<style>body{font-family:system-ui,sans-serif;background:#f6f6f4;color:#222;margin:24px}',
        'h1{font-size:22px}h2{font-size:16px;margin-top:32px;border-bottom:1px solid #ccc;padding-bottom:6px}',
        '.grid{display:flex;flex-wrap:wrap;gap:16px}.card{background:#fff;border:1px solid #ddd;border-radius:8px;padding:12px;text-align:center;width:200px}',
        '.card img{width:128px;height:128px;image-rendering:pixelated;background:#eee;border:1px solid #ccc}',
        '.card svg{background:#fafafa;border:1px solid #ddd;border-radius:4px}',
        '.label{font-size:12px;margin-top:8px}',
        'p.note{color:#666;font-size:13px;max-width:900px}</style></head><body>',
        '<h1>BioForge 阶段1 模型预览 v2</h1>',
        '<p class="note">已按真实仪器结构重做：显微镜含镜臂/载物台/双目镜头；灭菌锅为方形腔体+圆形门+压力表；摇床有翻盖与两只锥形瓶；离心机开盖露出转子；PCR 仪有顶部显示面板；发酵罐为钢架玻璃罐。模型预览由实际方块模型 JSON 的几何体投影生成。</p>',
        '<h2>机器方块模型</h2><div class="grid">']
for name, elems in MACHINE_ELEMENTS.items():
    html.append(f'<div class="card">{svg_for(name, elems)}<div class="label">{name}</div></div>')
html.append('</div><h2>共享材质贴图（原始 16×16）</h2><div class="grid">')
for name in materials:
    html.append(f'<div class="card"><img src="data:image/png;base64,{b64(name,"block")}"><div class="label">{name}.png</div></div>')
html.append('</div><h2>物品贴图</h2><div class="grid">')
for name in item_textures:
    html.append(f'<div class="card"><img src="data:image/png;base64,{b64(name,"item")}"><div class="label">{name}.png</div></div>')
html.append('</div></body></html>')
with open(PREVIEW, 'w', encoding='utf-8') as f:
    f.write(''.join(html))

print('materials:', len(materials), 'items:', len(item_textures), 'machines:', len(MACHINE_ELEMENTS))
