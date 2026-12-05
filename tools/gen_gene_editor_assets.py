"""阶段2 单方块「质粒构建仪」资产：缓冲液贴图、方块模型、GUI 背景与预览页。

只使用 Python 标准库；PNG 的 color type 与实际通道数严格一致。
"""
import base64
import json
import os
import struct
import zlib

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
PREVIEW = r'E:\工作站\BioForge\docs\gene-editor.html'


def write_png(path, pixels, width, height, channels=4):
    color_type = 2 if channels == 3 else 6
    raw = b''.join(b'\x00' + bytes(v for p in row for v in p) for row in pixels)

    def chunk(tag, data):
        return (struct.pack('>I', len(data)) + tag + data
                + struct.pack('>I', zlib.crc32(tag + data) & 0xFFFFFFFF))

    png = (b'\x89PNG\r\n\x1a\n'
           + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, color_type, 0, 0, 0))
           + chunk(b'IDAT', zlib.compress(raw, 9))
           + chunk(b'IEND', b''))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(png)
    return path


class ItemCanvas:
    """16x16 物品贴图画布。"""

    def __init__(self):
        self.px = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, y0), min(16, y1 + 1)):
            for x in range(max(0, x0), min(16, x1 + 1)):
                self.px[y][x] = color

    def save(self, name):
        write_png(os.path.join(ROOT, 'textures', 'item', name + '.png'), self.px, 16, 16)


# ---------- 缓冲液：淡蓝色的电泳/连接反应缓冲液滴瓶 ----------
c = ItemCanvas()
c.rect(6, 1, 9, 3, (95, 100, 108, 255))        # 瓶盖
c.rect(5, 3, 10, 14, (232, 238, 242, 255))     # 瓶身
c.rect(5, 7, 10, 13, (105, 185, 225, 255))     # 缓冲液
c.rect(5, 7, 10, 7, (190, 235, 250, 255))      # 液面高光
c.rect(4, 4, 11, 4, (175, 182, 188, 255))      # 瓶颈刻度
c.rect(3, 10, 4, 12, (248, 248, 242, 255))     # 标签
c.rect(5, 11, 5, 11, (40, 90, 125, 255))
c.save('buffer_solution')

with open(os.path.join(ROOT, 'models', 'item', 'buffer_solution.json'), 'w', encoding='utf-8') as f:
    json.dump({'parent': 'minecraft:item/generated',
               'textures': {'layer0': 'bioforge:item/buffer_solution'}}, f, indent=2)


# ---------- GUI 背景 176x166：仿 Minecraft 原版功能方块 ----------
# 经典原版配色：外框上/左高光、下/右阴影，面板 #c6c6c6，槽位内凹。
W, H = 176, 166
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


class GuiCanvas:
    def __init__(self):
        self.px = [[PANEL for _ in range(W)] for _ in range(H)]

    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, y0), min(H, y1 + 1)):
            for x in range(max(0, x0), min(W, x1 + 1)):
                self.px[y][x] = color

    def hline(self, y, x0, x1, color):
        self.rect(x0, y, x1, y, color)

    def slot(self, x, y, border=SLOT_BORDER):
        """与原版物品栏一致的内凹 18x18 槽位。"""
        self.rect(x - 1, y - 1, x + 18, y + 18, border)
        self.rect(x, y, x + 17, y + 17, SLOT_BG)
        self.rect(x, y, x + 17, y, SLOT_SHADE)
        self.rect(x, y, x, y + 17, SLOT_SHADE)
        self.rect(x, y + 17, x + 17, y + 17, SLOT_LIGHT)
        self.rect(x + 17, y, x + 17, y + 17, SLOT_LIGHT)


gui = GuiCanvas()
gui.rect(0, 0, W - 1, 1, FRAME_LIGHT)
gui.rect(0, 0, 1, H - 1, FRAME_LIGHT)
gui.rect(0, H - 2, W - 1, H - 1, FRAME_DARK)
gui.rect(W - 2, 0, W - 1, H - 1, FRAME_DARK)

# 质粒 → 5 个基因槽（编码里按填入数量开放前 3~5 个）→ 缓冲液 + 限制酶 → 产物
gui.slot(8, 32)
for x in (44, 68, 92, 116, 140):
    gui.slot(x, 32)
gui.slot(8, 54)
gui.slot(32, 54)
gui.slot(140, 54)

# 进度轨道：运行时用原版熔炉式橙黄填充覆盖内部
gui.rect(56, 58, 132, 66, TRACK)
gui.rect(57, 59, 131, 65, TRACK_INNER)

