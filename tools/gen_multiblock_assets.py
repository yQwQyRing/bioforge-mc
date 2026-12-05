"""阶段2 沉浸工程风格多方块资产：结构部件方块、工程师锤、结构图手册页。
复用阶段1的共享材质贴图；PNG 严格 color type 与通道一致。
"""
import os
import zlib
import struct
import json
import base64

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
MANUAL = r'E:\工作站\BioForge\docs\multiblock-blueprints.html'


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


# ---------- 结构部件贴图（复用 block 材质目录） ----------
def mat_frame(c):
    """钢架：银灰工字梁 + 铆钉。"""
    c.rect(0, 0, 15, 15, (105, 110, 116))
    c.rect(0, 0, 15, 3, (170, 175, 180))
    c.rect(0, 12, 15, 15, (170, 175, 180))
    c.rect(6, 0, 9, 15, (140, 145, 150))
    for x in (2, 13):
        for y in (1, 14):
            c.disc(x, y, 1, (210, 212, 215))


def mat_glass(c):
    """钢化观察窗：淡蓝玻璃 + 金属边框 + 高光。"""
    c.rect(0, 0, 15, 15, (140, 175, 195))
    c.rect(0, 0, 15, 1, (70, 80, 88))
    c.rect(0, 14, 15, 15, (70, 80, 88))
    c.rect(0, 0, 1, 15, (70, 80, 88))
    c.rect(14, 0, 15, 15, (70, 80, 88))
    c.line(2, 14, 11, 2, (215, 235, 245))
    c.line(4, 14, 13, 3, (200, 225, 240))


def mat_pipe(c):
    """铜管：橙色铜质 + 法兰接头。"""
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


# ---------- 工程师锤物品贴图 ----------
c = Canvas((0, 0, 0))
c.line(3, 13, 10, 6, (120, 80, 45))       # 木柄
c.line(4, 14, 11, 7, (90, 60, 35))
c.rect(8, 2, 14, 7, (150, 155, 160))      # 锤头
c.rect(8, 2, 14, 3, (200, 205, 210))
c.rect(8, 6, 14, 7, (100, 105, 110))
c.rect(10, 3, 11, 6, (70, 75, 80))
c.save(os.path.join(ROOT, 'textures', 'item', 'engineers_hammer.png'))


# ---------- 方块模型 ----------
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

# 基因编辑器主控制器：重做为嵌入前面板的控制器（仅一格），带朝向
GENE_EDITOR_PARTS = [
    E([0, 0, 0], [16, 1, 16], 'mat_dark'),
    E([1, 1, 1], [15, 15, 3], 'mat_white'),   # 背板
    E([2, 3, 0], [14, 13, 1], 'mat_green'),   # 前面显示屏
    E([3, 5, 0], [13, 6, 1], 'mat_blue'),
    E([3, 8, 0], [9, 9, 1], 'mat_lens'),
    E([10, 8, 0], [13, 9, 1], 'mat_red'),
    E([1, 1, 1], [2, 15, 15], 'mat_steel'),
    E([14, 1, 1], [15, 15, 15], 'mat_steel'),
]


def build_model(name, elems, base_mat):
    parts = [E([0, 0, 0], [16, 0.5, 16], 'mat_dark')] + elems
    obj = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
    for i, e in enumerate(parts):
        obj['textures'][e['mat']] = 'bioforge:block/' + e['mat']
        frm, to = nudge(e['from'], e['to'], i)
        obj['elements'].append({'from': frm, 'to': to, 'faces': full_faces('#' + e['mat'])})
    obj['textures']['particle'] = 'bioforge:block/' + base_mat
    path = os.path.join(ROOT, 'models', 'block', name + '.json')
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)


for name, elems in PART_BLOCKS.items():
    build_model(name, elems, elems[0]['mat'])
    with open(os.path.join(ROOT, 'blockstates', name + '.json'), 'w', encoding='utf-8') as f:
        json.dump({'variants': {'': {'model': 'bioforge:block/' + name}}}, f, indent=2)
    with open(os.path.join(ROOT, 'models', 'item', name + '.json'), 'w', encoding='utf-8') as f:
        json.dump({'parent': 'bioforge:block/' + name}, f, indent=2)

# 主控制器模型（朝北），blockstates 用 y 旋转生成四朝向
build_model('gene_editor', GENE_EDITOR_PARTS, 'mat_dark')


