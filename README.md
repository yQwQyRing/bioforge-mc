# BioForge

[![Build BioForge](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml/badge.svg)](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml)

以现实生物工程为灵感的 Minecraft Mod，当前完成**灰模验证 + 设计提纲阶段0/1 + 阶段2 基因工程**。

GitHub 仓库：https://github.com/yQwQyRing/bioforge-mc
CI 已验证编译通过：阶段0/1 run `47319070286`，v2 资产 run `47342268104`，GUI 接入 run `47349984914`，贴图修复 run `47357135420`，模型与 UI 修复 run `47361729833`，方块遮挡修复 run（CI 回推 `daefd6d`）。构建产物：`build/artifact/bioforge-0.1.0.jar`；同一 jar 也由 CI 推送到仓库的 `artifacts/bioforge-0.1.0.jar`，便于在没有 Actions 登录态时取回。

- Minecraft 1.21.1 / NeoForge 21.1.x / Java 21
- 单人向，轻度科学抽象（基因 = 性状词条，不做真实序列计算）
- 阶段0/1 已换成自制 v2 贴图与部件化模型；灰模配方仍复用原版材质验证闭环
- 阶段2 基因工程：多方块基因编辑器 + 性状组合系统，全部使用自制贴图与模型

设计文档：[docs/GDD.md](docs/GDD.md)（含阶段2实现方案）、[docs/设计重点大纲.md](docs/设计重点大纲.md)（后续开发权威提纲）

## 目录结构

- `src/main/java/com/bioforge/`：注册、数据组件、tooltip 逻辑
- `src/main/resources/data/bioforge/recipe/`：灰模流程配方（合成 + 烧炼；1.21.1 的结果字段为 `id`）
- `src/main/resources/data/bioforge/advancement/recipes/`：配方书解锁进度（进游戏即解锁全部灰模配方）
- `src/main/resources/assets/bioforge/`：语言文件、灰模模型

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

## 阶段2：基因工程

多方块「基因编辑器」采用**沉浸工程风格**：通用结构部件 + 主控制器 + 工程师锤激活 + 3D 图纸校验。

- **搭建**：按 `docs/multiblock-blueprints.html` 的分层图，用工业钢架／加压观察窗／冷藏模块／铜制管路搭出 3×3×3 生物安全柜，主控制器嵌在前面板中心。
- **激活**：手持工程师锤右键主控制器，图纸完全匹配即组装成功，机器开始运转；再次右键拆散。朝向由放置控制器时的朝向决定。
- **整体视觉**：激活后主控制器切换为 3×3×3 整体机柜模型（钢壳＋前面板＋观察窗＋仪表＋顶部铜排风管，沉浸工程焦炉式），把内部零散结构部件包住；拆散或拆掉任一部件后外壳自动收起，恢复零散部件。由方块状态 `assembled` 驱动，客户端自动同步。
- **停机**：拆掉任意部件后结构失效，机器自动停机并收起外壳；GUI 显示「结构：已组装」或「不符 N 格」。
- **阶段3 复用**：5×5×5 工业发酵罐共用同一套部件与校验框架（`MultiblockPatterns.BIOREACTOR` 图纸已预留）。

- **限制酶**：粗产物 + 玻璃瓶合成，编辑器重组模式的必需试剂。
- **重组模式**：主槽放空质粒，另外 1~3 槽放基因片段，试剂槽放限制酶 → 重组质粒（携带组合性状）。
- **转化模式**：主槽放重组质粒，试剂槽放细胞培养物 → 工程菌株或失败培养物。成功率 = 85% − 5%/基因数 − 污染值/10（下限 20%）。
- **筛选模式**：主槽放工程菌株 → 稳定菌株（继承全部基因槽位，表达强度 +1 上限 3，污染清零）。
- 性状通过 `bioforge:gene_slots` 数据组件从质粒一路传到最终菌株，tooltip 可查看。
- 交互：右键核心打开编辑界面；空手且产物槽有物品时优先取出产物。
- 资产预览：`docs/assets-stage2-preview.html`、`docs/assets-stage2-gui-preview.html`（GUI 背景）。
- 原灰模合成/烧炼配方保留兼容，但只有编辑器产出的菌株带组合性状。

**验证状态**：整体机柜视觉 CI run `47468965264` 编译通过（BUILD SUCCESSFUL in 19s），产物提交 `14c6f3c`，jar 已取回：`build/artifact/bioforge-0.1.0.jar`（106,852 字节，31 个 class、29 张合法贴图、104 个 JSON，含 31 部件整体模型与 8 个 blockstate 变体）。此前崩溃修复 run `47460710505`、多方块改造 run `47457800704`、基因工程初版 run `47371164453`。

**崩溃修复**：首版多方块阶段3预留图纸用 `new String[5*5*5]` 只填了 25 行，导致 `MultiblockPatterns` 静态初始化抛 `IllegalArgumentException`，拿工程师锤右键即崩溃。现把图纸数据抽到不依赖 MC 的 `MultiblockBlueprints`，用动态列表生成；CI 在编译前先跑 `tools/BlueprintSelfCheck.java` 校验两份图纸的行列数与控制器位置。
