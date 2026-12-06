"""玩家生物面板资产：198x232 原版灰阶 GUI 背景、体质进度条轨道、解锁剂贴图与预览页。

坐标必须与 src/main/java/com/bioforge/PlayerBioLayout.java 保持一致。
只使用 Python 标准库；PNG color type 与实际通道数严格一致。
"""
import json
import os
import struct
import zlib

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
PREVIEW = r'E:\工作站\BioForge\docs\player-bio.html'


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


# ---------- GUI 背景 198x232（原版功能方块风格） ----------
# 与 PlayerBioLayout 同步：6 普通基因槽 + 1 隐藏槽 / 4 体质条 / 3+1 背包行
W, H = 198, 232
GENE_X0, GENE_STEP, GENE_Y = 18, 20, 30
BAR_X, BAR_Y0, BAR_W, BAR_H = 62, 68, 96, 9
STAT_COUNT, STAT_STEP = 4, 18
INV_X0, INV_Y0, INV_STEP, HOTBAR_Y = 18, 146, 18, 204
BORDER = (110, 110, 110, 255)
PANEL = (198, 198, 198, 255)
HILITE = (255, 255, 255, 255)
SHADOW = (139, 139, 139, 255)
SLOT_BG = (136, 136, 136, 255)
HIDDEN_SLOT_BG = (150, 138, 170, 255)
SEP = (160, 160, 160, 255)

class Canvas:
    def __init__(self):
        self.px = [[BORDER for _ in range(W)] for _ in range(H)]
    def rect(self, x0, y0, x1, y1, color):
        for y in range(max(0, y0), min(H, y1 + 1)):
            for x in range(max(0, x0), min(W, x1 + 1)):
                self.px[y][x] = color
    def slot(self, x, y):
        self.rect(x - 1, y - 1, x + 17, y + 17, SHADOW)
        self.rect(x, y, x + 16, y + 16, SLOT_BG)
        self.rect(x, y, x + 16, y, (90, 90, 90, 255))
        self.rect(x, y + 16, x + 16, y + 16, HILITE)

gui = Canvas()
gui.rect(0, 0, W - 1, H - 1, PANEL)
gui.rect(0, 0, W - 1, 0, BORDER)
gui.rect(0, H - 1, W - 1, H - 1, BORDER)
gui.rect(0, 0, 0, H - 1, BORDER)
gui.rect(W - 1, 0, W - 1, H - 1, BORDER)
gui.rect(6, 52, W - 7, 52, SEP)
gui.rect(6, 134, W - 7, 134, SEP)

# 6 个普通基因槽（间距 20，槽宽 18，留出 2 像素空隙）
for i in range(6):
    gui.slot(GENE_X0 + i * GENE_STEP, GENE_Y)

# 第 7 槽：隐藏槽，淡紫色底以便与普通槽区分（未解锁时由 Screen 再盖暗板）
hidden_x = GENE_X0 + 6 * GENE_STEP
gui.rect(hidden_x - 1, GENE_Y - 1, hidden_x + 17, GENE_Y + 17, SHADOW)
gui.rect(hidden_x, GENE_Y, hidden_x + 16, GENE_Y + 16, HIDDEN_SLOT_BG)
gui.rect(hidden_x, GENE_Y, hidden_x + 16, GENE_Y, (90, 80, 105, 255))
gui.rect(hidden_x, GENE_Y + 16, hidden_x + 16, GENE_Y + 16, HILITE)

# 四条体质进度条静态轨道：暗色内槽 + 中线刻度，动态填充由 Screen 绘制
for i in range(STAT_COUNT):
    y = BAR_Y0 + i * STAT_STEP
    gui.rect(BAR_X - 1, y - 1, BAR_X + BAR_W, y + BAR_H, SHADOW)
    gui.rect(BAR_X, y, BAR_X + BAR_W - 1, y + BAR_H - 1, (56, 56, 56, 255))
    gui.rect(BAR_X, y, BAR_X + BAR_W - 1, y, (36, 36, 36, 255))
    gui.rect(BAR_X, y + BAR_H - 1, BAR_X + BAR_W - 1, y + BAR_H - 1, HILITE)
    center = BAR_X + BAR_W // 2
    gui.rect(center, y, center, y + BAR_H - 1, (132, 132, 132, 255))

