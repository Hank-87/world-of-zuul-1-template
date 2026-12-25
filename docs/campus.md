# 消失的实验数据 · 玩法规格

v0.4.0 可用命令为 go、back、look、map、take、drop、items、use、eat、talk、task、status、save、load、help 和 quit。输入 task 后照着 Next 后面的命令操作即可继续调查。中文图形版直接点击黄色按钮执行提示。

## 一次完整调查

实验演示前，实验室终端上的数据消失了。教授告诉玩家，图书馆还留着一份离线备份。玩家可以先探索，再根据任务提示补齐线索。找到备份后需要进入机房恢复数据，最后回实验室向教授确认结果。

| 阶段 | 触发条件 | 状态变化与下一条提示 |
|---|---|---|
| 接受调查 | 在实验室执行 `talk professor` | 记录已接任务，提示去图书馆。此前找到的物品继续有效 |
| 确认备份 | 接任务后在图书馆执行 `talk librarian` | 得知档案室的 U 盘标识为 usb，提示在办公室领卡 |
| 解锁机房 | 在办公室持卡执行 `use card` | 门禁永久解锁，卡仍在包中。未解锁时向东移动失败 |
| 恢复数据 | 已确认备份，在机房持盘执行 `use usb` | 记录已恢复，提示返回实验室。缺少任一条件时提示具体原因 |
| 确认结果 | 已恢复后再次 `talk professor` | 首次显示通关和探索统计，之后可继续探索，不重复结算 |

解锁与调查进度分开存储。提前开门不跳过对话。校门的 `talk guard` 提供路线提示。任何阶段均可用 `task` 查看下一步。重复对话不重置进度。丢下关键物品后，任务栏提示其所在房间。

## 地图与初始物品

每行是一个房间，出口栏使用英文标识，横杠表示不可走。物品后的数字为重量单位。初版八条有向出口全部保留。

| 标识 | 地点 | 北 | 东 | 南 | 西 | 固定物品 |
|---|---|---|---|---|---|---|
| outside | 校门 | — | theater | lab | pub | — |
| theater | 阶梯教室 | — | library | — | outside | chalk 1 |
| pub | 校园酒吧 | — | outside | garden | — | mug 2 |
| lab | 计算机实验室 | outside | office | — | — | camera 6、tripod 6 |
| office | 计算机管理办公室 | — | server | — | lab | card 1、folder 2 |
| library | 图书馆 | archive | — | — | theater | book 4 |
| archive | 档案室 | — | — | library | — | usb 1、letter 1 |
| server | 机房 | — | — | — | office | cable 2 |
| garden | 花园 | pub | — | gym | dorm | leaf 1 |
| dorm | 宿舍 | — | garden | — | — | lamp 3、pen 1 |
| gym | 体育馆 | garden | portal | — | — | ball 3 |
| portal | 异常实验室 | — | — | — | — | — |

- 进入异常实验室时先记录到访，再随机落到校门、教室或花园之一。一次移动只把体育馆压入历史栈，`back` 直接回到体育馆。玩家不能在传送中输入命令或存档。三个落点均可步行返回校门。
- 普通移动仅在成功时压栈。回退只弹栈。空栈、锁门、错误方向和查看操作不改历史。地图标记已访问房间、当前位置和门锁。
- 新局在酒吧、宿舍、花园或教室随机放置唯一的 `cookie`，重量为 0。14 件固定物品加饼干共 15 件。物品标识在一局内唯一，`look` 列出描述和重量，界面同步显示。测试使用可指定的随机源。
- 初始上限 10。携带饼干时 `eat cookie` 消耗它，上限变为 12。物品数量不设上限。转移前验证归属和重量，失败时双方集合不变。只有饼干可消耗。
- 到访全部 12 个地点解锁「校园向导」。首次同时携带相机和三脚架解锁「摄影搭档」。两项均独立于通关，读档后不重复提示。

## 输入规则

| 用途 | 命令 | 操作约束 |
|---|---|---|
| 探索 | `go 方向`、`back`、`look`、`map` | 方向使用 north、east、south、west |
| 物品 | `take 标识`、`drop 标识`、`drop all`、`items`、`use 标识`、`eat cookie` | items 同时列出地面与背包各自的明细和总重。all 为保留字 |
| 任务 | `talk 角色`、`task`、`status` | 角色必须在场。status 显示姓名、位置、负重、成就 |
| 会话 | `save 槽号`、`load 槽号`、`help`、`quit` | 槽号 1 至 3。覆盖和放弃未存进度前确认，取消不修改状态 |

共 16 个命令名，其中 save、load 由会话层处理。保留原版英文提示和帮助中的前三个命令顺序。缺参、额外参数或未知标识均给出用法，不改变状态。新局默认姓名为 Player，可在开始界面或启动参数中指定。命令行启动后直接进入校门，保持原有自动检查输入有效。

## 主线通关路线

**主线**。从空背包开始，不依赖饼干或传送。进入机房前负重为 2。第二次与教授交谈时完成任务。

<!-- main-route -->
```text
go south
talk professor
back
talk guard
go west
take fuse
go south
go west
take toolkit
back
go south
take whistle
back
back
back
talk guard
go east
go east
talk librarian
go north
open 1842
take usb
back
back
back
go south
go east
use card
go east
take cable
use toolkit
use usb
back
back
talk professor
```

| 场景 | 操作与判定 |
|---|---|
| 空房与多物品 | 校门连续 look 两次仍为空，向南后能看到两件各重 6 的器材 |
| 回退边界 | 从校门向南、东、北，北行失败。三次 back 分别到实验室、校门、提示无历史 |
| 锁门与传送 | 未开门不能进机房，back 仍能回实验室。逐一指定三个传送落点，均可一次回退到体育馆 |
| 满载与超重 | 带书进实验室取相机恰好为 10，再取三脚架失败，地面总重仍为 6 |
| 饼干与取放 | 空包吃饼干失败。拾取并吃掉后上限 12，重复无效。取两件器材后单独丢下相机，再 drop all，地面 12，背包 0 |
| 防止跳关 | 提前开门，未确认备份时使用 U 盘无效。补齐对话后可继续，重复恢复和读档不重复结算 |
| 探索进度 | 传送房和落点都计入到访集合。反复进入同一处不会增加地点数 |
