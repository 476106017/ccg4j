extends Control
## 根节点：动态背景 + 三个界面（登录 / 菜单 / 对战）。
## 三个界面常驻，只切换显示，这样换场景时不会丢掉服务端推来的消息（比如“swap”紧跟着“battleInfo”）。

var bg: ColorRect
var login: LoginScreen
var menu: MenuScreen
var battle: BattleScreen
var toast_box: VBoxContainer
var _last_msg := ""


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg = ColorRect.new()
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bg.material = UI.shader_material("res://shaders/background.gdshader")
	add_child(bg)
	resized.connect(func(): (bg.material as ShaderMaterial).set_shader_parameter("aspect", size.x / max(size.y, 1.0)))

	login = LoginScreen.new()
	add_child(login)
	menu = MenuScreen.new()
	add_child(menu)
	battle = BattleScreen.new()
	add_child(battle)

	toast_box = VBoxContainer.new()
	toast_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	toast_box.set_anchors_and_offsets_preset(Control.PRESET_CENTER_TOP)
	toast_box.offset_left = -300
	toast_box.offset_right = 300
	toast_box.offset_top = 24
	toast_box.alignment = BoxContainer.ALIGNMENT_BEGIN
	add_child(toast_box)

	login.logged_in.connect(show_menu)
	menu.logout.connect(func():
		Net.close_ws()
		show_login(""))
	battle.back_to_menu.connect(show_menu)
	battle.play_again.connect(func():
		show_menu()
		menu.start_match(menu.last_mode))
	Net.message.connect(_on_message)
	Net.disconnected.connect(_on_disconnected)

	show_login("")
	if OS.get_cmdline_user_args().has("--autoplay"):
		var bot := preload("res://scripts/autoplay.gd").new()
		bot.name = "Autoplay"
		add_child(bot)
		bot.setup(self)


func show_login(msg: String) -> void:
	login.visible = true
	menu.visible = false
	battle.visible = false
	if msg != "":
		login.set_status(msg, true)


func show_menu() -> void:
	login.visible = false
	battle.visible = false
	menu.visible = true
	menu.on_show()


func show_battle() -> void:
	login.visible = false
	menu.visible = false
	battle.visible = true
	# 菜单的提示条不要带进对战界面
	for c in toast_box.get_children():
		toast_box.remove_child(c)
		c.queue_free()


func _on_message(channel: String, data: Variant) -> void:
	if channel == "msg":
		_last_msg = str(data)
	if channel == "swap":
		show_battle()
	if battle.visible:
		battle.on_message(channel, data)
	else:
		menu.on_message(channel, data)
		if channel == "warn" or (channel == "msg" and menu.visible):
			toast(str(data), channel == "warn")
		elif channel == "alert":
			toast(str(data), false)
		elif channel == "battleInfo":
			# 对局进行中却不在对战界面（例如游戏重置时），切回对战界面
			show_battle()
			battle.on_message(channel, data)


func _on_disconnected(reason: String) -> void:
	if login.visible:
		return
	var text := "与服务器断开连接：" + reason
	if _last_msg != "":
		text = _last_msg + "\n" + text
	show_login(text)


## 菜单界面的提示条
func toast(text: String, warn: bool) -> void:
	var p := PanelContainer.new()
	var sb := UI.box(Color(0.35, 0.06, 0.06, 0.92) if warn else Color(0.06, 0.10, 0.20, 0.92), 10,
		Color(1, 0.5, 0.45) if warn else UI.GOLD_DIM, 1, 8, Color(0, 0, 0, 0.5))
	sb.set_content_margin_all(10)
	p.add_theme_stylebox_override("panel", sb)
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := UI.label(text, 18, UI.TEXT)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(l)
	toast_box.add_child(p)
	# 注意：queue_free 不会立刻移除子节点，必须先 remove_child，否则这个循环永远不结束
	while toast_box.get_child_count() > 4:
		var old := toast_box.get_child(0)
		toast_box.remove_child(old)
		old.queue_free()
	var tw := p.create_tween()
	tw.tween_interval(3.0)
	tw.tween_property(p, "modulate:a", 0.0, 0.5)
	tw.tween_callback(func():
		if is_instance_valid(p):
			p.queue_free())