# ---------- 组装后的整体大模型（IE 焦炉式） ----------
# 控制器在图纸局部 (1,1,0)，3x3x3 结构相对控制器方块原点占：
#   x: -16..32, y: -16..32, z: -32..16（像素，1 格 = 16）
# 外壳整体外扩 0.4 像素包住内部零散部件，避免共面 Z-fighting。
# 方块模型 elements 允许超出 [0,16]，渲染时按 blockstate 的 facing 旋转。
def build_formed_model():
    mats = set()
    elements = []

    def solid(frm, to, mat, faces=None):
        mats.add(mat)
        fs = faces or ('north', 'south', 'east', 'west', 'up', 'down')
        elements.append({
            'from': frm, 'to': to,
            'faces': {f: {'texture': '#' + mat, 'uv': [0, 0, 16, 16]} for f in fs}
        })

    # 机柜外壳：结构占 x[-16,32] y[-16,32] z[-32,16]；外壳外扩 0.4 包住内部部件
    # 左右侧板、背板(+Z)、底板、顶板（前脸 -Z 留空做面板）
    solid([-16.4, -16.4, -32.4], [-14.4, 32.4, 16.4], 'mat_steel')
    solid([30.4, -16.4, -32.4], [32.4, 32.4, 16.4], 'mat_steel')
    solid([-14.4, -16.4, 14.4], [30.4, 32.4, 16.4], 'mat_dark')
    solid([-14.4, -16.4, -32.4], [30.4, -14.4, 14.4], 'mat_dark')
    solid([-14.4, 30.4, -32.4], [30.4, 32.4, 14.4], 'mat_steel')

    # 前面板（朝 -Z，即 facing 面）整体钢板 + 分格细节
    solid([-14.4, -14.4, -32.4], [30.4, 30.4, -30.6], 'mat_dark',
          faces=('north',))
    # 上沿控制条形屏
    solid([-12, 22, -32.6], [28, 28, -32.5], 'mat_green', faces=('north',))
    solid([-12, 24, -32.7], [4, 26, -32.6], 'mat_blue', faces=('north',))
    # 中央观察窗
    solid([-12, 0, -32.6], [12, 20, -32.5], 'mat_lens', faces=('north',))
    solid([-11, 1, -32.7], [11, 19, -32.6], 'mat_glass', faces=('north',))
    # 右侧仪表盘：指示灯 + 旋钮
    solid([14, 20, -32.6], [28, 28, -32.5], 'mat_white', faces=('north',))
    for y in (22, 25):
        solid([16, y, -32.8], [19, y + 2, -32.7], 'mat_red', faces=('north',))
        solid([21, y, -32.8], [24, y + 2, -32.7], 'mat_blue', faces=('north',))
    solid([26, 22, -32.8], [28, 25, -32.7], 'mat_brass', faces=('north',))
    # 下部通风格栅
    for x in range(-10, 28, 6):
        solid([x, 0, -32.7], [x + 3, 6, -32.6], 'mat_frame', faces=('north',))

    # 框架立柱（四角，包住边角缝）
    for x in (-16.4, 30.4):
        for z in (-32.4, 14.4):
            solid([x, -16.4, z], [x + 2, 32.4, z + 2], 'mat_frame')

    # 顶部排风铜管 + 法兰
    solid([8, 32.4, -20], [14, 40, -14], 'mat_pipe')
    solid([6, 38, -22], [16, 40, -12], 'mat_brass')

    # 侧面加强筋
    for y in (-8, 12):
        solid([32.4, y, -30.4], [32.6, y + 2, 14.4], 'mat_frame',
              faces=('east',))

    obj = {
        'parent': 'minecraft:block/block',
        'textures': {m: 'bioforge:block/' + m for m in sorted(mats)},
        'elements': elements,
    }
    obj['textures']['particle'] = 'bioforge:block/mat_steel'
    path = os.path.join(ROOT, 'models', 'block', 'gene_editor_formed.json')
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
    return path, len(elements)


formed_path, formed_count = build_formed_model()
facings = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
variants = {}
for facing, yaw in facings.items():
    variants['facing=' + facing + ',assembled=false'] = {
        'model': 'bioforge:block/gene_editor', 'y': yaw}
    variants['facing=' + facing + ',assembled=true'] = {
        'model': 'bioforge:block/gene_editor_formed', 'y': yaw}
with open(os.path.join(ROOT, 'blockstates', 'gene_editor.json'), 'w', encoding='utf-8') as f:
    json.dump({'variants': variants}, f, indent=2)
