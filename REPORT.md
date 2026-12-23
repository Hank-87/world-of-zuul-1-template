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

## 2. 后续任务

- [ ] 描述六个类的职责和关系，绘制原版 UML。
- [ ] 按 Javadoc 规范标注源码，单独提交并验证远程版本。
- [ ] 分析 `Game.processCommand` 的分支结构，设计并验证新的命令分派方式。
- [ ] 确定约三项功能扩充，逐项记录设计、实现及单元测试结果。
- [ ] 从干净副本复测，核对报告和最终提交。
