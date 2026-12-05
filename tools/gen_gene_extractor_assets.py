"""基因提取器资产：单方块模型、4 朝向 blockstate 与物品模型。"""
import json
import os

ROOT = r'E:\工作站\BioForge\src\main\resources\assets\bioforge'
MATS = ('mat_dark', 'mat_white', 'mat_steel', 'mat_glass', 'mat_blue',
        'mat_green', 'mat_red', 'mat_brass', 'mat_lens', 'mat_frame')

ELEMENTS = [
    ([0, 0, 0], [16, 1.5, 16], 'mat_dark'),
    ([1, 1.5, 1], [15, 12, 15], 'mat_white'),
    ([1, 1.5, 1], [2, 12, 15], 'mat_steel'),
    ([14, 1.5, 1], [15, 12, 15], 'mat_steel'),
    ([1, 12, 1], [15, 14.5, 15], 'mat_white'),
    ([2, 3, 0], [14, 11, 0.8], 'mat_dark'),
    ([3, 8, 0], [13, 10.5, 0.85], 'mat_green'),
    ([3, 9, 0.86], [8, 10, 0.95], 'mat_blue'),
    ([4, 4, 0], [8, 7, 0.85], 'mat_glass'),
    ([9, 4, 0], [12, 7, 0.85], 'mat_lens'),
    ([4, 2, 0], [12, 2.8, 0.8], 'mat_frame'),
    ([5, 14.5, 5], [11, 15.2, 11], 'mat_blue'),
    ([6, 15.2, 6], [10, 15.6, 10], 'mat_lens'),
]

obj = {'parent': 'minecraft:block/block', 'textures': {}, 'elements': []}
for i, (frm, to, mat) in enumerate(ELEMENTS):
    d = round(i * 0.013, 3)
    f = [round(v + d, 3) for v in frm]
    t = [round(v + d, 3) for v in to]
    obj['elements'].append({
        'from': f, 'to': t,
        'faces': {face: {'texture': '#' + mat, 'uv': [0, 0, 16, 16]}
                  for face in ('north', 'south', 'east', 'west', 'up', 'down')}
    })
obj['textures'] = {m: 'bioforge:block/' + m for m in MATS}
obj['textures']['particle'] = 'bioforge:block/mat_steel'


def write(path, data):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=2)


write('models/block/gene_extractor.json', obj)
variants = {}
for facing, yaw in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
    variants['facing=' + facing] = {'model': 'bioforge:block/gene_extractor', 'y': yaw}
write('blockstates/gene_extractor.json', {'variants': variants})
write('models/item/gene_extractor.json', {'parent': 'bioforge:block/gene_extractor'})

# 离线预览：提取器 GUI、基因片段贴图与性状表
import base64

def b64(path):
    return base64.b64encode(open(os.path.join(ROOT, path), 'rb').read()).decode()

gui = b64('textures/gui/gene_extractor.png')
fragment = b64('textures/item/gene_fragment.png')
tissue = b64('textures/item/tissue_sample.png')
rows = ''.join(
    '<tr><td>%s</td><td>%s</td></tr>' % (mob.replace('minecraft:', ''), ', '.join(traits))
    for mob, traits in (
        ('minecraft:frog', ('跳跃提升', '水下呼吸')),
        ('minecraft:rabbit', ('跳跃提升', '速度')),
        ('minecraft:spider', ('速度', '夜视')),
        ('minecraft:enderman', ('夜视', '速度')),
        ('minecraft:cow', ('抗性提升', '生命恢复')),
        ('未知生物', ('生命恢复', '幸运')),
    ))
html = ('<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">'
        '<title>BioForge 基因提取器</title><style>'
        'body{font-family:system-ui,sans-serif;background:#f6f6f4;color:#222;margin:24px}'
        'h1{font-size:22px}h2{font-size:17px;margin-top:28px}'
        '.row{display:flex;gap:18px;flex-wrap:wrap}.card{background:#fff;border:1px solid #ddd;'
        'border-radius:8px;padding:14px}img.pixel{image-rendering:pixelated;width:528px;height:498px}'
        'img.item{width:128px;height:128px;image-rendering:pixelated;'
        'background:repeating-conic-gradient(#ddd 0% 25%,#fff 0% 50%) 50%/16px 16px}'
        'table{border-collapse:collapse}td,th{border:1px solid #ccc;padding:5px 12px}'
        'p{color:#666;max-width:900px;line-height:1.6}</style></head><body>'
        '<h1>阶段2 · 基因提取器与标签化基因片段</h1>'
        '<p>击杀任意生物都会掉落带来源标签的组织样本；投入提取器后按生物特征选择基因片段。'
        '基因片段共用同一张贴图，性状由数据组件标记，tooltip 采用附魔书式标签。</p>'
        '<div class="row"><div class="card"><img class="pixel" src="data:image/png;base64,' + gui + '">'
        '<div>GUI 背景（176×166，原版灰阶风格）</div></div>'
        '<div class="card"><img class="item" src="data:image/png;base64,' + tissue + '"><div>组织样本</div></div>'
        '<div class="card"><img class="item" src="data:image/png;base64,' + fragment + '"><div>基因片段（共用）</div></div>'
        '</div><h2>生物 → 可提取性状</h2><table><tr><th>来源</th><th>性状</th></tr>' + rows + '</table>'
        '</body></html>')
with open(r'E:\工作站\BioForge\docs\gene-extractor.html', 'w', encoding='utf-8') as f:
    f.write(html)
print('gene extractor assets:', len(ELEMENTS), 'elements, 4 facing variants')
print('preview: E:/工作站/BioForge/docs/gene-extractor.html')