print('formed model:', formed_path, 'elements:', formed_count)

# 工程师锤物品模型
with open(os.path.join(ROOT, 'models', 'item', 'engineers_hammer.json'), 'w', encoding='utf-8') as f:
    json.dump({'parent': 'minecraft:item/generated',
               'textures': {'layer0': 'bioforge:item/engineers_hammer'}}, f, indent=2)


# ---------- 结构图手册页（分层展示 3D 图纸） ----------
COLORS = {
    'F': ('#8d949c', '钢架'),
    'G': ('#8cb3d0', '观察窗'),
    'C': ('#6f9fd0', '冷藏模块'),
    'P': ('#c07a3c', '铜管'),
    'M': ('#4caf7d', '主控制器'),
    '*': ('#e8e8e4', '反应腔（空）'),
    '.': ('#ffffff', '必须为空'),
}


def gene_editor_layers():
    # 与 MultiblockPatterns.GENE_EDITOR 保持一致，按 y(层)→z(行)→x(列)
    return [
        ['FFF', 'FCF', 'FFF'],
        ['FMG', 'C*C', 'GGG'],
        ['FFF', 'FPF', 'FFF'],
    ]


def layer_table(rows, title):
    out = [f'<h3>{title}</h3><table>']
    for row in rows:
        out.append('<tr>')
        for ch in row:
            color, name = COLORS[ch]
            out.append(f'<td title="{name}" style="background:{color}">{ch}</td>')
        out.append('</tr>')
    out.append('</table>')
    return ''.join(out)


legend = ''.join(
    f'<span class="key"><i style="background:{c}"></i>{ch} {n}</span>'
    for ch, (c, n) in COLORS.items())

layers = gene_editor_layers()
html = [
    '<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">',
    '<title>BioForge 多方块结构图</title>',
    '<style>body{font-family:system-ui,sans-serif;background:#f6f6f4;color:#222;margin:24px}',
    'h1{font-size:22px}h2{font-size:18px;margin-top:28px}h3{font-size:14px;margin:14px 0 4px}',
    'p{color:#666;font-size:13px;max-width:900px;line-height:1.6}',
    '.grid{display:flex;gap:18px;flex-wrap:wrap}.layers{display:flex;gap:14px;flex-wrap:wrap}',
    'table{border-collapse:separate;border-spacing:2px}',
    'td{width:38px;height:38px;text-align:center;font-weight:bold;border-radius:4px;border:1px solid #999}',
    '.key{display:inline-flex;align-items:center;margin:4px 12px 4px 0;font-size:13px}',
    '.key i{width:14px;height:14px;display:inline-block;margin-right:5px;border:1px solid #888;border-radius:3px}',
    '.card{background:#fff;border:1px solid #ddd;border-radius:8px;padding:14px}',
    '</style></head><body>',
    '<h1>BioForge 多方块结构图（沉浸工程风格）</h1>',
    '<p>按图逐层摆放结构部件方块，搭好后在<strong>主控制器</strong>（图中 M）前用<strong>工程师锤</strong>右键激活。',
    '激活后零散部件会被一台完整的 3×3×3 机柜外壳包住（沉浸工程焦炉式视觉），再次右键拆散后恢复零散部件；',
    '拆掉任意部件后机器自动停机并收起外壳。图纸方向：从上往下读，每层是一张俯视图（行=z，列=x），',
    '主控制器朝向决定图纸相对世界的旋转。</p>',
    f'<div class="card">{legend}</div>',
    '<h2>阶段2 · 基因编辑器（3×3×3 生物安全柜）</h2>',
    '<div class="card"><div class="layers">',
]
for i, rows in enumerate(layers):
    html.append(f'<div>{layer_table(rows, "第 " + str(i) + " 层（从下往上）")}</div>')
html.append('</div></div>')
html.append(
    '<h2>阶段3 · 工业发酵罐（5×5×5，框架预留）</h2>'
    '<p>阶段3 生物反应器将复用同一套结构部件与校验框架，仅替换为 5×5×5 图纸。此处展示图纸草案。</p>'
    '<div class="card">5×5×5 图纸在 <code>MultiblockPatterns.BIOREACTOR</code> 中程序化生成，'
    '阶段3 接入控制器方块时直接启用。</div>'
    '</body></html>')
with open(MANUAL, 'w', encoding='utf-8') as f:
    f.write(''.join(html))

print('multiblock assets generated; manual:', MANUAL)
