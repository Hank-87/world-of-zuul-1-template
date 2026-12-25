# 校园探险的实现结构

[游戏操作和验收路线](campus.md) · [原版类图与实践报告](../REPORT.md) · [最初设计稿](https://github.com/Hank-87/world-of-zuul-1-template/blob/v0.1.1/docs/design.md)

## 两种界面如何共用一局游戏

```mermaid
classDiagram
    Main ..> Game
    Main ..> SwingUI
    Game ..> ConsoleUI : play
    ConsoleUI --> Game
    ConsoleUI ..> Parser
    SwingUI --> CampusPanel
    CampusPanel --> DesktopModel
    CampusPanel ..> RepairBoard
    CampusPanel --> Student
    DesktopModel --> Game
    DesktopModel ..> Parser
    Parser ..> Command
    Game --> CommandRegistry
    CommandRegistry --> CommandHandler
    CommandHandler ..> CommandResult
    Game --> Player
    Game --> Campus
    Game --> Quest
    Campus --> "12" Room
    Player --> Room : current
    Room --> Inventory : floor
    Player --> Inventory : bag
    Inventory --> "*" Item
    Game ..> GameSnapshot
    ConsoleUI --> SaveStore
    SwingUI --> SaveStore
    SaveStore ..> GameSnapshot
```

原设计计划让游戏依赖存档接口。实现时将存取放在会话层，图形和命令行界面都能在覆盖前询问玩家。游戏逻辑无需等待数据库或弹窗。

以办公室刷卡为例，命令行解析 `use card`，图形界面把点击操作转换为同一条命令。`Game.execute` 通过 `CommandRegistry` 查到处理器，随后由 `Campus` 检查位置和门禁卡。命令行显示结果文本，图形界面读取更新后的快照并改变门禁灯颜色。

## 哪些状态需要保留

| 数据 | 负责维护 | 恢复方式 |
|---|---|---|
| 所在房间、返回路线、到访集合 | Player | 按保存顺序重建历史栈。传送入口只记到访，返回时回到体育馆 |
| 物品、门锁与设施 | Campus、Room、Inventory | 每件物品只有一个归属。已安装的网线和保险丝不再出现在背包 |
| 调查阶段 | Quest | 接受、定位、恢复和确认依次推进。提前开门不会跳过对话 |
| 摄影、探索、归还铜哨、维修成就 | Player、GameSnapshot | 保存摄影标记，其余三项由到访和物品归属推导 |
| 走路动画、输入中的密码、临时接线 | CampusPanel、Student、RepairBoard | 不保存。角色抵达后才提交操作，接线自检成功后才扣除材料 |

图形版通过统一的画面坐标定位按钮和鼠标。移动和维修等待完成时，普通操作暂时停用。存档通过 SwingWorker 在后台读写，成功后再替换当前会话。

## SQLite 存档

[建表脚本](save-schema.sql)随程序打包。每个连接启用外键。写入同一槽的进度、物品、历史与到访记录使用一个事务，失败就回滚。加载先构造快照并校验物品归属、容量和任务状态，校验失败时保留原会话。

| 表 | 内容 |
|---|---|
| save_slots | 三个槽位的时间、姓名、房间、容量、任务、门锁与摄影标记 |
| item_locations | 每槽 18 件物品，包含已吃掉的饼干、保管中的道具和已安装的零件 |
| history | 按位置连续编号的返回路线 |
| visited | 已访问房间，供地图和成就共用 |
| campaign | 区分 15 件物品的早期存档与扩充后的进度。读取旧槽时补齐物品，另存后才写入新格式 |
| settings | 独立保存字号、首选界面、动效与声音偏好 |

## 复测

在仓库根目录运行 `./scripts/verify.ps1`。重点检查 [命令分派](../test/cn/edu/whut/sept/zuul/CommandRegistryTest.java)、[存档回滚](../test/cn/edu/whut/sept/zuul/SaveStoreTest.java)、[接线板](../test/cn/edu/whut/sept/zuul/RepairBoardTest.java) 和 [跨界面操作](../test/cn/edu/whut/sept/zuul/PanelTest.java)。
