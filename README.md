# BioForge

[![Build BioForge](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml/badge.svg)](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml)

以现实生物工程为灵感的 Minecraft Mod，当前完成**灰模验证 + 设计提纲阶段0/1 + 阶段2 单方块基因工程**。

GitHub 仓库：https://github.com/yQwQyRing/bioforge-mc
CI 历史验证：阶段0/1 run `47319070286`，v2 资产 run `47342268104`，GUI 接入 run `47349984914`，贴图修复 run `47357135420`，模型与 UI 修复 run `47361729833`，多方块整体机柜 run `47468965264`。构建产物：`build/artifact/bioforge-0.1.0.jar`；同一 jar 也由 CI 推送到仓库的 `artifacts/bioforge-0.1.0.jar`，便于在没有 Actions 登录态时取回。

- Minecraft 1.21.1 / NeoForge 21.1.x / Java 21
- 单人向，轻度科学抽象（基因 = 性状词条，不做真实序列计算）
- 阶段0/1 已换成自制 v2 贴图与部件化模型；灰模配方仍复用原版材质验证闭环
- 阶段2 基因工程：单方块质粒构建仪 + 3~5 槽性状组合系统，全部使用自制贴图与模型

设计文档：[docs/GDD.md](docs/GDD.md)（含阶段2实现方案）、[docs/设计重点大纲.md](docs/设计重点大纲.md)（后续开发权威提纲）

## 目录结构

- `src/main/java/com/bioforge/`：注册、数据组件、tooltip 逻辑
- `src/main/resources/data/bioforge/recipe/`：灰模流程配方（合成 + 烧炼；1.21.1 的结果字段为 `id`）
- `src/main/resources/data/bioforge/advancement/recipes/`：配方书解锁进度（进游戏即解锁全部灰模配方）
- `src/main/resources/assets/bioforge/`：语言文件、模型与贴图

## 构建与运行

```bash
./gradlew build          # 构建 jar
./gradlew runClient      # 启动客户端
./gradlew runServer      # 启动服务端
```

构建产物在 `build/libs/`。

## 环境注意

当前沙箱网络无法访问 `maven.neoforged.net`，因此依赖解析可能失败。若遇到
`Plugin [id: 'net.neoforged.gradle.userdev'] was not found`，但 GitHub Actions 已在境外 runner 上
完成编译验证并上传 jar，可直接下载。Gradle 发行版已切换为腾讯云镜像，无需再从境外源下载。

## 灰模玩法流程

1. 小麦 + 玻璃瓶 → 作物样本
2. 作物样本烧炼 → 细胞培养物
3. 培养物 + 骨粉/萤石粉/羽毛 → 三种基因片段
4. 基因片段 + 空质粒 → 工程质粒
5. 工程质粒 + 培养物 → 工程菌株
6. 工程菌株烧炼 → 稳定菌株
7. 稳定菌株 + 糖 → 代谢产物

物品 tooltip 显示携带的性状词条与表达强度。

配方在配方书中默认全部解锁，便于灰模验证；后续接入科技树时改为按条件解锁。

## 阶段0/1：采集与基础实验室

- **采样管／无菌棉签**：右键草方块/泥土采集微生物样本（污染值 0~30），25% 概率额外获得野生酵母；工具有耐久。
- **简易发酵桶**：投入发酵混合料 → 乙醇 + 废培养基；投入微生物样本 → 乳酸 + 废培养基（200 tick）。
- **显微镜工作台**：投入微生物样本 → 已鉴定样本，保留污染值（100 tick）。
- **高压灭菌锅**：投入任意带污染值的物品 → 污染值清零（120 tick）。
- **摇床培养箱**：先投培养基、再投已鉴定样本 → 细胞培养物；污染值 >50 时产出报废批次（300 tick）。
- **离心机**：投入细胞培养物 → 粗产物 + 废培养基（200 tick）。
- **PCR 扩增仪**：投入任意基因片段 → 数量翻倍（150 tick）。
- 机器交互：手持原料右键快速投入；空手右键在有待取产物时取出，否则打开 GUI；潜行右键始终打开 GUI。
- GUI：四个槽位（原料 / 试剂 / 产物 / 副产物）+ 实时进度条，产物与副产物槽只能取出。摇床试剂槽只接受已鉴定样本。
- 机器模型与物品贴图已升级到 v2（按真实仪器结构重做），预览页见 `docs/assets-preview.html`。

