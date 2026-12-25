# World of Zuul 实践报告

交付版《消失的实验数据》是一款 Java 单机探险游戏。玩家从校门出发，寻找失物、核对停电线索、修复服务器，最后向教授确认实验数据已恢复。命令行和中文图形界面共用游戏规则与存档。

| 阅读目的 | 对应内容 |
|---|---|
| 理解模板 | 第 1、2 节的原始交互、六类 UML 与房间关系 |
| 查看重构 | 第 3 节的命令分派、[源码注释提交](https://github.com/Hank-87/world-of-zuul-1-template/commit/fe7de95)及[当前结构图](docs/design.md) |
| 了解玩法 | [当前操作与路线](docs/campus.md)，共 12 个地点、18 件物品、17 个命令和 4 项成就 |
| 检查交付 | 第 12 节的测试分组、缺陷复测和版本记录，或直接运行 [回归脚本](scripts/verify.ps1) |

第 4 至 11 节按版本保留当时的实现和验收结果。旧版操作、数量和截图仅用于说明迭代过程。

## 1. 原版运行检查

使用 JDK 21.0.10 在 Windows 上编译并运行[原始版本](https://github.com/Hank-87/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23)。入口为 `cn.edu.whut.sept.zuul.Main`。启动时玩家位于大学校门外，可以向东、向南或向西移动。

在当前仓库根目录打开 PowerShell 7，将 `JAVA_HOME` 指向 JDK 后运行以下命令。也可在第一条命令后加 `-JdkHome 'JDK安装目录'` 指定路径。

```powershell
./scripts/smoke.ps1
& "$env:JAVA_HOME/bin/java.exe" -cp "out/smoke;out/lib/sqlite-jdbc.jar" cn.edu.whut.sept.zuul.Main --cli
```

以上命令在当前版本中复测保留下来的原始行为。第一条命令编译源码并自动检查交互结果，第二条命令启动游戏供手动操作。编译产物放在 Git 已忽略的 `out/smoke` 下。

### 测试结果

[检查脚本](scripts/smoke.ps1)在同一局游戏中按顺序输入以下命令。脚本根据提示符分隔各次响应，避免把开场的校门描述误判为返回校门成功。

| 输入 | 实际响应 | 结果 |
|---|---|---|
| `help` | 列出 go、quit、help | 通过 |
| `go east` | 进入阶梯教室 | 通过 |
| `go west` | 回到校门 | 通过 |
| `go north` | 提示该方向没有门 | 通过 |
| `go` | 提示补充方向 | 通过 |
| `xyz` | 提示无法识别命令 | 通过 |
| `quit now` | 提示参数有误，继续接受输入 | 通过 |
| `quit` | 输出告别语，进程正常退出 | 通过 |

这组检查覆盖控制台交互。命令分派改动后重新执行这组检查，新增行为由 JUnit 单独验证。

## 2. 原始工程结构

课程讲义图 7-1 描述了五个核心类，仓库另有启动入口 Main。以下分析对应原版 `9c68839`。六个类均位于 [cn.edu.whut.sept.zuul](https://github.com/Hank-87/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23/src/cn/edu/whut/sept/zuul) 包中。

```mermaid
classDiagram
    class Main {
        +main(String[] args) void$
    }
    class Game {
        -Parser parser
        -Room currentRoom
        +play() void
        -processCommand(Command command) boolean
        -goRoom(Command command) void
    }
    class Parser {
        -Scanner reader
        +getCommand() Command
        +showCommands() void
    }
    class CommandWords {
        +isCommand(String word) boolean
        +showAll() void
    }
    class Command {
        -String commandWord
        -String secondWord
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        +setExit(String direction, Room neighbor) void
        +getExit(String direction) Room
        +getLongDescription() String
    }
    Main ..> Game : 创建并启动
    Game --> "1" Parser : 读取输入
    Game --> "1" Room : 当前位置
    Parser --> "1" CommandWords : 校验命令
    Parser ..> Command : 创建
    Game ..> Command : 执行
    Room --> "0..*" Room : 按方向查找邻居
```

### 输入一次 go south 时发生了什么

1. `Main.main` 创建 `Game`，构造时建立地图并把当前位置设为校门。随后 `play()` 进入循环。
2. `Parser.getCommand()` 读入整行，最多提取两个词。它用 `CommandWords.isCommand` 校验第一个词，再构造保存 `go` 和 `south` 的 `Command`。空行或未知命令会得到首词为 `null` 的对象。
3. `Game.processCommand()` 选择 `goRoom()`。校门对应的 `Room` 从出口表查到实验室，游戏更新 `currentRoom` 并打印描述。如果没有该出口，位置保持不变。
4. 移动后循环继续。只有不带第二个词的 `quit` 使处理方法返回 `true`，从而结束游戏。

### 校园地图

图中每条边对应一条 `setExit` 调用。出口按方向独立保存，设置去程不会自动生成回程。

```mermaid
flowchart LR
    P[校园酒吧] -->|east| O[校门 · 起点]
    O -->|west| P
    O -->|east| T[阶梯教室]
    T -->|west| O
    O -->|south| L[计算机实验室]
    L -->|north| O
    L -->|east| A[计算机管理办公室]
    A -->|west| L
```

实测从校门依次执行八次 `go`，方向为 `west → east → east → west → south → east → west → north`。依次到达酒吧、校门、教室、校门、实验室、办公室、实验室和校门，覆盖全部八个出口。

## 3. 消失的实验数据

第二次需求评审后，主线从搬运摄影器材调整为恢复实验数据。取回相机和三脚架改为可选成就，负重机制仍有独立的验证场景。第一次方案保留在 [v0.1.0](https://github.com/Hank-87/world-of-zuul-1-template/blob/v0.1.0/REPORT.md)。

早期设计有 12 个地点、15 件物品和 16 个命令。v0.5.0 增加三件物品和开柜命令，见[现行玩法规格](docs/campus.md)。

| 教师参考项 | 验收重点 | 跟踪任务 |
|---|---|---|
| 1 | 多物品与 look | [#5](https://github.com/Hank-87/world-of-zuul-1-template/issues/5) |
| 2、3 | 同一历史栈支持单步与连续返回 | [#6](https://github.com/Hank-87/world-of-zuul-1-template/issues/6) |
| 4 | 随机传送与安全落点 | [#10](https://github.com/Hank-87/world-of-zuul-1-template/issues/10) |
| 5 | 玩家、负重、取放、饼干与总重 | [#7](https://github.com/Hank-87/world-of-zuul-1-template/issues/7) |
| 7 | Swing 与命令行共享进度 | [#13](https://github.com/Hank-87/world-of-zuul-1-template/issues/13) |
| 8 | SQLite 三槽存档与设置 | [#12](https://github.com/Hank-87/world-of-zuul-1-template/issues/12) |

本次选择单机模式，暂不涉及第 6 项网络多人游戏。主线、NPC 与探索成就见 [#11](https://github.com/Hank-87/world-of-zuul-1-template/issues/11)。

### 命令分派

原版在 `CommandWords.validCommands` 维护命令名，同时在 `Game.processCommand` 逐一比较字符串。如果只在数组加入 `look`，帮助会列出它，解析器也会接受它，但游戏不会执行任何操作。

### 第三阶段实现与验证

每局游戏建立自己的 `CommandRegistry`。它用 `LinkedHashMap` 保存命令和处理器，帮助文本直接读取键的插入顺序。原来的 `CommandWords` 和 `processCommand` 条件链已移除。第 2 节保留原版类图供对照。

```mermaid
flowchart LR
    A[ConsoleUI] -->|输入行| B[Parser.parse]
    B --> C[Command]
    C --> D[Game.execute]
    D --> E[CommandRegistry.dispatch]
    E --> F[CommandHandler]
    F --> G[CommandResult]
    G -->|文本与退出标志| A
```

与初稿相比，解析器只负责分词，未知命令在分派时统一处理。桌面端也将操作转换成命令并交给同一套处理器。返回结果含文本和退出标志。保存与读取由会话层处理，因此 17 个命令中有 15 个注册在游戏引擎内。

新增命令时，在游戏构造方法注册处理器即可。例如现有的 `commands.register("go", this::goRoom)` 同时完成了命令绑定和帮助登记。重复名称会抛出异常，原有处理器不受影响。[注册表测试](test/cn/edu/whut/sept/zuul/CommandRegistryTest.java)用临时命令 count 验证了调用次数和未知命令不会误触发处理器。

原版会忽略第三个词，输入 `go east extra` 仍会移动。新版保留命令名之后的全部文本，遇到多余参数会提示用法并保持原位。控制台读到输入结束时也能正常结束循环。

#### 复测方法

在 PowerShell 7 中将 JAVA_HOME 设为 JDK 21，进入仓库根目录。测试脚本首次运行从 Maven Central 下载 JUnit Platform Console Standalone 1.11.4，并校验 SHA-256。当前版本还需要 SQLite JDBC 3.49.1.0。离线复测可事先将两个校验通过的文件放在 `out/junit-platform-console-standalone-1.11.4.jar` 和 `out/lib/sqlite-jdbc.jar`。

```powershell
./scripts/test.ps1
./scripts/smoke.ps1
& "$env:JAVA_HOME/bin/javadoc.exe" -quiet -private -Werror -Xdoclint:all -encoding UTF-8 -d out/api-docs -sourcepath src cn.edu.whut.sept.zuul
```

从提交 `59a1c94` 导出干净副本，使用 JDK 21 复测。严格编译和含私有成员的 Javadoc 检查通过。

| 测试范围 | 通过数 | 重点 |
|---|---:|---|
| RoomTest | 3 | 单向出口、替换出口、描述 |
| CommandRegistryTest | 4 | 注册顺序、重复绑定、隔离和非法名称 |
| GameTest | 13 | 移动、空行、未知命令、额外参数、退出和多局隔离 |
| ConsoleUITest | 2 | 输入结束和退出后停止读取 |
| 控制台脚本 | 8 | 第 1 节的原始交互，单独统计 |

[详细设计](docs/design.md)说明当前类关系和存档边界。程序构建时使用同一份[建表脚本](docs/save-schema.sql)。

### 编码规范

沿用现有包名和四空格缩进。类名用大驼峰，字段与方法用小驼峰，常量用大写下划线。Javadoc 说明参数、返回值、空值含义和状态变化。单元测试分别断言输出和实际状态，失败路径检查物品归属及历史栈保持不变。

## 4. 校园探索与物品管理（v0.2.0）

### 从校门走到机房

按第 1 节编译后运行游戏，逐行输入以下命令。这条路线不依赖随机事件。

```text
go east
go east
take book
back
back
go south
take camera
take tripod
status
go east
take card
drop book
take card
use card
go east
```

图书馆的书重 4，实验室的相机重 6，两件正好装满背包。此时三脚架留在实验室，办公室的门禁卡也暂时拿不走。丢下书后就能取卡、刷卡、向东进入机房。书留在办公室，返回后可以取回。

### 移动和物品怎样记录

- [Campus](src/cn/edu/whut/sept/zuul/Campus.java) 创建 12 个地点、21 个方向出口和 15 件物品。`map` 从实际出口生成方向表。@ 表示当前位置，+ 表示到过，- 表示未探索，[X] 表示门锁。
- [Player](src/cn/edu/whut/sept/zuul/Player.java) 用栈保存成功移动前的位置，用集合统计不同地点。进入异常实验室时，入口和落点都计入到访集合，栈里只增加体育馆。锁门或方向错误不改变路线。
- [Inventory](src/cn/edu/whut/sept/zuul/Inventory.java) 同时用于地面与背包。物品总重根据现有清单计算。拾取前先检查剩余容量，接收方添加成功后来源才移除物品。`items` 可对照两边的重量。
- 每局只有一块零重量饼干，随机出现在酒吧、宿舍、花园或教室。拾取后执行 `eat cookie`，上限从 10 升至 12。再次食用不会叠加。

### 移动和负重复测

将代码提交 `4076733` 导出到空目录，使用 JDK 21 严格编译并生成含私有成员的 Javadoc。49 个 JUnit 用例和 8 项原版控制台检查全部通过。上面的机房路线也已在命令行实测。

| 本阶段新增测试 | 通过数 | 核对内容 |
|---|---:|---|
| MovementTest、LookTest | 6 | 多步返回、无效移动、反复查看、物品标识 |
| BackpackTest | 4 | 跨房间取放、满载与超重、全部丢弃 |
| CampusTest、AccessTest | 8 | 三种传送落点、地图连通性、门锁和到访标记 |
| CookieTest | 7 | 四种放置位置、零重量拾取、一次性食用 |
| CampusRouteTest | 2 | 走遍 12 个地点、带书取相机 |

本阶段实现 12 个命令。剧情对话、任务、成就、图形界面和存档仍在计划中。

## 5. 消失的实验数据（v0.3.0）

在校门输入 `task`，第一条提示是 `Next: go south`。到实验室后输入 `talk professor` 接受委托。此后随时可以用 `task` 查询当前目标和下一步。想自行探索时，输入 `look` 就能看到在场角色。

### 剧情与物品分开记录

[Quest](src/cn/edu/whut/sept/zuul/Quest.java) 只记录调查阶段。玩家可以提前进入机房或取走备份，但还需向教授和图书管理员确认数据来源。这样不会因为探索顺序不同而重置玩家的背包和门锁。

| 当前阶段 | 推进条件 | 新阶段 |
|---|---|---|
| 未接任务 | 在实验室与教授交谈 | 已接受 |
| 已接受 | 在图书馆与管理员交谈 | 已确认备份 |
| 已确认备份 | 在机房携带 U 盘执行 `use usb` | 已恢复 |
| 已恢复 | 回实验室与教授交谈 | 已完成 |

保安提供路线提示。进入已完成状态时显示一次通关结果，后续仍可探索。集齐相机和三脚架会获得 Photo Partners，探索全部 12 个地点会获得 Campus Guide。两个成就都不是通关条件。

### 迷路或放错物品时

任务提示按目标物品的实际位置更新。拿到备份后，门未开启时提示寻找或使用门禁卡，已经刷卡则不再要求持卡。地图以广度优先搜索寻找下一步，排除锁门和随机传送入口。满载时只建议放下一件较重的非任务物品，不会自动丢弃物品。

### 剧情验证

在提交 `e9a8d28` 的干净副本上通过 62 个 JUnit 用例、8 项原始交互检查和严格 Javadoc 检查。本阶段新增 13 个 JUnit 用例，覆盖角色地点、提前拾取、重复交谈、按提示通关、找回物品与成就。

在 [v0.3.0](https://github.com/Hank-87/world-of-zuul-1-template/tree/v0.3.0) 中回放了当时的 20 条主线命令。实测未用饼干或传送，结算时探索 7/12、负重 2/10。再次与教授交谈没有重复结算，之后仍可走回校门并退出。存档恢复后的验证见第 6 节。

## 6. 中文桌面版与本地存档（v0.4.0）

![实验室中的对话、地图与物品](docs/images/lab.png)

### 运行方法

Windows 版本有两个入口。双击 `Campus.exe` 开始中文图形游戏，双击 `Console.exe` 进入英文命令行。应用目录中的 app 和 runtime 需要随程序保留。使用 JDK 21 从源码构建时，在仓库根目录执行以下 PowerShell 命令。首次构建需要连接 Maven Central 下载 SQLite JDBC 驱动。

```powershell
$folder = ./scripts/package.ps1
& "$folder/Campus.exe"
```

两种启动器分别固定使用图形和命令行模式。在构建产物目录运行 `java -jar app/campus.jar --auto` 则使用设置中选定的首选模式。

### 同一局游戏的两种操作方式

从校门出发，点击黄色按钮可以沿主线前进。点击相邻地点、方向按钮或使用方向键可以自由探索，退格键返回。物品名称可点击查看用途，页码按钮切换清单。进入异常实验室时直接显示落点，同时在日志中记录传送。设置中可以放大文字。

[CampusPanel](src/cn/edu/whut/sept/zuul/CampusPanel.java) 负责绘制地点、地图、任务和物品列表，界面缩放与鼠标坐标使用相同变换。[DesktopModel](src/cn/edu/whut/sept/zuul/DesktopModel.java) 将操作交给 Game.execute，读取快照并显示中文反馈。实际实现沿用 Game 管理状态，SaveStore 在会话层负责存取，未另建第二套游戏规则。

### 三槽进度与偏好设置

手动保存到槽位 1、2 或 3。命令行输入 `save 1` 和 `load 1`。Windows 数据文件默认位于 `%LOCALAPPDATA%/CampusZuul/campus.db`。启动菜单的读档按钮会禁用空槽，覆盖旧档或舍弃未保存进度前会要求确认。没有自动保存。

[SaveStore](src/cn/edu/whut/sept/zuul/SaveStore.java) 在 v0.4.0 使用五张表，后续版本在[建表脚本](docs/save-schema.sql)中增加 campaign 表来区分新旧存档。存档先捕获独立快照，事务内写入并回读比较，失败则回滚。读档先重建新游戏，验证物品、历史、门锁和任务等状态再替换旧会话。桌面端使用 SwingWorker 避免数据库访问阻塞事件线程。

### 图形版和存档验收

- 73 个 JUnit 用例通过，含 11 个新增用例。8 项原始交互、20 步剧情回放和严格 Javadoc 检查通过。
- 在 936 × 700 的离屏面板启用大字号，逐步派发鼠标事件走完主线，确认继续探索后不会重复结算。另一项测试在 1200 × 780 下从命令行进度进入图形面板，开门、恢复数据，再回到控制台交付。
- 用打包后的命令行在实验室接任务并写入第一槽。通过桌面窗口读取，移动至校门并另存第二槽，重新启动命令行确认地点和调查阶段。
- 模拟数据库写入在中途失败，检查旧槽及历史仍可读取。另测缺失物品、空槽、取消覆盖、食用饼干和传送后读档。

## 7. 门禁、档案柜与机房维修（v0.5.0）

原先按黄色按钮可以一路走到结局，地图西侧的几个地点很少用到。这次保留 12 个地点，把铜哨放在体育馆、工具箱放在宿舍、保险丝放在酒吧。玩家到花园和阶梯教室时，还会见到两条停电记录。黄色按钮只给提示，密码由玩家推算并输入。

![机房维修前的背包和材料清单](docs/images/repair.png)

[示例路线](docs/campus.md#主线通关路线)由 20 步增加到 35 步，走过 11 个地点。带齐材料时负重为 7，维修后降至 4。工具箱可以带走，保险丝和网线留在服务器上。

### 维修流程复测

- 80 个 JUnit 测试通过。另用脚本重放文档里的路线，检查结算次数、成就、继续探索和退出。
- 用 Windows 版回放时，命令行先显示没有成就，又把两枚成就追加到退出提示后。将成就合并后再输出，重新打包验证，结算行显示 Good Neighbor 和 Repair Expert。
- 在独立目录用 v0.4.0 接受委托并保存到槽 1。用新版读取后另存到槽 2，旧版仍能读取槽 1。新版通关存入槽 3，重启后读档，与教授对话仍显示任务已完成。旧版无法读取新版写入的槽。

## 8. 场景与地图交互（v0.6.0）

原界面的方向栏和地图都列出了当前出口。去掉方向栏后，移动统一由地图和快捷键触发，「原路返回」放在地图右上角。场景从 740 × 296 扩大到 824 × 528。右侧依次显示地图、当前任务和背包。

![实验室与教授对话](docs/images/dialogue.png)

人物和物品使用与场景相同的缩放比例。鼠标移到物品上时，底部显示用途和重量。点选背包格子不会立即丢弃物品。点击设备和使用背包里的道具都会调用原有命令，维修条件和材料扣除由游戏逻辑统一处理。

![机房中的维修入口和背包](docs/images/server.png)

### 检查方法和结果

- 12 个地点各绘制一幅 400 × 256 的背景。异常实验室在传送过程中短暂显示。关闭动画后直接显示落点，使用返回仍回到体育馆。
- 在 936 × 700 窗口、放大字号下派发鼠标事件完成主线。在 760 × 520 窗口把七件以上物品放到同一地点，检查第二页的操作区域并拾取物品。
- 85 个 JUnit 测试通过，另有 8 项命令行检查和 35 步主线回放。音频测试检查生成的采样与休止段，未做扬声器听感验收。
- 在临时数据库中，用 v0.5.0 命令行版在实验室接任务并保存到槽 1。用 v0.6.0 打包的程序库启动 Swing 窗口，读档并通过地图回到校门，另存到槽 2。新版命令行读回后位置和任务正确。新版通关保存到槽 3 后，旧版也能读出通关状态。

## 9. 演出、环境声与自动行走（v0.7.0）

![开场收到教授的消息](docs/images/opening.png)

新局收到教授的消息，首次通关时能看到实验曲线恢复。每段演出有三个镜头，可以逐段继续或直接跳过。演出只读取任务状态，读取存档不会重播开场。

[角色与交谈画面](docs/images/student.png)中，点击人物后先走到对方旁边，再执行交谈命令。角色位置和动作只在图形界面保留。行走期间不接受第二次操作，到达时先清空待执行命令，防止下一帧重复领取物品。

环境声和操作音默认开启，原来的声音偏好继续有效。环境声根据镜头地点切换。花园使用风声和鸟鸣，体育馆使用带回声的落地声，机房使用低频风扇声。

### 验证结果

- 89 项单元测试通过。检查了演出的自动结束、手动跳过、镜头与声音同步、行走期间重复点击和到达后的物品归属。环境声验证了采样长度、非静音、循环首尾和地点差异，未进行扬声器听感测试。
- 用 v0.6.0 在实验室接任务并保存。用新版打包的程序库启动图形窗口，读档后点击地图返回校门并另存。命令行读回后位置和任务正确。v0.6.0 也能读取新版的通关存档。

## 10. 步速与地图探索（v0.7.1）

试玩时发现人物走得太快，开局也能直接看到完整路线。现在步速和步频一起降低 20%，走 400 像素由 540 毫秒调整到 675 毫秒。最长的一次移动约为 988 毫秒。

![校门出发时的地图](docs/images/discovery.png)

地图根据到访记录绘制。首次进入校门只显示三个未知出口，走到新地点后再显示名称和下一段路。命令行采用相同规则。沿用已有存档字段，回退和读档都能保留已探索的路线。

92 项单元测试通过。用 v0.7.0 保存实验室进度，新版图形窗口读档后回到校门并另存，命令行读回的地图只列出校门和实验室。35 步通关路线仍然有效。

## 11. 场景细节与服务器维修（v0.8.0）

校门增加了停车架、公告栏和岗亭招牌。花园喷泉往后移动，给角色让出走道。体育馆的记分牌和长椅、实验室的测量仪、图书馆的阅读灯等陈设按地点分别绘制。门禁灯、档案柜和显示器根据当前进度更新，读档后也能恢复对应的画面。

![体育馆记分牌和场边长椅](docs/images/gym8.png)

### 从接线到数据恢复

[维修面板](docs/campus.md#服务器维修小游戏)用四个方向表示每块接线片的两个端口。从左上角追踪信号时，只有相邻端口朝向相对才能继续。检查边界时要避免最右一列错误地接到下一行第一列。最初所有需要旋转的格子都只需点击一次，调整初始朝向后，玩家需要根据通电的线路查找断点。

接线板在图形界面中暂存。自检成功后由游戏引擎再次检查材料并执行原来的维修命令，命令行和图形界面共用同一份维修结果。数据恢复后，实验室和机房的屏幕会重新显示读数。

![恢复数据后的机房](docs/images/online.png)

### 验收

- 96 项 JUnit 测试通过，包括缺少材料、错误接线、提前自检、重置、取消、关闭动效和重复提交。另通过 8 项命令行检查和 35 步命令行主线回放。
- 在独立数据库中用 v0.7.1 保存维修前的机房进度。新版 Swing 窗口读取后完成接线和自检，另存后用命令行核对负重从 7 降为 4，工具箱仍在背包。恢复数据并返回实验室通关，旧版可以读取通关存档。

## 12. 交付验收与个人软件过程

### 回归检查

从个人 Fork 的干净副本构建，使用 JDK 21 和 PowerShell 7。执行 `./scripts/verify.ps1` 检查私有成员在内的 Javadoc、严格编译、JUnit、控制台和主线回放。Windows 构建见第 6 节。完整测试位于[测试目录](test/cn/edu/whut/sept/zuul)。

| 测试组 | 通过用例 | 主要验证内容 |
|---|---:|---|
| 命令与控制台 | 19 | 分派顺序、重复注册、非法参数、退出和输入结束 |
| 房间与地图 | 17 | 移动、历史栈、随机落点、门锁和未知出口 |
| 物品与负重 | 14 | 描述、取放、恰好满载、超重和饼干 |
| 调查与成就 | 21 | 对话、线索、开柜、维修、结算和四成就读档 |
| 快照与数据库 | 9 | 旧档迁移、非法状态、覆盖取消和事务回滚 |
| 桌面与视听 | 17 | 鼠标和键盘、场景绘制、声音采样、窗口缩放 |
| 合计 | 97 | 参数化测试按实际运行的用例计数 |

8 项原版控制台检查、35 步命令行通关回放和 Windows 打包程序读写存档另行验证，不计入 97 项。命令行的维修用一条命令完成，桌面版需要实际接线。桌面版完整路线由鼠标事件测试覆盖。声音测试验证采样，无法替代对不同设备音量和听感的判断。

常规通关访问 11 个地点、获得两项成就。为检查通关后继续探索与存档的组合情况，[完整路线测试](test/cn/edu/whut/sept/zuul/AchievementTest.java)先吃饼干并同时携带两件摄影器材，再经传送入口返回体育馆。完成任务后保存到第三槽，重新加载，确认 12 个地点与四项成就全部保留，再次对话不会重复结算。

### 过程记录与问题复测

模板起点为 `9c68839`。从原版到 v0.8.0 的开发范围内共有 62 次提交，可用 `git rev-list --count 9c68839..v0.8.0` 复核。交付阶段的回归和报告修订另记在 [#14](https://github.com/Hank-87/world-of-zuul-1-template/issues/14) 和 [#8](https://github.com/Hank-87/world-of-zuul-1-template/issues/8)。各阶段通过功能分支分别推送，保留重构、测试和修复记录。

| 发现的问题 | 修改 | 复测依据 |
|---|---|---|
| 新命令需要同时维护名称表和条件分支 | [注册表分派](https://github.com/Hank-87/world-of-zuul-1-template/commit/59a1c94) | 注册测试与原版交互回放 |
| 结算显示无成就，末尾却出现两个成就名 | [汇总后统一输出](https://github.com/Hank-87/world-of-zuul-1-template/commit/1c09bae) | 主线脚本断言结算行并检查只结算一次 |
| 进入游戏即可看到整张地图 | [按到访集合展开出口](https://github.com/Hank-87/world-of-zuul-1-template/commit/aa5ffa6) | 校门只显示三个未知出口，返回和读档后仍保留已发现地点 |
| 回放使用固定输出目录，可能混入旧编译文件 | [隔离主线编译目录](https://github.com/Hank-87/world-of-zuul-1-template/commit/575b6a7) | 从干净仓库运行同一套脚本 |
| 本地测试通过，但远程规范检查发现测试代码和文档格式问题 | [修改导入、注释、行宽和标题层级](https://github.com/Hank-87/world-of-zuul-1-template/commit/e0f8a27) | 对照 GitHub 的 Java 回归与模板检查两组结果 |

这次回归暴露了两种容易漏掉的问题。只检查是否通关，无法发现结算行互相矛盾。只在本地运行 JUnit，也无法发现模板的格式要求。后续修改命令或界面时，应同时检查操作反馈、实际状态和读档后的状态，再核对远程检查结果。
