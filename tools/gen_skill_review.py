# -*- coding: utf-8 -*-
"""技能命名审核表生成器：把文档技能整理成建议命名 + 效果 + 类型 + 实现缺口的审核页。
命名确认前不改任何游戏代码；确认后本文件的数据表可直接转录为 GeneEffectRules 规则表。
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "docs", "skill-review.html")

# no, trait_id, 生物, 文档原名, 建议技能名, 技能效果(文档), 类型, 当前实现状态, 缺口说明
SKILLS = [
    # 被动生物系 · 农场四件套
    (1, "cow_rumination", "牛", "反刍代谢", "反刍代谢", "饥饿值消耗降低 30%", "被动", "真实", "已按文档实现（HUNGER_SLOW）。"),
    (2, "sheep_wool_regrowth", "羊", "体表再生", "草饲再生", "站在草方块上不动 5 秒后，生命值快速恢复", "被动", "真实", "已实现，但需补「静止 5 秒」判定而非站草即回。"),
    (3, "pig_thick_hide", "猪", "厚皮", "角质厚皮", "给予 4 颗金心伤害吸收；脱战 10 秒后消耗饱食度自动恢复", "被动", "近似", "当前仅 absorption 3，缺「消耗后自动恢复」与 4 金心数值。"),
    (4, "chicken_slow_fall", "鸡", "缓降", "羽翼缓降", "给予缓降效果（空中按空格触发）", "主动(按键)", "近似", "当前是永久缓降药水，且被硬塞了 speed；需改为按键触发并删掉 speed。"),

    # 特殊农场生物
    (5, "goat_charge", "山羊", "冲撞", "羊角冲撞", "向前猛冲造成 6 点范围伤害并击退，冷却 8 秒", "主动(按键)", "近似", "当前只加攻击力，需做冲刺+范围伤害+击退+冷却。"),
    (6, "rabbit_lethal", "兔子", "兔化弱毒", "兔遁保命", "受到致命伤害时以 3 点血量存活一次（每 10 分钟一次）", "触发式", "真实", "已实现（LETHAL_SURVIVAL）。"),
    (7, "cat_repellent", "猫/豹猫", "驱避信息素", "驱避信息素", "苦力怕、幻翼、蠹虫在 8 格内不会主动靠近你", "被动", "近似", "当前给的是击退抗性，需改为对特定生物的距离驱避。"),
    (8, "fox_night", "狐狸", "夜行", "夜行本能", "夜间移动速度 +20%", "被动", "真实", "已实现（NIGHT_SPEED）。"),
    (9, "panda_knockback", "熊猫", "霸体", "霸体", "给予击退抗性（彩蛋）", "被动", "真实", "已实现。"),
    (10, "parrot_mimicry", "鹦鹉", "声学拟态", "声学拟态", "随机播放附近生物叫声，无实际用途", "主动(按键)", "近似", "当前用发光近似，需做按键播放音效。"),
    (11, "turtle_shell", "海龟", "龟壳", "甲壳防御", "给予抗性 IV 与缓慢 V", "主动(按键)", "近似", "当前只有 resistance 3，缺缓慢 V 与按键触发。"),
    (12, "sniffer_ancient", "嗅探兽", "古源嗅探", "古源嗅探", "探查地下 20 格内古代结构 / 古代病原体样本位置", "被动", "近似", "当前用夜视近似，精确实现需接入感染系统。"),
    (13, "allay_pickup", "悦灵", "自动拾取", "灵巧拾取", "半径 6 格内掉落物自动吸附", "被动", "真实", "已实现（AUTO_PICKUP）。"),

    # 水生生物
    (14, "axolotl_play_dead", "美西螈", "假死免疫", "假死免疫", "血量低于 30% 时假死 3 秒，敌对生物失去锁定且免疫伤害", "触发式", "近似", "当前沿用致命保命，阈值/时长/失去锁定需按文档细化。"),
    (15, "dolphin_streamline", "海豚", "流线体表", "流线适应", "水中移动速度 +60%", "被动", "真实", "已实现（WATER_SPEED）。"),
    (16, "pufferfish_spines", "河豚", "棘刺防御", "棘刺反噬", "被近战攻击时反弹 80% 伤害", "被动", "真实", "已实现（THORNS 0.8）。"),
    (17, "frog_jump", "青蛙", "跳跃", "蛙跳强化", "给予跳跃提升", "被动", "真实", "已实现。"),
    (18, "glow_squid_bio", "发光鱿鱼", "生物荧光", "生物荧光", "永久发光效果", "被动", "真实", "已实现。"),

    # 村民系
    (19, "villager_herd", "村民", "群体免疫", "群体免疫", "附近每有 1 个未感染村民，感染进度减速 5%", "被动", "近似", "当前给抗性，需接入感染系统（后续阶段）。"),

    # 中立生物系
    (20, "enderman_endermorph", "末影人", "末影移植", "末影瞬移", "①被动：被投掷物攻击 15% 概率瞬移躲避；②主动：短距瞬移 16 格，冷却 20 秒", "被动+主动(按键)", "近似", "当前仅给速度，两段能力都未做。"),
    (21, "spider_wall", "蜘蛛", "壁虎足", "攀壁足", "可攀爬任意垂直墙面（速度较慢）", "被动", "近似", "当前用跳跃提升近似，攀墙需专门移动逻辑。"),
    (22, "cave_spider_venom", "洞穴蜘蛛", "毒腺", "毒腺注射", "近战攻击附加 3 秒中毒效果", "被动", "近似", "当前给力量，需改为攻击附毒事件。"),
    (23, "wolf_pack", "狼", "群体指令", "狼群号令", "召唤 3 只狼作战 60 秒，冷却 3 分钟", "主动(按键)", "近似", "当前给力量，需做召唤实体+冷却。"),
    (24, "bee_resonance", "蜜蜂", "蜂群共鸣", "蜂群共鸣", "①被动：附近蜜蜂不攻击你、采蜜 +100%；②主动：召唤蜂群攻击目标 5 秒", "被动+主动(按键)", "近似", "当前给生命恢复，两段都未做。"),
    (25, "llama_spit", "羊驼", "唾沫反击", "唾沫反击", "被近战攻击时 30% 概率吐唾沫造成范围伤害", "触发式", "近似", "当前只有 THORNS 直反，缺 30% 概率与范围伤害。"),
    (26, "piglin_gold", "猪灵", "寻金者", "寻金者", "挖掘金矿时掉落更多粗金", "被动", "近似", "当前给幸运，需改为挖金矿额外掉落事件。"),

    # 敌对生物系
    (27, "zombie_photophobia", "僵尸", "畏光", "日光灼伤", "在阳光下持续受到 1 点/秒伤害（可被头盔抵消）", "被动", "真实", "已实现 SUNBURN，需补「头盔抵消」判定。"),
    (28, "skeleton_bone", "骷髅", "浑身都是骨粉", "骨粉催化", "空手 Shift 右键作物催熟；副作用：日光灼烧", "被动", "近似", "当前给幸运，需做右键催熟+副作用。"),
    (29, "creeper_explosion", "苦力怕", "自爆", "孢子自爆", "在自己周围触发爆炸（不破坏方块）", "主动(按键)", "近似", "当前给攻击力，需做按键爆炸（无方块破坏）。"),

    # 变种体系
    (30, "husk_sand", "尸壳", "沙行", "沙行适应", "在沙子上增加 20% 速度", "被动", "近似", "当前给全局速度，需限定站在沙子上。"),
    (31, "drowned_aquatic", "溺尸", "水生", "深水适应", "水下自由呼吸，水中攻击 +3", "被动", "近似", "当前仅水下呼吸，缺水中攻击加成。"),
    (32, "stray_slow", "流浪者", "迟缓之箭", "迟缓箭矢", "箭矢附加迟缓效果", "被动", "近似", "当前给全局迟缓，需改为箭矢命中事件。"),
    (33, "wither_skeleton_lethal", "凋灵骷髅", "高致死株", "凋零侵染", "攻击附加凋零，但最大生命上限 -4", "被动", "近似", "当前给自身凋零，需改为攻击附凋零+生命上限惩罚。"),
    (34, "charged_creeper_hyper", "闪电苦力怕", "超变异株", "过载自爆", "苦力怕自爆的增强版（更大范围）", "主动(按键)", "近似", "当前给力量 2，需做强化爆炸。"),

    # 特殊机制敌对生物
    (35, "witch_resistance", "女巫", "耐药性", "耐药体质", "负面药水效果持续时间 -50%", "被动", "近似", "当前给抗性，需做负面效果时长削减事件。"),
    (36, "magma_heat", "岩浆怪", "耐热", "熔岩耐受", "免疫火焰和岩浆伤害", "被动", "真实", "已实现（fire_resistance）。"),
    (37, "phantom_insomnia", "幻翼", "失眠强化", "失眠亢奋", "每连续 1 游戏日不睡觉，攻击 +1、速度 +5%（最多 5 层），睡眠后清空", "被动", "近似", "当前给固定力量 2，需按不睡觉天数动态计算。"),
    (38, "silverfish_lurk", "蠹虫", "潜伏召唤", "潜伏隐身", "静止不动 3 秒后获得隐身（持续 10 秒）", "触发式", "真实", "已实现 LURK_INVISIBLE，持续时长需核对。"),
    (39, "elder_guardian_cripple", "远古守卫者", "致残打击", "致残打击", "攻击使目标获得挖掘疲劳 III（5 秒）", "被动", "近似", "当前给力量，需改为攻击施加挖掘疲劳。"),
    (40, "guardian_laser", "守卫者", "聚焦激光", "聚焦激光", "蓄力 2 秒后发射激光，持续伤害并穿透护甲", "主动(按键)", "近似", "当前给力量 2，需做蓄力+穿透激光。"),

    # 袭击者
    (41, "evoker_vex", "唤魔者", "次级感染体", "恼鬼召唤", "召唤 2 只恼鬼作战 30 秒，冷却 5 分钟", "主动(按键)", "近似", "当前给力量，需做召唤恼鬼+冷却。"),
    (42, "ravager_charge", "劫掠兽", "物理破坏", "冲锋破坏", "冲锋可击飞目标", "主动(按键)", "近似", "当前给击退抗性，需做冲锋击飞。"),

    # 下界 / 末地
    (43, "ghast_fireball", "恶魂", "火球", "恶魂火球", "发射一枚缓慢飞行的火球", "主动(按键)", "近似", "当前给防火，需做发射火球实体。"),
    (44, "blaze_heat", "烈焰人", "高温适应株", "高温适应", "免疫火焰，攻击附加燃烧", "被动", "近似", "当前仅防火，缺攻击附燃烧。"),
    (45, "shulker_cold", "潜影贝", "冷链封存", "悬浮封存", "主动：发射悬浮导弹使目标漂浮 5 秒", "主动(按键)", "近似", "当前给缓降，需做发射导弹+漂浮。"),

    # Boss（占 2 槽）
    (46, "ender_dragon_breath", "末影龙", "龙息领域", "龙息领域", "脚下释放持续 15 秒龙息云；末影水晶持续回血", "主动(按键)·Boss", "近似", "当前给防火，需做龙息云+回血（占 2 槽）。"),
    (47, "wither_touch", "凋灵", "凋零之触", "凋零之触", "攻击附加凋零、可发射凋零头；半血进入突变态（飞行+免疫远程）", "被动/主动·Boss", "近似", "当前给凋零药水，三段能力都未做（占 2 槽）。"),
    (48, "warden_sonic", "监守者", "音波攻击", "音波震荡", "发射无视护甲音波（22.5-30 点）、失明、周围生物发光", "主动(按键)·Boss", "近似", "当前给力量 3，需做无视护甲音波（占 2 槽）。"),
]

# 当前代码里硬塞的、不属于文档的非特性性状（示例 + 通用规律）
NON_TRAIT = [
    ("鸡", "speed（速度）", "文档只给「缓降」，速度非鸡特性 → 删除"),
    ("狼 / 蜜蜂 / 兔子", "speed（速度）", "文档无速度技能 → 删除"),
    ("羊 / 山羊 / 羊驼 / 潜影贝 等", "resistance（抗性）", "作为「第二个通用性状」硬塞 → 删除"),
    ("猪 / 嗅探兽 / 骷髅 等", "luck（幸运）", "作为「第二个通用性状」硬塞 → 删除"),
    ("僵尸 / 猪灵 / 烈焰人 等", "strength（力量）", "作为「第二个通用性状」硬塞 → 删除"),
    ("猫 / 狐狸 / 蜘蛛 / 末影人 等", "night_vision（夜视）", "作为「第二个通用性状」硬塞 → 删除"),
    ("海豚 / 河豚 / 青蛙 / 鱿鱼 等", "water_breathing（水下呼吸）", "作为「第二个通用性状」硬塞 → 删除"),
    ("马 / 蝙蝠 / 鱿鱼", "整套通用性状", "文档中不存在这些生物 → 整条删除"),
]

STATUS_STYLE = {
    "真实": ("#2e7d32", "#e8f5e9"),
    "近似": ("#b26a00", "#fff3e0"),
    "未做": ("#c62828", "#ffebee"),
}

def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

rows = []
for no, trait, mob, doc_name, suggest, effect, kind, status, note in SKILLS:
    fg, bg = STATUS_STYLE.get(status, ("#555", "#eee"))
    renamed = "沿用" if doc_name == suggest else "<b>改名</b>"
    rows.append(f"""      <tr>
        <td class="num">{no}</td>
        <td>{esc(mob)}</td>
        <td class="doc">{esc(doc_name)}</td>
        <td class="suggest">{esc(suggest)}<div class="flag">{renamed}</div></td>
        <td>{esc(effect)}</td>
        <td class="kind">{esc(kind)}</td>
        <td><span class="badge" style="color:{fg};background:{bg}">{status}</span></td>
        <td class="note">{esc(note)}</td>
      </tr>""")

non_rows = "\n".join(
    f"      <tr><td>{esc(a)}</td><td class='doc'>{esc(b)}</td><td>{esc(c)}</td></tr>"
    for a, b, c in NON_TRAIT
)

html = f"""<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="utf-8">
<title>BioForge 技能命名审核表</title>
<style>
  :root {{ --bg:#0f1420; --card:#182031; --line:#2b3850; --txt:#e6edf7; --sub:#9fb0c8; --acc:#5ec8a0; }}
  * {{ box-sizing:border-box; }}
  body {{ margin:0; background:var(--bg); color:var(--txt);
    font:14px/1.7 -apple-system,"Segoe UI","Microsoft YaHei",sans-serif; }}
  .wrap {{ max-width:1500px; margin:0 auto; padding:32px 24px 80px; }}
  h1 {{ font-size:26px; margin:0 0 6px; }}
  h2 {{ font-size:19px; margin:40px 0 14px; padding-left:10px; border-left:4px solid var(--acc); }}
  .lead {{ color:var(--sub); margin:0 0 24px; }}
  .card {{ background:var(--card); border:1px solid var(--line); border-radius:12px;
    padding:18px 20px; margin:14px 0; }}
  .warn {{ border-left:4px solid #e57373; }}
  .ok {{ border-left:4px solid #81c784; }}
  .info {{ border-left:4px solid #64b5f6; }}
  table {{ width:100%; border-collapse:collapse; font-size:13px; }}
  th,td {{ border:1px solid var(--line); padding:8px 10px; vertical-align:top; text-align:left; }}
  th {{ background:#202b40; color:var(--sub); position:sticky; top:0; white-space:nowrap; }}
  tr:nth-child(even) td {{ background:#1b2436; }}
  .num {{ width:34px; text-align:center; color:var(--sub); }}
  .doc {{ color:var(--sub); }}
  .suggest {{ min-width:96px; }}
  .flag {{ font-size:11px; color:var(--acc); }}
  .kind {{ white-space:nowrap; color:#cbb6ff; }}
  .note {{ color:var(--sub); min-width:230px; }}
  .badge {{ padding:2px 8px; border-radius:10px; font-size:12px; white-space:nowrap; }}
  .pill {{ display:inline-block; padding:3px 10px; border-radius:12px; margin:0 6px 6px 0;
    background:#26324a; color:var(--sub); font-size:12px; }}
  .legend span {{ margin-right:18px; }}
  code {{ background:#0c111c; padding:2px 6px; border-radius:5px; color:#8fd6ff; }}
</style></head><body><div class="wrap">

<h1>BioForge · 技能命名审核表</h1>
<p class="lead">依据《基因移植三层结构》文档整理，共 <b>{len(SKILLS)}</b> 项技能。命名与效果均为<b>建议稿</b>，请逐条审核；确认前不改游戏代码。</p>

<div class="card info">
  <b>命名原则</b>：① 2–4 字、贴合生物特性；② 文档原名准确者沿用并标注「沿用」；③ 口语化或不准确的原名（浑身都是骨粉 / 高致死株 / 超变异株 / 次级感染体 / 兔化弱毒 / 冷链封存）给出规范替代并标注「改名」。可直接在「建议技能名」列批改。
</div>

<div class="card warn">
  <b>问题 1 · 效果没做出来</b>：状态列中「近似」= 当前用不相干的原版药水代替（如自爆→攻击力、聚焦激光→力量、火球→防火），并非文档效果；「真实」= 已按文档逻辑实现。本轮将把「近似」逐条补成文档效果。
</div>
<div class="card warn">
  <b>问题 2 · 没有按键绑定</b>：类型列标注「主动(按键)」的技能共需一组主动技能键（建议 <code>G</code> 触发当前选中主动基因，可在 选项→按键绑定 修改）。当前游戏只有面板 B 键，没有任何主动技能键。
</div>
<div class="card warn">
  <b>问题 3 · 非生物特性技能</b>：详见下方「需删除的硬塞性状」。文档里大多数生物只有 1 个技能，当前代码却给每个生物塞了第 2 个通用增益，鸡→速度只是其中最明显的一例。
</div>

<h2>一、技能命名审核（{len(SKILLS)} 项）</h2>
<div class="card" style="padding:10px">
<table>
  <thead><tr><th>#</th><th>基因源</th><th>文档原名</th><th>建议技能名</th><th>技能效果（按文档）</th><th>类型</th><th>当前实现</th><th>缺口 / 说明</th></tr></thead>
  <tbody>
{chr(10).join(rows)}
  </tbody>
</table>
</div>

<h2>二、需删除的硬塞性状（问题 3）</h2>
<div class="card" style="padding:10px">
<table>
  <thead><tr><th>生物</th><th>被硬塞的性状</th><th>处理建议</th></tr></thead>
  <tbody>
{non_rows}
  </tbody>
</table>
</div>

<h2>三、本轮一并新增 / 改造</h2>
<div class="card ok">
  <b>① 潜力开放药</b> — 将现有「基因槽解锁剂」重命名为 <b>潜力开放药</b>（物品名、贴图、语言键、配方名同步）；效果不变：右键逐次解锁 2→6 槽，满槽不消耗。
</div>
<div class="card ok">
  <b>② 基因片段信息</b> — tooltip 改为显示：<b>技能名称</b>（建议名）+ <b>技能效果</b>（文档描述）+ 来源生物 + 类型（被动/主动/触发式）+ 槽位占用；主动技能额外标注「按 G 释放」。
</div>
<div class="card info">
  <b>审核方式</b>：可直接回复「全部通过」，或按编号批注，例如「第 28 条改叫『骨粉催化』、第 6 条保留原名『兔化弱毒』」。确认后进入实现阶段。
</div>

</div></body></html>
"""

with open(OUT, "w", encoding="utf-8") as f:
    f.write(html)

print("skill review written:", OUT, "skills:", len(SKILLS))