gui.hline(80, 4, 171, SEPARATOR)

for row in range(3):
    for col in range(9):
        gui.slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    gui.slot(8 + col * 18, 142)

gui_png = write_png(os.path.join(ROOT, 'textures', 'gui', 'gene_editor.png'),
                    gui.px, W, H)


# ---------- 单方块模型 ----------
def elem(frm, to, mat):
    return (frm, to, mat)


def nudge(frm, to, k):
    d = round(k * 0.013, 3)
    return ([round(v + d, 3) for v in frm], [round(v + d, 3) for v in to])


MATS = ('mat_dark', 'mat_white', 'mat_steel', 'mat_glass', 'mat_blue',
        'mat_green', 'mat_red', 'mat_brass', 'mat_lens', 'mat_frame')
ELEMENTS = [
    elem([0, 0, 0], [16, 1.5, 16], 'mat_dark'),          # 防滑底座
    elem([1, 1.5, 1], [15, 13, 15], 'mat_white'),        # 仪器主体
    elem([1, 1.5, 1], [2, 13, 15], 'mat_steel'),         # 左侧板
    elem([14, 1.5, 1], [15, 13, 15], 'mat_steel'),       # 右侧板
    elem([1, 13, 1], [15, 15, 15], 'mat_white'),         # 顶盖
    elem([4, 15, 4], [12, 15.6, 12], 'mat_dark'),        # 顶部散热格栅底座
    elem([2, 3, 0], [14, 12, 0.8], 'mat_dark'),          # 前面板
    elem([3, 9, 0], [13, 11, 0.8], 'mat_green'),         # 状态显示屏
    elem([4, 9.8, 0.85], [9, 10.4, 0.95], 'mat_blue'),   # 屏幕内容
    elem([10, 9.8, 0.85], [12, 10.4, 0.95], 'mat_red'),  # 报警灯
    elem([2, 12, 0], [14, 14, 0.6], 'mat_glass'),        # 观察窗
]
# 5 个基因槽指示灯：前三格常亮，后两格为预留指示（与 GUI 解锁规则对应）
for i in range(5):
    x0 = 3 + i * 2.3
    ELEMENTS.append(elem([x0, 4, 0], [x0 + 1.9, 6, 0.85],
                         'mat_blue' if i < 3 else 'mat_lens'))
ELEMENTS += [
    elem([3, 7, 0], [6.5, 8.6, 0.85], 'mat_lens'),       # 缓冲液仓
    elem([7.2, 7, 0], [10.7, 8.6, 0.85], 'mat_red'),     # 限制酶仓
    elem([11.4, 7, 0], [14, 8.6, 0.85], 'mat_brass'),    # 产物 tray
    elem([2, 2, 0], [14, 2.6, 0.8], 'mat_frame'),        # 前面板下沿
]

obj = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
for i, (frm, to, mat) in enumerate(ELEMENTS):
    frm, to = nudge(frm, to, i)
    obj['textures']['#' + mat.lstrip('#')] = 'bioforge:block/' + mat
    obj['elements'].append({
        'from': frm, 'to': to,
        'faces': {face: {'texture': '#' + mat, 'uv': [0, 0, 16, 16]}
                  for face in ('north', 'south', 'east', 'west', 'up', 'down')}
    })
obj['textures'] = {m: 'bioforge:block/' + m for m in sorted(MATS)}
obj['textures']['particle'] = 'bioforge:block/mat_steel'
model_path = os.path.join(ROOT, 'models', 'block', 'gene_editor.json')
os.makedirs(os.path.dirname(model_path), exist_ok=True)
with open(model_path, 'w', encoding='utf-8') as f:
    json.dump(obj, f, ensure_ascii=False, indent=2)

variants = {}
for facing, yaw in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
    variants['facing=' + facing] = {'model': 'bioforge:block/gene_editor', 'y': yaw}
state_path = os.path.join(ROOT, 'blockstates', 'gene_editor.json')
with open(state_path, 'w', encoding='utf-8') as f:
    json.dump({'variants': variants}, f, indent=2)
with open(os.path.join(ROOT, 'models', 'item', 'gene_editor.json'), 'w', encoding='utf-8') as f:
    json.dump({'parent': 'bioforge:block/gene_editor'}, f, indent=2)


# ---------- 离线预览页 ----------
MAT_COLORS = {
    'mat_steel': (185, 190, 195), 'mat_dark': (48, 50, 55),
    'mat_white': (235, 235, 232), 'mat_glass': (185, 210, 225),
    'mat_blue': (55, 125, 200), 'mat_green': (35, 115, 75),
    'mat_red': (180, 60, 70), 'mat_brass': (180, 145, 75),
    'mat_lens': (70, 150, 190), 'mat_frame': (120, 126, 132),
}


