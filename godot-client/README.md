# CCG4J Godot 客户端（对战场景）

用 Godot 4.3 写的独立客户端，直接连现有的 Spring Boot 服务端，服务端不需要额外部署。

## 运行

1. 安装 [Godot 4.3](https://godotengine.org/download)（标准版即可，不需要 .NET 版）。
2. 用 Godot 打开本目录（`godot-client/project.godot`），按 F5 运行。
3. 登录界面填服务器地址（本地服务端默认端口是 80，即 `http://localhost`），用网页版的账号登录，或点“游客进入”。
4. 菜单里选：
   - **练习对战（AI）**：和 AI 打，不需要签证，不计天梯积分（服务端 `joinRoom::practice`）；
   - **天梯匹配（真人）**：和网页版玩家互通，结算天梯积分；
   - **选择预设卡组**：切换服务端的预设卡组。

## 操作

| 操作 | 方式 |
| --- | --- |
| 出牌 | 把手牌拖到战场；或单击选中、再单击一次 |
| 攻击 | 从可攻击的随从（绿光；黄绿光为突进）拖出箭头到目标；或单击随从、再单击目标 |
| 选目标 | 需要目标时，可选的卡/主战者会发红光，点击选择 |
| 主战者技能 | 头像右边的技能按钮（PP 不足时变灰） |
| 结束回合 | 右侧圆形按钮，或空格键；没有可做的事时按钮会呼吸提示 |
| 取消 | 右键、Esc，或点按钮上的“取消” |
| 查看卡牌 | 鼠标悬停，左侧显示放大卡面和关键词说明 |

## 结构

```
scripts/net.gd          网络层（自动加载为 Net）：HTTP 登录拿会话 Cookie，WebSocket 收发指令
scripts/main.gd         根节点：背景 + 登录/菜单/对战三个界面（常驻，只切换显示，避免丢消息）
scripts/login.gd        登录界面
scripts/menu.gd         菜单：练习 / 天梯 / 预设卡组 / 匹配等待
scripts/battle.gd       对战界面：按服务端推送的整张棋盘做新旧对比，播放入场、攻击、受伤、破坏动画
scripts/card_view.gd    卡牌显示（完整版 / 战场紧凑版 / 卡背）
scripts/leader_view.gd  主战者面板
scripts/ui.gd           配色、字体、样式
scripts/autoplay.gd     自动对战测试脚本
shaders/                背景星云、程序化卡面插画、金卡流光、主战者光环、指向箭头
```

服务端暂时没有卡图，卡面插画是按卡名生成的程序化纹理（`shaders/card_art.gdshader`）。
以后有卡图时，在 `card_view.gd` 里把 `_art` 换成 `TextureRect` 即可。

## 协议速查

服务端推送 `{"channel": ..., "data": ...}`，客户端发送纯文本指令，序号从 1 开始：

- `joinRoom::practice` / `joinRoom::normal`、`leave`（离开或投降）、`deck`、`usedeck::<卡组名>`
- `swap::1 3`、`play::<手牌序号>`、`play::<pref> <目标id> [<目标id2>]`
- `attack::<我方随从序号> <敌方随从序号或 0=主战者>`、`skill`、`skill::<目标id>`、`discover::<序号>`、`end`

主要频道：`swap`、`swapOver`、`battleInfo`、`yourTurn`、`enemyTurn`、`target`、`skill`、`discover`、`msg`、`warn`、`alert`。

## 自动对战测试

```bash
godot --path godot-client -- --autoplay --server=http://localhost --user=bot1 --mode=practice --games=2 --shots=/tmp/shots
```

不带 `--pass` 时以游客身份进入；`--shots` 会在关键时刻截图；退出码 0 表示全部对局正常结束，2 表示超时，3 表示连接被服务端断开（例如数据库不可用）。
