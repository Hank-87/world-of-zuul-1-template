# 消失的实验数据 · 玩法规格

v0.5.0 可以用鼠标完成整条主线。黄色的「任务提示」和命令行的 `task` 只显示线索，移动、拿取和解谜都由玩家操作。

## 一次完整调查

教授发现演示用的实验数据消失了。去实验室接受委托，再向图书管理员打听备份。调查过程中可以先找材料，也可以先解决门禁。

| 目标 | 操作 | 结果 |
|---|---|---|
| 确认备份 | 在实验室执行 `talk professor`，再到图书馆 `talk librarian` | 得知档案室存有备份 |
| 换取门禁卡 | 在体育馆拾取铜哨，到校门 `talk guard` | 用铜哨换同重的卡，满载也能交换 |
| 开柜 | 到过阶梯教室和花园，在档案室输入 `open HHMM` | 用两条记录推算停电时间，按 24 小时制输入。成功后可拾取 U 盘，输错可重试 |
| 解锁机房 | 在办公室持卡执行 `use card` | 门禁永久解锁，卡仍在包中 |
| 维修服务器 | 带着工具箱、保险丝和网线，在机房执行 `use toolkit` | 安装保险丝和网线，保留工具箱。缺材料时背包不变 |
| 恢复数据 | 已确认备份且完成维修，在机房持盘执行 `use usb` | 数据恢复，回实验室找教授 |
| 确认结果 | 再次 `talk professor` | 首次显示通关和探索统计，之后可继续探索 |

新版能读取 v0.4.0 的存档。想保留旧版进度，请另存到空槽。旧版无法读取新版写入的槽。

## 地图与初始物品

每行是一个房间，出口栏使用英文标识，横杠表示不可走。物品后的数字为重量单位。初版八条有向出口全部保留。

| 标识 | 地点 | 北 | 东 | 南 | 西 | 固定物品 |
|---|---|---|---|---|---|---|
| outside | 校门 | — | theater | lab | pub | card 1（保安保管） |
| theater | 阶梯教室 | — | library | — | outside | chalk 1 |
| pub | 校园酒吧 | — | outside | garden | — | mug 2、fuse 1 |
| lab | 计算机实验室 | outside | office | — | — | camera 6、tripod 6 |
| office | 计算机管理办公室 | — | server | — | lab | folder 2 |
| library | 图书馆 | archive | — | — | theater | book 4 |
| archive | 档案室 | — | — | library | — | usb 1（柜内）、letter 1 |
| server | 机房 | — | — | — | office | cable 2 |
| garden | 花园 | pub | — | gym | dorm | leaf 1 |
| dorm | 宿舍 | — | garden | — | — | lamp 3、pen 1、toolkit 2 |
| gym | 体育馆 | garden | portal | — | — | ball 3、whistle 1 |
| portal | 异常实验室 | — | — | — | — | — |

- 进入异常实验室时先记录到访，再随机落到校门、教室或花园之一。一次移动只把体育馆压入历史栈，`back` 直接回到体育馆。玩家不能在传送中输入命令或存档。三个落点均可步行返回校门。
- 普通移动仅在成功时压栈。回退只弹栈。空栈、锁门、错误方向和查看操作不改历史。地图标记已访问房间、当前位置和门锁。
- 新局在酒吧、宿舍、花园或教室随机放置唯一的 `cookie`，重量为 0。17 件固定物品加饼干共 18 件。物品标识在一局内唯一，`look` 列出描述和重量，界面同步显示。测试使用可指定的随机源。
- 初始上限 10。携带饼干时 `eat cookie` 消耗它，上限变为 12。物品数量不设上限。转移前验证归属和重量，失败时双方集合不变。只有饼干可消耗。
- 到访全部 12 个地点解锁「校园向导」。首次同时携带相机和三脚架解锁「摄影搭档」。归还铜哨获得「拾金不昧」，修复服务器获得「维修能手」。

## 输入规则

| 用途 | 命令 | 操作约束 |
|---|---|---|
| 探索 | `go 方向`、`back`、`look`、`map` | 方向使用 north、east、south、west |
| 物品 | `take 标识`、`drop 标识`、`drop all`、`items`、`use 标识`、`eat cookie` | items 同时列出地面与背包各自的明细和总重。all 为保留字 |
| 任务 | `talk 角色`、`task`、`status`、`open HHMM` | 角色必须在场。status 显示姓名、位置、负重、成就 |
| 会话 | `save 槽号`、`load 槽号`、`help`、`quit` | 槽号 1 至 3。覆盖和放弃未存进度前确认，取消不修改状态 |

共 17 个命令名，其中 save、load 由会话层处理。保留原版英文提示和帮助中的前三个命令顺序。缺参、额外参数或未知标识均给出用法，不改变状态。新局默认姓名为 Player，可在开始界面或启动参数中指定。命令行启动后直接进入校门，保持原有自动检查输入有效。

## 主线通关路线

<details>
<summary>展开 35 步示例路线（包含密码）</summary>

从空背包开始，不依赖饼干或传送。进入机房前负重为 5。第二次与教授交谈时完成任务。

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

</details>

| 场景 | 操作与判定 |
|---|---|
| 空房与多物品 | 校门连续 look 两次仍为空，向南后能看到两件各重 6 的器材 |
| 回退边界 | 从校门向南、东、北，北行失败。三次 back 分别到实验室、校门、提示无历史 |
| 锁门与传送 | 未开门不能进机房，back 仍能回实验室。逐一指定三个传送落点，均可一次回退到体育馆 |
| 满载与超重 | 带书进实验室取相机恰好为 10，再取三脚架失败，地面总重仍为 6 |
| 饼干与取放 | 空包吃饼干失败。拾取并吃掉后上限 12，重复无效。取两件器材后单独丢下相机，再 drop all，地面 12，背包 0 |
| 防止跳关 | 提前开门，未确认备份时使用 U 盘无效。补齐对话后可继续，重复恢复和读档不重复结算 |
| 探索进度 | 传送房和落点都计入到访集合。反复进入同一处不会增加地点数 |
