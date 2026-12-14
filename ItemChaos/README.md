# 随机幻觉（ItemChaos）

纯客户端模组：**把物品、实体、方块、粒子的外观和声音全部随机打乱**，并且从 1.5.0 起**实体本身会被替换成会动的小型结构**（房屋、废墟、哨塔等）；从 beta0.9.14 起联机房主的设置会同步给所有装了同版本模组的玩家。但对象本身的行为、属性、数值、AI、掉落完全不变。你看到的只是“长得不对、听起来不对”，实际效果仍是原对象。

> 详细图文说明书见 [`docs/使用说明书.md`](docs/使用说明书.md)。
>
> 第一次玩？看 [`docs/玩家快速上手.md`](docs/玩家快速上手.md)——面向普通玩家，3 分钟了解玩法与安装。

支持版本：

- Fabric 1.21.1（Loader 0.20.1，Fabric API 0.116.18+1.21.1）

两个加载器的成品 jar 都在 `dist/`：

- `dist/itemchaos-fabric-1.21.1-beta0.9.14.jar`

## 截图

同一快捷栏，物品随机：

| 全部开启 | 关闭 `blocks` 分类 | 全部关闭 |
| --- | --- | --- |
| ![全部开启](docs/screenshots/all_on.png) | ![关闭方块](docs/screenshots/blocks_off.png) | ![全部关闭](docs/screenshots/all_off.png) |

世界里的方块外观随机：

![方块随机](docs/screenshots/blocks_on.png)

实体随机（同一头牛）：

| 实体模型随机开启 | 实体模型随机关闭 |
| --- | --- |
| ![实体开启](docs/screenshots/entity_on.png) | ![实体关闭](docs/screenshots/entity_off.png) |

实体被替换成会动的结构（同一头牛，附近结构为随机抽中的废墟/房屋模板）：

| 实体→结构 开启 | 实体→结构 关闭（回到替身实体模型） |
| --- | --- |
| ![实体结构开启](docs/screenshots/v14_struct_entities.png) | ![实体结构关闭](docs/screenshots/v14_struct_off.png) |

## 随机了什么

| 效果 | 实现方式 | 影响范围 |
| --- | --- | --- |
| 物品模型 | `ItemRenderer#getModel` 返回处替换为另一个物品的 `BakedModel` | 物品栏、快捷栏、手持、掉落物、展示框、GUI |
| 物品声音 | `ItemStack#getEatingSound` / `getDrinkingSound` / `getBreakingSound` 返回处替换 | 吃、喝、物品损坏 |
| 玩家行为音效 | 客户端播放层 `ClientLevel#playLocalSound` 拦下声音并改用随机音效 | 脚步、破坏/放置方块、攻击、受伤、物品使用等玩家行为音 |
| 实体模型 | `EntityRenderDispatcher` 调用 `EntityRenderer#render` 处改道：克隆一个替身实体，用替身渲染器画 | 除玩家、掉落物外的所有实体 |
| 实体声音 | `Entity#playSound` 与 `ClientLevel` 实体绑定音效处替换 | 环境音、受伤、死亡、脚步等 |
| 方块模型 | `BlockModelShaper#getBlockModel` 返回处换成另一个方块的模型（用替身自己的方块状态取模型，避免多方块模型崩溃） | 世界中所有方块外观 |
| 粒子效果 | `ParticleEngine#createParticle` 参数处替换成另一种粒子；可切换成“随机物品贴图粒子” | 火焰、雨滴、药水、爆炸等所有粒子 |
| 实体→结构 | `EntityRenderDispatcher` 调用 `EntityRenderer#render` 处整体改道：按实体类型抽一个原版小型结构模板（房屋/废墟/哨塔），逐方块用 `BlockRenderDispatcher` 画在实体位置上，随实体移动转身 | 除玩家、掉落物外的所有实体 |

所有映射由种子决定：同一物品/实体/方块/粒子在一次抽签里始终对应同一个替身。改种子、改配置或到时间自动重抽后，全部一起换一套。

