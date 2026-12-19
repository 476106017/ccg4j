class_name MenuScreen
extends Control
## 主菜单：选择对战模式、切换预设卡组、匹配等待。

signal logout

var last_mode := "practice"
var name_label: Label
var deck_label: Label
var deck_overlay: ColorRect
var deck_list: VBoxContainer
var wait_overlay: ColorRect
var wait_label: Label
var spinner: Control
var _spin := 0.0


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(center)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 18)
	v.custom_minimum_size = Vector2(460, 0)
	center.add_child(v)

	var title := UI.label("CCG4J", 96, UI.GOLD, true)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_constant_override("outline_size", 14)
	v.add_child(title)

	var info := PanelContainer.new()
	var sb := UI.box(Color(0.06, 0.07, 0.14, 0.85), 14, Color(0.95, 0.78, 0.4, 0.4), 1)
	sb.set_content_margin_all(16)
	info.add_theme_stylebox_override("panel", sb)
	v.add_child(info)
	var iv := VBoxContainer.new()
	info.add_child(iv)
	name_label = UI.label("", 22, UI.TEXT, true)
	iv.add_child(name_label)
	deck_label = UI.label("当前卡组：读取中……", 17, UI.TEXT_DIM)
	deck_label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	iv.add_child(deck_label)

	var practice := UI.button("练习对战（AI）", true, 26)
	practice.custom_minimum_size = Vector2(0, 66)
	practice.pressed.connect(func(): start_match("practice"))
	v.add_child(practice)
	var ladder := UI.button("天梯匹配（真人）", false, 24)
	ladder.custom_minimum_size = Vector2(0, 60)
	ladder.pressed.connect(func(): start_match("normal"))
	v.add_child(ladder)
	var decks := UI.button("选择预设卡组", false, 20)
	decks.custom_minimum_size = Vector2(0, 50)
	decks.pressed.connect(func(): Net.send("usedeck::"))
	v.add_child(decks)
	var out := UI.button("退出登录", false, 18)
	out.custom_minimum_size = Vector2(0, 44)
	out.pressed.connect(func(): logout.emit())
	v.add_child(out)

	var tip := UI.label("练习模式不计天梯积分；天梯匹配需要另一位玩家同时匹配", 15, UI.TEXT_DIM)
	tip.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(tip)

	_build_deck_overlay()
	_build_wait_overlay()


func _build_deck_overlay() -> void:
	deck_overlay = ColorRect.new()
	deck_overlay.color = Color(0.01, 0.01, 0.04, 0.8)
	deck_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	deck_overlay.visible = false
	add_child(deck_overlay)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	deck_overlay.add_child(center)
	var panel := PanelContainer.new()
	var sb := UI.box(Color(0.06, 0.07, 0.14, 0.95), 16, UI.GOLD_DIM, 2)
	sb.set_content_margin_all(24)
	panel.add_theme_stylebox_override("panel", sb)
	center.add_child(panel)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	panel.add_child(v)
	var t := UI.label("选择预设卡组", 30, UI.GOLD, true)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t)
	var scroll := ScrollContainer.new()
	scroll.custom_minimum_size = Vector2(520, 460)
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	v.add_child(scroll)
	deck_list = VBoxContainer.new()
	deck_list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_list.add_theme_constant_override("separation", 8)
	scroll.add_child(deck_list)
	var close := UI.button("关闭", false, 20)
	close.custom_minimum_size = Vector2(0, 46)
	close.pressed.connect(func(): deck_overlay.visible = false)
	v.add_child(close)


func _build_wait_overlay() -> void:
	wait_overlay = ColorRect.new()
	wait_overlay.color = Color(0.01, 0.01, 0.04, 0.8)
	wait_overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	wait_overlay.visible = false
	add_child(wait_overlay)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	wait_overlay.add_child(center)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 26)
	center.add_child(v)
	spinner = Control.new()
	spinner.custom_minimum_size = Vector2(90, 90)
	spinner.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	spinner.draw.connect(_draw_spinner)
	v.add_child(spinner)
	wait_label = UI.label("正在匹配……", 30, UI.TEXT, true)
	wait_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(wait_label)
	var cancel := UI.button("取消匹配", false, 20)
	cancel.custom_minimum_size = Vector2(200, 50)
	cancel.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	cancel.pressed.connect(func():
		Net.send("leave")
		wait_overlay.visible = false)
	v.add_child(cancel)


func _draw_spinner() -> void:
	var c := spinner.size / 2.0
	spinner.draw_arc(c, 38, 0, TAU, 48, Color(1, 1, 1, 0.12), 6, true)
	spinner.draw_arc(c, 38, _spin, _spin + 1.8, 32, UI.GOLD, 6, true)


func _process(delta: float) -> void:
	if wait_overlay.visible:
		_spin += delta * 5.0
		spinner.queue_redraw()


func on_show() -> void:
	name_label.text = Net.username + ("（游客）" if Net.is_guest else "")
	wait_overlay.visible = false
	deck_overlay.visible = false
	Net.send("deck")


## 开始匹配：practice = 练习 AI；normal = 天梯
func start_match(m: String) -> void:
	last_mode = m
	wait_label.text = "正在准备练习对战……" if m == "practice" else "正在匹配对手……"
	wait_overlay.visible = true
	Net.send("joinRoom::" + m)


func on_message(channel: String, data: Variant) -> void:
	match channel:
		"myDeck":
			if data is Dictionary:
				var deck: Array = data.get("deck", []) if data.get("deck") is Array else []
				var leader = data.get("leader")
				var lname := str(leader.get("name", "")) if leader is Dictionary else ""
				deck_label.text = "当前卡组：%s%d 张" % [(lname + " · ") if lname != "" else "", deck.size()]
		"presetDeck":
			_show_decks(data if data is Array else [])
		"waitRoom":
			wait_label.text = "等待对手加入……"
		"warn":
			# 匹配被拒绝（比如重复进入房间、卡组为空）时关掉等待层
			wait_overlay.visible = false


func _show_decks(decks: Array) -> void:
	for c in deck_list.get_children():
		c.queue_free()
	for d in decks:
		if not (d is Dictionary):
			continue
		var name := str(d.get("name", ""))
		var leader = d.get("leader")
		var cards = d.get("deck")
		var desc := name
		if leader is Dictionary:
			desc += "  ·  " + str(leader.get("name", ""))
		if cards is Array:
			desc += "  ·  %d 张" % (cards as Array).size()
		var b := UI.button(desc, false, 18)
		b.alignment = HORIZONTAL_ALIGNMENT_LEFT
		b.custom_minimum_size = Vector2(0, 48)
		b.pressed.connect(func():
			Net.send("usedeck::" + name)
			deck_overlay.visible = false
			get_tree().create_timer(0.4).timeout.connect(func(): Net.send("deck")))
		deck_list.add_child(b)
	deck_overlay.visible = true
