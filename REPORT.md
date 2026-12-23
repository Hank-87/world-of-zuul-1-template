# World of Zuul 实践报告

## 1. 原版运行检查

2026 年 12 月 23 日，使用 JDK 21.0.10 在 Windows 上编译并运行[原始版本](https://github.com/Hank-87/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23)。入口为 `cn.edu.whut.sept.zuul.Main`。启动时玩家位于大学校门外，可以向东、向南或向西移动。

在仓库根目录打开 PowerShell，将 `JAVA_HOME` 指向 JDK 后运行以下命令。也可在第一条命令后加 `-JdkHome 'JDK安装目录'` 指定路径。

```powershell
./scripts/smoke.ps1
& "$env:JAVA_HOME/bin/java.exe" -cp out/smoke cn.edu.whut.sept.zuul.Main
```

第一条命令编译源码并自动检查交互结果，第二条命令启动游戏供手动操作。编译产物放在 Git 已忽略的 `out/smoke` 下。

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

这组检查覆盖控制台交互。后续修改命令分派时需重跑，并针对新增功能单独编写单元测试。

## 2. 原始工程结构

以下分析对应原版 `9c68839`。六个类均位于 [cn.edu.whut.sept.zuul](src/cn/edu/whut/sept/zuul) 包中。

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

12 月 23 日实测从校门依次执行八次 `go`，方向为 `west → east → east → west → south → east → west → north`。依次到达酒吧、校门、教室、校门、实验室、办公室、实验室和校门，覆盖全部八个出口。

## 3. 玩法与设计方案

保留原来的五个房间和英文命令。玩家要从实验室取回相机和三脚架，把它们带回校门交给摄影社。两件器材合计重 12，初始负重上限为 10。玩家可以分两趟搬运，也可以先在校园寻找魔法饼干，一次带回两件器材。

当校门地面同时有 `camera` 和 `tripod` 时提示任务完成一次，玩家仍能继续探索或输入 `quit` 退出。以下规则和数值为开发计划，尚未实现。

### 命令分派

原版在 `CommandWords.validCommands` 维护命令名，同时在 `Game.processCommand` 逐一比较字符串。如果只在数组加入 `look`，帮助会列出它，解析器也会接受它，但游戏不会执行任何操作。

计划保留 `Command` 作为输入数据，改用一张按注册顺序遍历的 `LinkedHashMap<String, CommandHandler>`。注册表由每局游戏创建，`Parser` 和帮助命令共享其命令名。分派时按名称查找处理器，处理器返回是否退出。重复注册应立即报错。新增命令只需实现处理方法并注册一次。

验证方法是在测试中注册一个计数命令，检查帮助只列出一次、调用一次后计数为 1，未知命令不改变计数。原有 `go`、`quit`、`help` 保持顺序和行为，继续运行第 1 节的检查。

### 状态归属

| 类 | 计划职责 | 必须保持的条件 |
|---|---|---|
| Game | 初始化房间、器材、任务和命令，判断交付条件 | 每局任务完成提示最多出现一次 |
| Player | 保存姓名、当前位置、历史栈、背包和负重上限 | 当前位置只由玩家保存；只有成功前进才将旧位置压栈 |
| Room | 保留出口表，新增按物品标识查询的地面物品集合 | 查看描述不改变物品或玩家状态 |
| Item | 保存唯一英文标识、描述和非负整数重量 | 同一物品只能属于一个房间或背包，消耗后移除 |

拾取前先验证物品存在且剩余容量足够，再改变归属。总重从集合计算，避免取放时漏改计数。物品标识使用单词，保留原版双词输入格式，`all` 专用于批量丢弃。

### 三项扩充的验收用例

下表各行独立开始。默认相机重 6、三脚架重 6，均放在实验室。每局从校门以外的四个房间中随机选择一处放置一块重量为 0 的饼干。测试可指定饼干位置，避免依赖随机结果。

| 任务 | 前置条件与输入 | 预期结果 |
|---|---|---|
| [房间物品 #5](https://github.com/Hank-87/world-of-zuul-1-template/issues/5) | 在校门执行两次 `look` | 显示描述、出口、无物品，位置和历史不变 |
| #5 | 饼干在酒吧，执行 `go south`、`look` | 列出两件器材、各自描述和重量，查看不会拾取 |
| [多步返回 #6](https://github.com/Hank-87/world-of-zuul-1-template/issues/6) | `go south`、`go east`、`go north`，再连续三次 `back` | 北行失败；依次回到实验室、校门，最后提示无历史 |
| #6 | `go east`、`back`、`go west`、`back` | 最终在校门，不会跳回之前的教室 |
| [负重与取放 #7](https://github.com/Hank-87/world-of-zuul-1-template/issues/7) | 测试背包已有重量为 4 的物品，饼干在酒吧，在实验室执行 `take camera`、`take tripod`、`items` | 恰好 10 时允许拾取；第二次拒绝，背包重 10，地面重 6 |
| #7 | 空背包执行 `drop all`、`take missing`、`eat cookie` | 分别提示空背包、物品不存在、没有饼干，容量保持 10 |
| #7 | 拾取饼干后执行两次 `eat cookie` | 第一次消耗饼干，上限升至 12，第二次无效 |
| #7 | 上限为 12，携带两件器材回校门，执行 `drop camera`、`drop all`、`items` | 第一件落地时未完成；第二件落地后提示一次，地面重 12，背包重 0 |

**不依赖随机物品的完整路线**：从校门依次执行以下命令，验证第二次返回时历史栈仍然有效，玩家不用找到饼干也能完成任务。

```text
go south
take camera
back
drop camera
go south
take tripod
back
drop tripod
items
quit
```

### 编码规范与时间估算

沿用现有包名和四空格缩进。类名用大驼峰，字段与方法用小驼峰，常量用大写下划线。Javadoc 说明参数、返回值、空值含义和状态变化。单元测试分别断言输出和实际状态，失败路径检查物品归属及历史栈保持不变。

| 计划日期 | 工作内容 | 预计用时 |
|---|---|---:|
| 12 月 23 日 | 初始化、原版分析与需求设计 | 180 分钟 |
| 12 月 24 日 | Javadoc 90 分钟，分派重构与回归 150 分钟 | 240 分钟 |
| 12 月 25 日 | 房间物品 60 分钟，回退 60 分钟，背包和交付 180 分钟，含分项测试 | 300 分钟 |
| 12 月 26 日 | 综合测试和修复 120 分钟，报告与交付 120 分钟 | 240 分钟 |

以上合计 16 小时为计划值。个人实际投入、暂停时间及缺陷处理时间按工作记录另计。

## 4. 后续任务

- [x] 描述六个类的职责和关系，绘制原版 UML。
- [ ] 按 Javadoc 规范标注源码，单独提交并验证远程版本。
- [x] 分析命令分派问题，确定三项扩充和验收场景。
- [ ] 实现并验证新的命令分派方式。
- [ ] 逐项记录三项扩充的实现及单元测试结果。
- [ ] 从干净副本复测，核对报告和最终提交。
