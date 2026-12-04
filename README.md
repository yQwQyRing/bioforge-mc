# BioForge

[![Build BioForge](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml/badge.svg)](https://github.com/yQwQyRing/bioforge-mc/actions/workflows/build.yml)

以现实生物工程为灵感的 Minecraft Mod，当前完成**灰模验证 + 设计提纲阶段0/1**。

GitHub 仓库：https://github.com/yQwQyRing/bioforge-mc
CI 已验证编译通过，构建产物：`build/artifact/bioforge-0.1.0.jar`。

- Minecraft 1.21.1 / NeoForge 21.1.x / Java 21
- 单人向，轻度科学抽象（基因 = 性状词条，不做真实序列计算）
- 全部物品复用原版材质，先验证玩法闭环

设计文档：[docs/GDD.md](docs/GDD.md)（灰模阶段）、[docs/设计重点大纲.md](docs/设计重点大纲.md)（后续开发权威提纲）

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
- 机器交互：手持原料右键投入，空手右键取出产物与副产物。

配套合成：腐肉+玻璃瓶→组织样本；糖+野生酵母→发酵混合料；糖+骨粉+玻璃瓶→培养基。

**验证状态**：Java 语法与 82 个 JSON 资源已本地校验；本地提交 `dd434fb` 已生成补丁 `docs/stage0-1.patch`，但推送到 GitHub 被当前网络阻断，CI 编译尚未执行。网络恢复后执行 `git push origin main` 即可触发构建。
