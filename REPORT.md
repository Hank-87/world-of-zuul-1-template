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
    L -->|east| A[教务办公室]
    A -->|west| L
```

12 月 23 日实测从校门依次执行八次 `go`，方向为 `west → east → east → west → south → east → west → north`。依次到达酒吧、校门、教室、校门、实验室、办公室、实验室和校门，覆盖全部八个出口。

## 3. 后续任务

- [x] 描述六个类的职责和关系，绘制原版 UML。
- [ ] 按 Javadoc 规范标注源码，单独提交并验证远程版本。
- [ ] 分析 `Game.processCommand` 的分支结构，设计并验证新的命令分派方式。
- [ ] 确定约三项功能扩充，逐项记录设计、实现及单元测试结果。
- [ ] 从干净副本复测，核对报告和最终提交。
