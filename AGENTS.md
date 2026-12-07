# PoopSky 开发指南

PoopSky（`poopsky`）是 Minecraft 1.21.1 的空岛生存模组。使用 Java 21、NeoForge 和 Parchment。构建与依赖版本以 `gradle.properties`、`build.gradle` 为准。

## 项目入口

| 位置 | 用途 |
|---|---|
| `src/main/java/com/altnoir/poopsky/` | Java 源码，入口为 `PoopSky` 和 `PoopSkyClient` |
| `init/`、`content/`、`client/` | 注册、玩法实现、客户端代码 |
| `impl/event/`、`impl/network/`、`mixin/` | 事件、网络包、Mixin |
| `data/`、`impl/DataGenerators.java` | 数据生成器及入口 |
| `src/main/resources/`、`src/generated/resources/` | 手写资源、Datagen 输出，两者均随模组加载 |

## 注册与代码

- 用 `PoopSky.registrate()` 获取 AbyssLib 的 Reginth。方块、物品优先复用 `PoBlocks`、`PoItems` 的注册辅助方法，特殊战利品沿用现有 loot 回调。Reginth 的 supplier 参数用 `NonNullSupplier`。
- `PoRecipes`、`PoComponents` 和 `PFluidTypes` 沿用 NeoForge `DeferredRegister`。集中在 `PoopSky` 初始化，注册类需要时保留 `register()` 以触发类加载。
- 保留上游 `com.tterrag.registrate:Registrate` 两条依赖。 `compileOnly` 用于 Create 公开 API 的类型解析，`runtimeOnly` 用于加载开发环境中依赖它的第三方模组。业务源码统一使用 Reginth。
- 注册 ID 用 `snake_case`，使资源路径、配方名和本地化键一致。新注册类优先用 `Po` 前缀。方块、物品、实体实现分别放在 `content/block/p/`、`content/item/p/`、`content/entity/p/`。
- 方块实体在 `PoBlockEntityType` 注册，菜单在 `PoMenuTypes` 注册。物品状态优先用 `PoComponents` 中的 `DataComponentType`。
- 用 `BlockBehaviour.Properties.of()` 或 `ofFullCopy()` 建立方块属性。碰撞、导通、刷怪和可替换性按需要显式设置。非完整碰撞箱需要导通时使用 `isRedstoneConductor(Blocks::always)`。
- 客户端初始化集中在 `PoopSkyClient`。渲染、模型、粒子和客户端音效沿用现有包与客户端入口。通用玩法保持可在独立服务端加载。
- 代码沿用现有格式，链式调用逐行写，注释解释实现约束。

## 事件、网络与兼容

- 注册、生命周期和 Datagen 用 mod bus（`PoModEvents`）。游戏事件用 NeoForge 游戏总线（`PoGameEvents`）。
- 优先用 NeoForge 事件或公开接口。Mixin 类以 `Mixin` 结尾，注入方法使用私有的 `poopsky$` 前缀。在 `src/main/resources/poopsky.mixins.json` 声明，客户端注入放在 `client` 数组，兼容级别为 `JAVA_21`。
- 网络包在 `PoNetworking.registerNetworking()` 注册，使用 `CustomPacketPayload`、`TYPE` 和 `STREAM_CODEC`。服务端重新校验玩家状态、维度、距离和目标。
- 可选联动集中在 `compat/<modid>/`，通过 `PoMods` 检测加载后再注册。JEI 保留 `RecipeHolder<实际配方类型>` 和原始配方 ID。
- 通用配置在 `Config` 里用 `ModConfigSpec` 定义，注册为 `COMMON`。变更后同步运行时缓存与 `poopsky.configuration.*` 翻译。

## 资源与本地化

- 资源 ID 用 `PoopSky.loc()`。配方目录是 `data/<namespace>/recipe/`。自定义配方从 `PoRecipes`、`content/recipe/` 和 `data/recipe/RecipeGen.java` 查找。
- 标签常量放在 `PoTags`，交给对应的 `*TagGen` 或 `*TagsGen` 生成，保留正确的 `minecraft`、`neoforge`、`c` 或 `poopsky` 命名空间。
- 数据包扩展的苍蝇和厕所定义分别位于 `poopsky_data/fly_types.json` 与 `poopsky_data/toilet_type/*.json`，由 `FlyTypeManager` 与 `ToiletTypeManager` 读取。
- 新增或修改本地化键时，以 `src/main/resources/assets/poopsky/lang/zh_cn.json` 为基准同步各语言。手写语言文件保持相同的键、顺序与空行。使用 UTF-8 无 BOM、两空格缩进。繁中遵循 [Minecraft 繁体译名标准](https://minecraft.fandom.com/zh/wiki/Minecraft_Wiki:译名标准化/繁体译名)。
- 英文生成项更新 Reginth 的 `.lang()` 或 `LangGen`。帕秋莉书页同时维护 `zh_cn` 与 `en_us` 的条目、页序和链接。
- 配方、掉落、标签和生成型资源从对应的 Datagen 源码修改。运行 `runData` 后检查相关生成文件。

## 容易踩坑

- 持续循环音效用 `AbstractTickableSoundInstance` 管理启停。初始音量必须大于零，否则声音引擎不会创建通道。
- 水平坐标中 `+X` 向东，`+Z` 向南。Yaw 为 0 时面向南，前向为 `(-sin(yaw), 0, cos(yaw))`，右向为 `(-cos(yaw), 0, -sin(yaw))`。

## 验证命令

| 命令 | 用途 |
|---|---|
| `./gradlew compileJava` | 编译 Java |
| `./gradlew runData` | 生成并核对资源 |
| `./gradlew runClient` / `./gradlew runServer` | 启动开发客户端或服务端 |
| `./gradlew build` | 构建模组 |

Windows PowerShell 使用 `.\gradlew.bat`。确认改动对应的编译、资源或游戏行为，并清理本次创建的临时文件。