# 玩家背包 27 + 9
for row in range(3):
    for col in range(9):
        gui.slot(INV_X0 + col * INV_STEP, INV_Y0 + row * INV_STEP)
for col in range(9):
    gui.slot(INV_X0 + col * INV_STEP, HOTBAR_Y)

write_png(os.path.join(ROOT, 'textures', 'gui', 'player_bio.png'), gui.px, W, H)


# ---------- 基因槽解锁剂贴图（16x16，透明底） ----------
item = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]
def px(x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        item[y][x] = c
# 试剂瓶：绿色液体 + 银色盖 + 双螺旋标记
for y in range(2, 15):
    for x in range(5, 12):
        px(x, y, (232, 238, 232, 255))
for y in range(6, 14):
    for x in range(5, 12):
        px(x, y, (86, 186, 118, 255))
for x in range(5, 12):
    px(x, 6, (170, 230, 180, 255))
for x in range(6, 11):
    px(x, 1, (110, 116, 122, 255))
    px(x, 2, (160, 166, 170, 255))
for y in range(8, 12):
    px(7, y, (250, 250, 245, 255))
    px(9, y, (250, 250, 245, 255))
px(7, 8, (40, 120, 60, 255)); px(9, 10, (40, 120, 60, 255))
px(7, 11, (40, 120, 60, 255)); px(9, 9, (40, 120, 60, 255))
write_png(os.path.join(ROOT, 'textures', 'item', 'gene_slot_unlocker.png'), item, 16, 16)

# 物品模型
os.makedirs(os.path.join(ROOT, 'models', 'item'), exist_ok=True)
with open(os.path.join(ROOT, 'models', 'item', 'gene_slot_unlocker.json'), 'w', encoding='utf-8') as f:
    json.dump({'parent': 'minecraft:item/generated',
               'textures': {'layer0': 'bioforge:item/gene_slot_unlocker'}}, f, ensure_ascii=False, indent=2)


# ---------- 预览页 ----------
html = """<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">
<title>BioForge 玩家生物面板</title>
<style>
body{background:#1c2024;color:#e8eaed;font-family:system-ui,'Microsoft YaHei',sans-serif;margin:32px;line-height:1.6}
h1{color:#7fd7a3} h2{color:#8fc7ff;font-size:18px;margin-top:28px}
.card{background:#262b31;border:1px solid #3a424b;border-radius:10px;padding:18px 22px;max-width:860px}
code{background:#11151a;padding:2px 7px;border-radius:5px;color:#ffd486}
.stat{display:inline-block;margin:4px 18px 4px 0}
.pos{color:#81c784}.neg{color:#e57373}.zero{color:#9e9e9e}
.mock{background:#c6c6c6;color:#404040;border:3px solid #6e6e6e;padding:12px 16px;max-width:520px;margin-top:14px}
.mock h3{margin:0 0 8px;font-size:15px;color:#404040}
.slots{display:flex;gap:2px;margin-bottom:10px}
.slots i{width:18px;height:18px;background:#888;border:1px solid #8b8b8b;box-shadow:inset 1px 1px #5a5a5a,inset -1px -1px #fff}
.slots i.locked{background:#606060;color:#d0d0d0;text-align:center;line-height:18px;font-style:normal}
.row{display:flex;align-items:center;gap:10px;margin:7px 0;font-size:14px}
.row span{width:44px}
.row em{width:30px;text-align:right;font-style:normal}
.track{position:relative;flex:1;height:9px;background:#383838;border:1px solid #8b8b8b}
.track:after{content:"";position:absolute;left:50%;top:0;bottom:0;width:1px;background:#848484}
.track b{position:absolute;top:0;bottom:0;display:block}
.track b.pos{background:#2e7d32}.track b.neg{background:#c62828;right:50%}
table{border-collapse:collapse;width:100%;margin-top:10px}
th,td{border:1px solid #3a424b;padding:7px 10px;text-align:left}
th{background:#2f363e;color:#b8c4d0}
</style></head><body>
<h1>玩家生物面板 · 体质系统</h1>
<div class=\"card\">
<p>按键 <code>B</code>（默认，可在 选项 → 按键绑定 → BioForge 中修改）打开面板。</p>
<h2>基因片段插槽</h2>
<p>面板顶部有 <b>6 个</b>插槽，初始开放 <b>2 个</b>。使用「基因槽解锁剂」逐次解锁到 3/4/5/6。
插槽只接受带性状标签的基因片段；<b>插入后即永久表达对应技能，不再右键使用</b>。
基因负荷以槽数计，Boss 基因占 2 槽；负荷超过 4 时触发排异反应，受到伤害翻倍。</p>
<h2>四维体质（相对值，初始 0，可正可负）</h2>
<table><tr><th>体质</th><th>正值效果</th><th>负值效果</th><th>实现</th></tr>
<tr><td>力量</td><td>近战伤害提升</td><td>近战伤害降低</td><td>每点 ±10%，伤害倍率下限 0.1</td></tr>
<tr><td>幸运</td><td>好物概率提升</td><td>好物概率降低</td><td>映射原版 LUCK 属性</td></tr>
<tr><td>专注度</td><td>生物工程成功率提升</td><td>成功率降低</td><td>每点 ±5 个百分点，[5,100]</td></tr>
<tr><td>免疫力</td><td>感染概率降低</td><td>感染概率升高</td><td>每点 ∓10%，预留感染系统接口</td></tr>
</table>
<h2>基因性状 → 体质加成</h2>
<table><tr><th>性状</th><th>力量</th><th>幸运</th><th>专注</th><th>免疫</th></tr>
<tr><td>跳跃提升 jump_boost</td><td>+2</td><td></td><td></td><td></td></tr>
<tr><td>速度 speed</td><td>+1</td><td></td><td>+1</td><td></td></tr>
<tr><td>夜视 night_vision</td><td></td><td></td><td>+1</td><td></td></tr>
<tr><td>水下呼吸 water_breathing</td><td></td><td></td><td></td><td>+1</td></tr>
<tr><td>生命恢复 regeneration</td><td></td><td></td><td></td><td>+2</td></tr>
<tr><td>幸运 luck</td><td></td><td>+2</td><td></td><td></td></tr>
</table>
<h2>面板布局预览（198×232）</h2>
<div class=\"mock\">
<h3>玩家生物档案</h3>
<div class=\"slots\"><i></i><i></i><i class=\"locked\">×</i><i class=\"locked\">×</i><i class=\"locked\">×</i><i class=\"locked\">×</i></div>
<div class=\"row\"><span>力量</span><div class=\"track\"><b class=\"pos\" style=\"left:50%;width:16%\"></b></div><em class=\"pos\">+4</em></div>
<div class=\"row\"><span>幸运</span><div class=\"track\"><b class=\"neg\" style=\"width:10%\"></b></div><em class=\"neg\">-2</em></div>
<div class=\"row\"><span>专注度</span><div class=\"track\"><b class=\"pos\" style=\"left:50%;width:6%\"></b></div><em class=\"pos\">+1</em></div>
<div class=\"row\"><span>免疫力</span><div class=\"track\"><b class=\"pos\" style=\"left:50%;width:20%\"></b></div><em class=\"pos\">+5</em></div>
</div>
<p>进度条以 <b>0 为中心</b>：正值向右填充绿色，负值向左填充红色；每点体质占 2 像素，满值 ±20 对应半条。</p>
<p style=\"color:#9aa4b0;margin-top:22px\">GUI 背景：198×232 原版灰阶内凹风格，与机器面板一致；体质行距由 11 像素增大到 18 像素。</p>
</div></body></html>
"""
with open(PREVIEW, 'w', encoding='utf-8') as f:
    f.write(html)

print('player bio assets: GUI 198x232, 4 constitution bars, unlocker 16x16, preview page')