服务端数据从未被修改，所以堆叠数、耐久、附魔、药水效果、食物回复、工具等级、实体血量/AI/掉落、方块硬度/掉落/碰撞全部沿用原对象。

## 物品分类

| ID | 显示名 | 判定规则（按优先级） |
| --- | --- | --- |
| `spawn_eggs` | 刷怪蛋 | `SpawnEggItem` |
| `potions` | 药水 | `PotionItem` 及其子类 |
| `armor` | 护甲 | `ArmorItem`、`ElytraItem`、`AnimalArmorItem` |
| `weapons` | 武器 | 剑、弓、弩、三叉戟、重锤、盾牌、箭 |
| `tools` | 工具 | 镐/斧/锹/锄、剪刀、钓竿、打火石、指南针、钟、刷子、拴绳、命名牌、望远镜、山羊角 |
| `buckets` | 桶 | 桶、实体桶、奶桶 |
| `food` | 食物 | 带 `DataComponents.FOOD` 的物品 |
| `blocks` | 方块 | `BlockItem` |
| `materials` | 材料 | 锭/粒/粉/宝石/碎片/原木/木板/羊毛/线/皮革/纸等常见材料 |
| `misc` | 杂项 | 以上都不匹配的物品 |

分类只影响两件事：

1. 该类的物品是否参与随机；
2. 该类的物品/方块是否可以作为“替身”被别的对象抽中（关掉“方块”后，其他物品不会再变成方块模型，世界方块也保持原版）。

## 方块分类

方块按“它看起来像什么”分成 8 类，用于控制世界方块随机化的范围（与物品分类独立）：

