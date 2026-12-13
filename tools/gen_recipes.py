#!/usr/bin/env python3
"""生成 BioForge 的全部有序合成配方与配方书解锁文件。

材料选择原则：按设备语义取用原版材料，不使用与设备无关的材料
（例如显微镜用玻璃镜片而非玻璃瓶、离心机不用末地石）。
所有配方均为 crafting_shaped，避免无序配方材料含义模糊。
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RECIPE_DIR = ROOT / "src/main/resources/data/bioforge/recipe"
ADV_DIR = ROOT / "src/main/resources/data/bioforge/advancement/recipes"

# (文件名, pattern, key, 结果物品, 数量)
RECIPES = [
    # ---- 原有 5 个原料/解锁剂配方：全部改为有序 ----
    ("culture_medium", [" B ", "SGS"],
     {"B": "minecraft:bone_meal", "S": "minecraft:sugar", "G": "minecraft:glass_bottle"},
     "bioforge:culture_medium", 1),
    ("buffer_solution", [" C ", " S "],
     {"C": "bioforge:culture_medium", "S": "minecraft:sugar"},
     "bioforge:buffer_solution", 2),
    ("restriction_enzyme", [" P ", " G "],
     {"P": "bioforge:crude_product", "G": "minecraft:glass_bottle"},
     "bioforge:restriction_enzyme", 1),
    ("ferment_mix", [" Y ", " S "],
     {"Y": "bioforge:wild_yeast", "S": "minecraft:sugar"},
     "bioforge:ferment_mix", 1),
    ("gene_slot_unlocker", [" G ", "PBP"],
     {"G": "minecraft:gold_ingot", "P": "bioforge:recombinant_plasmid",
      "B": "bioforge:buffer_solution"},
     "bioforge:gene_slot_unlocker", 1),

    # ---- 流程必需的 9 个物品/方块 ----
    ("sampler", [" W ", " S "],
     {"W": "minecraft:white_wool", "S": "minecraft:stick"},
     "bioforge:sampler", 1),
    ("fermentation_barrel", ["ITI", "ISI", "III"],
     {"I": "minecraft:iron_ingot", "T": "minecraft:iron_trapdoor",
      "S": "minecraft:sugar"},
     "bioforge:fermentation_barrel", 1),
    ("microscope_workbench", [" G ", "III", " P "],
     {"G": "minecraft:glass", "I": "minecraft:iron_ingot", "P": "minecraft:oak_planks"},
     "bioforge:microscope_workbench", 1),
    ("autoclave", ["III", "IFI", "III"],
     {"I": "minecraft:iron_ingot", "F": "minecraft:furnace"},
     "bioforge:autoclave", 1),
    ("shaker_incubator", ["RIR", "IPI", "III"],
     {"R": "minecraft:redstone", "I": "minecraft:iron_ingot", "P": "minecraft:piston"},
     "bioforge:shaker_incubator", 1),
    ("centrifuge", ["ICI", " R ", "IPI"],
     {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot",
      "R": "minecraft:redstone", "P": "minecraft:piston"},
     "bioforge:centrifuge", 1),
    ("pcr_thermal_cycler", ["GIG", "IRI", "III"],
     {"G": "minecraft:glowstone_dust", "I": "minecraft:iron_ingot", "R": "minecraft:redstone"},
     "bioforge:pcr_thermal_cycler", 1),
    ("gene_editor", ["G G", "IAI", "IRI"],
     {"G": "minecraft:glass", "A": "minecraft:gold_ingot",
      "I": "minecraft:iron_ingot", "R": "minecraft:redstone"},
     "bioforge:gene_editor", 1),
    ("gene_extractor", [" G ", "ISI", " I "],
     {"G": "minecraft:glass", "I": "minecraft:iron_ingot", "S": "minecraft:shears"},
     "bioforge:gene_extractor", 1),

    # ---- 阶段 3 预留物品/方块：给出可用的过渡配方 ----
    ("nutrient", [" W ", "SGS"],
     {"W": "minecraft:wheat", "S": "minecraft:sugar", "G": "minecraft:glass_bottle"},
     "bioforge:nutrient", 1),
    ("machine_frame", ["III", "I I", "III"],
     {"I": "minecraft:iron_ingot"},
     "bioforge:machine_frame", 1),
    ("machine_glass", ["III", "IGI", "III"],
     {"I": "minecraft:iron_ingot", "G": "minecraft:glass"},
     "bioforge:machine_glass", 1),
    ("machine_pipe", ["C C", "C C"],
     {"C": "minecraft:copper_ingot"},
     "bioforge:machine_pipe", 1),
    ("bioreactor", ["G G", "III", "III"],
     {"G": "minecraft:glass", "I": "minecraft:iron_ingot"},
     "bioforge:bioreactor", 1),

    # ---- 阶段3 生物发酵工程：发酵罐 / 控制器 / 搅拌片 ----
    ("fermentation_tank", ["IGI", "IFI", "III"],
     {"I": "minecraft:iron_ingot", "G": "minecraft:glass",
      "F": "bioforge:machine_frame"},
     "bioforge:fermentation_tank", 2),
    ("bioreactor_controller", ["IRI", "IAI", "III"],
     {"I": "minecraft:iron_ingot", "R": "minecraft:redstone",
      "A": "minecraft:gold_ingot"},
     "bioforge:bioreactor_controller", 1),
    ("agitator_blade", [" I ", "I I", " I "],
     {"I": "minecraft:iron_ingot"},
     "bioforge:agitator_blade", 2),
]


def write_json(path: Path, data: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main() -> None:
    for name, pattern, key, result, count in RECIPES:
        # 结构性自检：行宽一致、key 全覆盖且无冗余，避免生成无效配方。
        widths = {len(row) for row in pattern}
        assert len(widths) == 1, f"{name}: pattern 行宽不一致 {widths}"
        used = {c for row in pattern for c in row if c != " "}
        assert used == set(key), f"{name}: key 与 pattern 不一致: {used ^ set(key)}"

        write_json(RECIPE_DIR / f"{name}.json", {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": pattern,
            "key": {k: {"item": v} for k, v in sorted(key.items())},
            "result": {"id": result, "count": count},
        })
        write_json(ADV_DIR / f"{name}.json", {
            "parent": "minecraft:recipes/root",
            "criteria": {"unlocked": {"trigger": "minecraft:tick"}},
            "rewards": {"recipes": [result]},
        })
    print(f"generated {len(RECIPES)} shaped recipes + advancements")


if __name__ == "__main__":
    main()
