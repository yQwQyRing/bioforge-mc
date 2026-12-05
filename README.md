# BioForge

[![Build BioForge](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml/badge.svg)](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml)

以现实生物工程为灵感的 Minecraft Mod，当前完成**灰模验证 + 设计提纲阶段0/1 + 阶段2 单方块基因工程**。

GitHub 仓库：https://github.com/yQwQyRing/bioforge-mc
CI 历史验证：阶段0/1 run `47319070286`，v2 资产 run `47342268104`，GUI 接入 run `47349984914`，贴图修复 run `47357135420`，模型与 UI 修复 run `47361729833`，多方块整体机柜 run `47468965264`，单方块 GUI 原版风格 run `47473986788`。标签化基因片段、组织样本掉落与基因提取器 run `47482637740` 编译通过（BUILD SUCCESSFUL in 27s，commit `841dc39`）。构建产物由 CI 推送到 `artifacts/bioforge-0.1.0.jar`（124,739 字节、38 class、44 PNG、76 JSON）并同步到 `build/artifact/bioforge-0.1.0.jar`。

- Minecraft 1.21.1 / NeoForge 21.1.x / Java 21
- 单人向，轻度科学抽象（基因 = 性状词条，不做真实序列计算）
- 阶段0/1 自制 v2 贴图与部件化模型；阶段2 单方块仪器全部使用自制贴图与模型
- 所有加工机器 GUI 统一为原版功能方块风格（灰阶内凹槽位 + 悬停提示）
- 物品贴图全部为 RGBA 透明底，物品栏不再出现黑色方块

设计文档：[docs/GDD.md](docs/GDD.md)（含阶段2实现方案）、[docs/设计重点大纲.md](docs/设计重点大纲.md)（后续开发权威提纲）

## 目录结构

- `src/main/java/com/bioforge/`：注册、数据组件、tooltip 与机器逻辑
- `src/main/resources/data/bioforge/recipe/`：仅保留原料准备配方；灰模替代配方已删除
- `src/main/resources/data/bioforge/advancement/recipes/`：仅解锁上述原料配方
- `src/main/resources/assets/bioforge/`：语言文件、模型与贴图

## 构建与运行

```bash
./gradlew build          # 构建 jar
./gradlew runClient      # 启动客户端
./gradlew runServer      # 启动服务端
```

本机无法访问 `maven.neoforged.net`，依赖解析可能失败；CI 在境外 runner 完成编译并回传 jar。Gradle 发行版已切换为腾讯云镜像。

## 当前配方闭环

灰模时期的“工作台/熔炉替代配方”已全部删除，产物只能由对应仪器产出：

1. 采样管右键泥土 → 微生物样本；右键作物 → 作物样本；击杀生物 → 带来源标签的组织样本。
2. 显微镜：微生物样本 → 已鉴定样本；摇床：培养基 + 已鉴定样本 → 细胞培养物。
3. 离心机：细胞培养物 → 粗产物 + 废培养基；**PCR 仪：粗产物 → 空质粒 ×2**。
4. **基因提取器**：组织样本 → 按生物来源选择基因片段（青蛙→跳跃提升等）。
5. 质粒构建仪：空质粒 + 1~5 个基因片段 + 缓冲液 + 限制酶 → 重组质粒 → 工程菌株 → 稳定菌株。
6. **发酵桶：稳定菌株 → 代谢产物 ×2 + 废培养基**。

仅保留 4 个原料类配方：培养基（糖+骨粉+玻璃瓶）、缓冲液（培养基+糖，×2）、限制酶（粗产物+玻璃瓶）、发酵混合料（糖+野生酵母）。

物品 tooltip 显示性状词条、表达强度、污染值、基因槽位与来源标签。

## 阶段0/1：采集与基础实验室

- **采样管／无菌棉签**：右键泥土采集微生物样本（污染值 0~30，25% 概率野生酵母）；右键成熟作物采集作物样本；有耐久。
- **简易发酵桶**：发酵混合料 → 乙醇 + 废培养基；微生物样本 → 乳酸 + 废培养基；稳定菌株 → 代谢产物 ×2 + 废培养基。
- **显微镜工作台**：微生物样本 → 已鉴定样本，保留污染值。
- **高压灭菌锅**：任意带污染值的物品 → 污染值清零。
- **摇床培养箱**：培养基 + 已鉴定样本 → 细胞培养物；污染值 >50 时报废。
- **离心机**：细胞培养物 → 粗产物 + 废培养基。
- **PCR 扩增仪**：基因片段 → 数量翻倍；粗产物 → 空质粒 ×2。
- 六台机器共用原版风格 GUI：原料 / 试剂 / 产物 / 副产物槽 + 进度条；悬停显示名称、性状与空槽用途。
- 模型与贴图预览：`docs/assets-preview.html`。

## 阶段2：基因工程（单方块仪器）

旧的环绕冷藏模块、工程师锤与 3×3×3 整体机柜已全部废弃。

### 质粒构建仪 `bioforge:gene_editor`

- 主槽放空质粒 → 解锁 3 个基因槽；插满第 3 格开第 4 格，插满第 4 格开第 5 格（最多 5 个）。
- 底部放入缓冲液 + 限制酶 → 约 10 秒产出重组质粒，性状写入 `gene_slots` 组件。
- 重组质粒 + 细胞培养物 → 工程菌株或失败培养物；工程菌株 → 稳定菌株（继承性状，表达 +1，污染清零）。
- 交互：右键开 GUI；空手且产物槽有物品时优先取出。

### 基因提取器 `bioforge:gene_extractor`

- 所有生物死亡都会掉落组织样本，样本带 `gene_source` 组件记录生物 ID。
- 手持组织样本右键投入提取器，GUI 列出该生物可提取的 2 个性状选项，点击按钮产出对应基因片段。
- 青蛙→跳跃提升／水下呼吸，兔子→跳跃提升／速度，蜘蛛→速度／夜视，末影人→夜视／速度等；未知生物提供生命恢复／幸运。
- 基因片段共用一张贴图，性状由 `gene_trait` 组件标记，tooltip 采用附魔书式标签；右键使用获得对应药水效果 60 秒。

### 贴图与 GUI

- 所有物品贴图为 RGBA 透明底，直接透出原版物品栏 UI，不再出现黑色背景。
- 空质粒、营养液、作物样本、培养物、旧灰模物品全部补齐贴图；基因片段共用 `gene_fragment.png`。
- 加工机器与质粒构建仪 GUI 均为 176×166 原版灰阶风格，带悬停提示。

**验证状态**：本地纯 Java 自检通过（`BIOREACTOR OK`、`GENE EDITOR LAYOUT OK: 3 -> 4 -> 5 slots`、`GENE TRAITS OK: frog -> jump_boost`、`GUI BACKGROUND OK`、`RECIPE CLOSURE OK: 15 removed, 4 kept`）；76 个 JSON 可解析、44 张 PNG 行数据合法、全部物品贴图为 RGBA 且有模型。本轮 CI 结果与 jar 路径见 `build-output.log` 与 `artifacts/`。