配套合成：腐肉+玻璃瓶→组织样本；糖+野生酵母→发酵混合料；糖+骨粉+玻璃瓶→培养基。

**验证状态**：GitHub Actions 编译通过（run `47319070286`），jar 已取回本地。期间修复了两处 1.21.1 API 变更：`ItemStack.hurtAndBreak` 需要 `ServerLevel`/`ServerPlayer`，`BlockEntity.saveAdditional/loadAdditional` 需要 `HolderLookup.Provider`。补丁备份见 `docs/stage0-1.patch`。

CI 工作流会把构建日志写入 `build-output.log`、把 jar 复制到 `artifacts/`，并推送回仓库，便于本机无法登录 Actions 页面时诊断与取回产物。

## 阶段2：基因工程（单方块质粒构建仪）

旧的环绕冷藏模块、工程师锤与 3×3×3 整体机柜已全部废弃。现在只放置一台 `bioforge:gene_editor`，右键打开 GUI 即可构建重组质粒。

- **操作流程**：主槽放入空质粒 → 显示 3 个基因插槽 → 插入不同基因片段（插满第 3 格解锁第 4 格、插满第 4 格解锁第 5 格，最多 5 个）→ 底部两格分别放入缓冲液和限制酶 → 约 10 秒后产物槽生成重组质粒。
- **缓冲液**：培养基 + 糖合成，每次产出 2 瓶；与限制酶一起构成重组反应的必需试剂。
- **限制酶**：粗产物 + 玻璃瓶合成。
- **转化模式**：主槽放重组质粒，试剂槽放细胞培养物 → 工程菌株或失败培养物。成功率 = 85% − 5%/基因数 − 污染值/10（下限 20%）。
- **筛选模式**：主槽放工程菌株 → 稳定菌株（继承全部基因槽位，表达强度 +1 上限 3，污染清零）。
- 性状通过 `bioforge:gene_slots` 数据组件从质粒一路传到最终菌株，tooltip 可查看。
- 交互：右键打开编辑界面；空手且产物槽有物品时优先取出产物。方块朝向只影响模型正面。
- GUI：176×166 原版功能方块风格灰阶面板（#c6c6c6 底、白色高光／深灰阴影边框、18×18 内凹槽位、熔炉式进度轨道）。鼠标悬停物品显示名称与性状，悬停空机器槽显示该槽用途，手持物品时优先显示手持提示。
- 资产预览与流程说明：`docs/gene-editor.html`；生成脚本 `tools/gen_gene_editor_assets.py`。
- 原灰模合成/烧炼配方保留兼容，但只有编辑器产出的菌株带组合性状。
- 阶段3 发酵工程仍保留 F/G/P 结构部件与 5×5×5 图纸校验框架，阶段2 不再出现在创造模式。

**验证状态**：CI run `47473986788`（commit `dd70a7e`）编译通过（BUILD SUCCESSFUL in 16s）；产物 `artifacts/bioforge-0.1.0.jar`（103,711 字节，29 个 class、29 张合法 PNG、102 个 JSON，含 `GeneEditorScreen.class` 与 5 个槽位提示键），`build/artifact/` 同步保留。CI 在编译前先跑 `tools/BlueprintSelfCheck.java`（阶段3图纸）和 `tools/GeneEditorSelfCheck.java`（3→4→5 槽边界 + GUI 176×166 + 原版灰阶 `#c6c6c6` 配色校验）。更早的单方块改造 run `47473505417`／`47473755153` 因 1.21.1 的 `Slot#mayTake`、`getMaxStackSize(ItemStack)`、`isMouseOver(int,int)` API 差异失败，已分别改为 `mayPickup(Player)`、移除旧重载、按菜单坐标判定悬停。