def shade(rgb, k):
    return '#%02x%02x%02x' % tuple(min(255, round(v * k)) for v in rgb)


def projection():
    scale, ox, oy = 6.0, 100, 140

    def proj(x, y, z):
        return (ox + (x - z) * scale, oy + (x + z) * 0.5 * scale - y * scale)

    out = []
    for frm, to, mat in sorted(ELEMENTS, key=lambda e: sum(e[0])):
        x0, y0, z0 = frm
        x1, y1, z1 = to
        base = MAT_COLORS[mat]
        quads = [
            ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], 1.0),
            ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], 0.78),
            ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], 0.62),
        ]
        for pts, k in quads:
            p = ' '.join('%.1f,%.1f' % proj(*v) for v in pts)
            out.append(f'<polygon points="{p}" fill="{shade(base, k)}" '
                       f'stroke="#333" stroke-width="0.6"/>')
    return '<svg viewBox="0 0 200 160" width="200" height="160">' + ''.join(out) + '</svg>'


gui_b64 = base64.b64encode(open(gui_png, 'rb').read()).decode()
buffer_b64 = base64.b64encode(open(os.path.join(ROOT, 'textures', 'item', 'buffer_solution.png'), 'rb').read()).decode()

html = [
    '<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">',
    '<title>BioForge 质粒构建仪（单方块）</title>',
    '<style>body{font-family:system-ui,sans-serif;background:#f6f6f4;color:#222;margin:24px}',
    'h1{font-size:22px}h2{font-size:17px;margin-top:30px;border-bottom:1px solid #ddd;padding-bottom:6px}',
    '.row{display:flex;gap:22px;align-items:flex-start;flex-wrap:wrap}',
    '.card{background:#fff;border:1px solid #ddd;border-radius:8px;padding:14px}',
    'img.pixel{image-rendering:pixelated;width:528px;height:498px;border:1px solid #ccc}',
    'img.item{width:128px;height:128px;image-rendering:pixelated;border:1px solid #ccc;background:#eee}',
    'ol{line-height:1.8;max-width:900px}code{background:#eceff1;padding:1px 5px;border-radius:3px}',
    'p{color:#666;font-size:13px;max-width:900px;line-height:1.6}',
    '</style></head><body>',
    '<h1>阶段2 · 单方块质粒构建仪</h1>',
    '<p>旧的环绕冷藏模块与工程师锤激活已废弃。现在直接放置一台 <code>bioforge:gene_editor</code>，',
    '右键打开 GUI，按「质粒 → 基因片段 → 缓冲液 + 限制酶」的顺序操作即可。</p>',
    '<div class="row"><div class="card">', projection(), '<div>方块模型（4 朝向）</div></div>',
    '<div class="card"><img class="item" src="data:image/png;base64,', buffer_b64, '">',
    '<div>缓冲液 buffer_solution</div></div></div>',
    '<h2>操作流程</h2><ol>',
    '<li>主槽放入<strong>空质粒</strong>：右侧基因区解锁 3 个插槽。</li>',
    '<li>向基因槽放入不同<strong>基因片段</strong>；插满第 3 格解锁第 4 格，插满第 4 格解锁第 5 格（最多 5 个）。</li>',
    '<li>底部两格分别放入<strong>缓冲液</strong>与<strong>限制酶</strong>。</li>',
    '<li>等待约 10 秒，右侧产物槽生成<strong>重组质粒</strong>，性状写入 <code>gene_slots</code> 组件。</li>',
    '<li>继续放入重组质粒 + 细胞培养物可转化成工程菌株；放工程菌株可筛选为稳定菌株。</li>',
    '</ol>',
    '<h2>GUI 背景（176×166，放大 3 倍）</h2>',
    '<div class="card"><img class="pixel" src="data:image/png;base64,', gui_b64, '"></div>',
    '<p>背景采用 Minecraft 原版功能方块配色：#c6c6c6 灰底、白色高光／深灰阴影边框、18×18 内凹槽位。',
    '鼠标悬停在物品上会显示名称与性状提示，悬停空槽会显示该槽用途；深灰遮罩为尚未解锁的基因槽。</p>',
    '</body></html>']
with open(PREVIEW, 'w', encoding='utf-8') as f:
    f.write(''.join(html))

print('gene editor assets: buffer texture, 1 block model, 4-state blockstate, GUI 176x166')
print('preview:', PREVIEW)