| ID | 显示名 | 判定规则（按优先级） |
| --- | --- | --- |
| `plants` | 植物 | 树叶、树苗、花、农作物标签；以及 vine、mushroom、bamboo、cactus、kelp 等植物名 |
| `ores` | 矿石 | 名字含 `_ore` / `raw_`，或煤/铁/铜/金/红石/青金石/钻石/绿宝石/下界合金块、远古残骸 |
| 
atural` | 自然方块 | 原木标签、`_wood` / `_log` / `_stem` / `_hyphae` 后缀，以及石头、泥土、沙子、沙砾、黏土、冰、雪、玄武岩、黑曜石等自然生成方块 |
| `light` | 光源 | 火把、灯笼、蜡烛、萤石、海晶灯、蛙明灯、末地烛等 |
| `functional` | 功能方块 | 工作台、熔炉、箱子、门、栅栏、台阶、铁轨、红石元件、附魔台、酿造台等 |
| `decoration` | 装饰 | 旗帜、地毯、花盆、告示牌、画框、头颅、蜡烛台等 |
| `building` | 建筑方块 | 木板、砖、羊毛、混凝土、陶瓦、玻璃、铜、石英、海晶石、砂岩、圆石、台阶、楼梯、墙、床、蛋糕、锁链、铁栏杆、紫水晶等 |
| `misc` | 其他 | 以上都不匹配的方块 |

- 只有“方块模型随机”总开关打开，且该方块所属分类未被关闭时，这个方块才会被换模型；**关闭的分类也不会作为替身被其他方块抽中**。
- 因此切换任意方块分类会同时改变“哪些方块被随机”和“替身池组成”，同一世界里的方块映射会随分类开关重新洗牌。
- 命令：`/itemchaos blockcategory <id> on|off`；菜单里点“方块分类…”可以逐个开关。
- 配置键：`disabledBlockCategories`。

## 实体、方块、粒子

- **实体**：除玩家和掉落物外的所有实体，只换外观和声音；默认把实体画成随机替身实体模型，打开 `structures` 后改为直接画随机小型结构（会跟着实体走、跟着转身）。
- **方块**：只换模型，碰撞、掉落、硬度、红石逻辑不变；带渲染实体（方块实体）的方块仍由原方块实体渲染器负责。
- **粒子**：默认替换粒子类型；打开 `particleitems` 后，粒子改用随机物品的贴图（更疯）。
- **实体→结构**：程序会扫描数据包里所有 `structure/*.nbt`，只保留尺寸 ≤16 格、16–200 个方块的小型结构（村庄房子、废墟、化石、沉船残片等；大型结构、林地府邸、远古城市不会出现）。原版“树”不是结构模板，因此不会变成树；数据包若提供树结构则会被纳入。距离玩家 48 格内的实体才会画结构，避免卡顿。
- **单人限定**：结构模板通过集成服务器资源管理器读取，因此只有单人存档能加载；多人服务器下没有模板可用，会自动退回“替身实体模型”。

## 定时重抽

默认 **每 180 秒（3 分钟）** 自动重抽一次，把所有可随机对象一起换一套外观/声音，并在物品栏上方提示新种子。可用 `/itemchaos auto <秒>` 修改（0 关闭），也写在配置里。

- 重抽只发生在客户端，且游戏暂停（单人 Esc 菜单）时不计时；
- 重抽后物品栏图标、手持、实体、方块、粒子、实体结构会立即刷新（会重建一次区块网格，可能有短暂卡顿）；
- 关闭“启动随机化”后，每次启动模组默认关闭，进游戏后可用 `/itemchaos all on` 临时开启。

## 红蘑菇解锁（beta0.9.14）

想让所有随机功能自己一个个打开，可以吃红蘑菇：

- 每吃一个红蘑菇，随机解锁一个还没打开的开关（共 6 个：物品图标、物品音效、实体模型、实体音效、粒子、实体变成结构；**方块模型不在蘑菇解锁列表里**，只能通过菜单/命令开启）；
- 6 个全部打开后，再吃红蘑菇不再解锁，而是把“定时随机”的间隔缩短 15 秒（最低 15 秒；默认 180 秒，从 180 吃 11 个到最低）；
- 生存模式下会消耗蘑菇，创造模式不消耗；右键时会播放进食动作（抬臂 + 咀嚼），效果要等动画结束才触发，提前松手不会生效、也不消耗蘑菇；
- 潜行 + 右键喝牛奶（单独右键只是普通喝奶）会清空计数、移除所有药水效果、关闭全部随机开关，并把定时随机恢复为 180 秒；
- 对着泥土/草方块顶面右键会正常种下红蘑菇，只有对着其它位置/方块时才会吃掉；
- 专用开关：`/itemchaos mushroom off` 或菜单里把“吃蘑菇生效”关掉，红蘑菇完全恢复原版（右键只能种植，不能吃、不计数）；
- 吃蘑菇次数写在配置 `mushroomEats` 里，`/itemchaos status` 会显示“Red mushrooms eaten / locked features”；
- 吃蘑菇时只有“幻觉式”笑话提示，不再播报具体解锁了什么；想看真实状态请用 `/itemchaos status`；
- 实现方式是在客户端进程里注入 `ServerPlayerGameMode#useItem`（开始进食）与 `LivingEntity#completeUsingItem`（吃完结算），因此只在“单人存档 / 局域网主机”生效；连别人的服务器不会生效（客户端模组改不了服务端吃物品的行为）。

![红蘑菇解锁](docs/screenshots/mushroom.png)

![右键进食](docs/screenshots/eat.png)

## 幻觉累积（beta0.9.14）

红蘑菇越吃越上头（模组菜单里手动打开的开关不算）：

- **饱和度和旧电视滤镜**：吃得越多，画面颜色越浓、扫描线和雪花噪点越强（强度 = 已吃数 / 44）；
- **日月乱转**：吃到第 7 个后，太阳和月亮开始快速交替；
- **虚假神级 buff**：同样从第 7 个开始，客户端显示一长排“神级”效果图标（速度、急迫、力量、跳跃、生命恢复、抗性、防火、水下呼吸、夜视、幸运）——**只是显示，实际完全不生效**；
- **幻觉致死**：吃下第 45 个红蘑菇会当场死亡，提示“死于幻觉，和美梦”；
- **只影响吃的人**：这些效果只对实际吃蘑菇的玩家本地生效，其他玩家看不到；
- 潜行 + 右键喝牛奶（单独右键只是普通喝奶）清空计数并从头计算：过滤与假 buff 消失，同时移除全部药水效果、关闭所有随机开关、定时随机恢复 180 秒；死亡时也会触发同样的重置。

![幻觉效果](docs/screenshots/hallucination.png)
## 游戏内命令

```
/itemchaos menu                         # 打开设置菜单（Fabric 还可按 F9）
/itemchaos status                       # 查看开关、分类数量、替身池大小
/itemchaos inspect                      # 查看主手物品 + 准星实体/方块的映射
/itemchaos entityinfo <实体id>          # 查看某类实体的模型/声音替身，例如 entityinfo minecraft:cow
/itemchaos all on|off                   # 一键全开/全关（子项也可单独 on/off）
/itemchaos models on|off                # 物品模型随机
/itemchaos sounds on|off                # 物品声音随机
/itemchaos entitymodels on|off          # 实体模型随机
/itemchaos entitysounds on|off          # 实体声音随机
/itemchaos entities on|off              # 实体模型 + 声音
/itemchaos blocks on|off                # 世界方块模型随机
/itemchaos particles on|off             # 粒子随机
/itemchaos particleitems on|off         # 粒子改用随机物品贴图
/itemchaos structures on|off            # 实体画成随机小型结构（会动的结构；关闭后回到替身实体模型）
/itemchaos mushroom on|off              # 红蘑菇能否右键食用；关闭后完全恢复原版（只能种植）
/itemchaos startup on|off               # 是否默认启用（关闭后启动时模组为关闭状态）
/itemchaos auto [seconds]               # 定时重抽间隔，0 = 关闭
/itemchaos category <id> on|off         # 按物品分类开关，id 见上表
/itemchaos reshuffle [seed]             # 立即重抽；省略 seed 则随机
/itemchaos help                         # 命令帮助
```

所有命令都是客户端命令，单人/多人可用，即时生效并写回配置文件。

## 游戏内菜单

游戏内输入 `/itemchaos menu`，或在 Fabric 下按 `F9`，可打开设置界面（不限制游戏模式：生存、创造、是否开作弊都能打开）：

- 一行一个开关：全部随机（一键全开/全关）、物品图标、物品音效、方块模型、粒子、粒子用物品贴图、实体模型、实体音效、实体变成结构、进世界重新抽、吃蘑菇生效；所有子项相互独立，不需要先开总开关；
- 底部滑条调整自动重抽间隔（0–600 秒，步进 15 秒）；
- “重新随机”立即换种子，“物品分类…”可逐个开关 10 个物品分类。

菜单改动会立刻写回 `config/itemchaos.json` 并生效。
![设置菜单](docs/screenshots/menu.png)

![物品分类](docs/screenshots/categories.png)


## 配置文件

路径：`config/itemchaos.json`（开发环境为 `run/config/itemchaos.json`）。

```json
{
  "enabled": true,
  "randomizeModels": true,
  "randomizeSounds": true,
  "randomizeEntityModels": true,
  "randomizeEntitySounds": true,
  "randomizeBlocks": true,
  "randomizeEntityStructures": true,
  "randomizeParticles": true,
  "particleItemTextures": false,
  "startupRandomization": true,
  "autoReshuffleSeconds": 180,
  "seed": 20241212,
  "mushroomEats": 0,
  "lastEater": "",
  "disabledCategories": [],
  "disabledBlockCategories": []
}
```

- `enabled`：总开关状态（菜单“全部随机”按钮一键全开/全关时更新；子项实际由各自 `randomize*` 字段控制，不依赖它）；
- `randomizeModels` / `randomizeSounds`：物品模型 / 物品声音；
- `randomizeEntityModels` / `randomizeEntitySounds`：实体模型 / 实体声音；
- `randomizeBlocks`：世界方块模型；
- `randomizeEntityStructures`：实体是否画成随机小型结构（单人存档有效）；
- `randomizeParticles` / `particleItemTextures`：粒子随机 / 粒子改用物品贴图；
- `startupRandomization`：启动时是否默认开启；
- `autoReshuffleSeconds`：定时重抽秒数，0 关闭；
- `seed`：抽签种子，固定种子可复现同一套错乱；
- `mushroomEats`：已吃红蘑菇数（牛奶/死亡清零）；
- `lastEater`：最后吃蘑菇的玩家 UUID（用于“只有本人看见幻觉”）；
- `disabledCategories`：被关闭的物品分类 ID 列表；
- `disabledBlockCategories`：被关闭的方块分类 ID 列表。

## 构建

### Fabric

需要 JDK 21 和 Gradle 8.10+，首次构建需要联网下载 Minecraft 资源与映射：

```bash
gradle :fabric:build
# 产物：fabric/build/libs/itemchaos-fabric-beta0.9.14.jar
```

## 联机同步（beta0.9.14，Fabric）

- 单人开房间（LAN）时，**房主**的 `/itemchaos` 命令与模组菜单改动会通过自定义数据包广播给所有装了本模组的客户端，世界随机对所有玩家同时可见；
- 加入的玩家进入时自动收到房主当前设置；普通玩家本地的菜单改动不会反向覆盖房主；
- 蘑菇的幻觉、老电视滤镜、假 buff 仍只对**吃下蘑菇的玩家本人**可见（按 UUID 判定）；牛奶/死亡重置由房主结算后再同步；
- 同步在 **Fabric 端**实现；同一房间的玩家需安装同版本模组。

## 已知限制

- 纯客户端：服务器不用装；其他玩家看你仍是原版，只有你自己看到/听到错乱。
- 护甲穿戴音效在 1.21.1 由服务端播放（`LivingEntity.onEquipItem` 里 `!level().isClientSide()`），客户端无法替换。
- 使用自定义渲染器的物品（箱子、盾牌、收纳袋等）不会作为物品替身，也不会被替换，以免出现空图标。
- 带模型 overrides 的物品（拉弓、钓鱼竿等）只显示替身模型的基础外观。
- 实体→结构只在单人存档有效：结构模板通过集成服务器读取，多人服务器没有模板，会自动退回替身实体模型。
- 结构由 16–200 个方块组成；逐方块绘制比普通实体渲染重，实体离玩家超过 48 格时不画结构，避免卡顿。
- 结构内部的方块实体（箱子、告示牌等）按静态方块模型绘制，不播放开合/文字动画；结构随实体移动但不会真的破坏或放置方块。
- 重抽只重建玩家身边 3×3 区块，附近方块立即更新；远处区块要等玩家走近才更新。
- 实体阴影仍由原实体渲染器绘制，可能和替身模型不完全贴合。
- 服务器直接广播的“无实体位置音效”不替换。
- **方块替身按透明类别配对**：不透明实心方块只和不透明实心方块互换；半透明/非实心方块（玻璃、树叶、花草、台阶、栅栏、火把等）只和同类互换，保持透明质感；告示牌（含悬挂告示牌）不参与替换。`/itemchaos status` 会给出对应警告，方块自身行为/掉落/硬度不变。

## 已验证

- Fabric 1.21.1 开发客户端（`runClientTest` + quickPlay）：命令生效、配置写回、物品/实体/方块/粒子替换、实体→结构替换、各分类与总开关即时生效。
- 方块：`/itemchaos blocks off` 后墙体立即恢复原版，`on` 后立即重新随机；日志与截图（`docs/screenshots/blocks_on.png`）确认。
- 粒子：日志确认 `item:flame -> netherite_pickaxe`、`rain -> fletching_table`、`heart -> glow_squid_ink` 等映射，粒子模式与物品贴图模式都生效。
- 定时重抽：`/itemchaos auto 5` 后日志出现 `Item Chaos auto reshuffle, seed <new>`，间隔按设置执行。
- `/itemchaos entityinfo minecraft:cow` 输出 `structure -> village/plains/houses/plains_small_house_1 (153 blocks)`，证明结构替身映射与命令可用。
- 实体→结构：日志确认 `EntityChaos structure templates loaded: 4`，`entity.minecraft.cow`/`entity.minecraft.slime` 抽到 `ruined_portal/portal_1`（106 方块）并渲染在实体位置；`/itemchaos structures off` 后立即回到替身实体模型（见截图）。
