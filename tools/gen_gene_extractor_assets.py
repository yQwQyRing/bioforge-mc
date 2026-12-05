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
print('gene extractor assets:', len(ELEMENTS), 'elements, 4 facing variants')
