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

## 3. 消失的实验数据

12 月 23 日第二次需求评审后，主线从搬运摄影器材调整为恢复实验数据。取回相机和三脚架改为可选成就，负重机制仍有独立的验证场景。第一次方案保留在 [v0.1.0](https://github.com/Hank-87/world-of-zuul-1-template/blob/v0.1.0/REPORT.md)。

[校园地图、物品表和通关步骤](docs/campus.md)定义了 12 个地点、15 件物品和 16 个命令。下列功能均处于设计阶段。第 1、2 节只描述原版。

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

计划保留 `Command` 作为输入数据，改用一张按注册顺序遍历的 `LinkedHashMap<String, CommandHandler>`。注册表由每局游戏创建，`Parser` 和帮助命令共享其命令名。分派时按名称查找处理器，处理器返回反馈、退出标志和确认请求。重复注册应立即报错。新增命令只需实现处理方法并注册一次。

验证方法是在测试中注册一个计数命令，检查帮助只列出一次、调用一次后计数为 1，未知命令不改变计数。原有 `go`、`quit`、`help` 保持顺序和行为，继续运行第 1 节的检查。

[详细设计](docs/design.md)包含目标类图、Swing 操作草图、SQLite 存档规则和设计期验证结果。另见[建表草案](docs/save-schema.sql)。

### 编码规范与时间估算

沿用现有包名和四空格缩进。类名用大驼峰，字段与方法用小驼峰，常量用大写下划线。Javadoc 说明参数、返回值、空值含义和状态变化。单元测试分别断言输出和实际状态，失败路径检查物品归属及历史栈保持不变。

| 计划日期 | 内容 | 估算 |
|---|---|---|
| 12 月 23 日 | 初始化、原版分析、需求与详细设计 | 4 小时 |
| 12 月 24 日 | 标注与命令重构、地图、传送、玩家及物品测试 | 7 小时 |
| 12 月 25 日 | 剧情、SQLite、Swing 和跨界面测试 | 9 小时 |
| 12 月 26 日 | 自动化回归、修复、报告及验收 | 6 小时 |

新增图形界面、存档与剧情后，原计划 16 小时修订为 26 小时。个人实际投入与暂停时间另行记录。

## 4. 后续任务

- [x] 描述六个类的职责和关系，绘制原版 UML。
- [ ] 按 Javadoc 规范标注源码，单独提交并验证远程版本。
- [x] 分析命令分派问题，确定增强版功能及验收场景。
- [ ] 实现并验证新的命令分派方式。
- [ ] 逐项记录各项扩充的实现及单元测试结果。
- [ ] 从干净副本复测，核对报告和最终提交。
