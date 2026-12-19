extends Control
## 根节点：动态背景 + 各个界面（登录 / 菜单 / 收藏 / 抽卡 / 卡组 / 弥留之国 / 对战）。
## 界面全部常驻，只切换显示，这样换场景时不会丢掉服务端推来的消息（比如“swap”紧跟着“battleInfo”）。

var bg: ColorRect
var login: LoginScreen
var menu: MenuScreen
var battle: BattleScreen
var collection: CollectionScreen
var packs: PackScreen
var decks: DeckScreen
var borderland: BorderlandScreen
var sub_screens: Dictionary = {}     ## 名字 -> SubScreen
## 对局结束后回到哪个界面（从弥留之国进入的对局回到弥留之国）
var return_screen := "menu"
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
	collection = CollectionScreen.new()
	packs = PackScreen.new()
	decks = DeckScreen.new()
	borderland = BorderlandScreen.new()
	sub_screens = {"collection": collection, "packs": packs, "decks": decks, "borderland": borderland}
	for key in sub_screens:
		var sc: SubScreen = sub_screens[key]
		add_child(sc)
		sc.back.connect(show_menu)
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
	menu.open_screen.connect(show_screen)
	borderland.match_started.connect(func(): return_screen = "borderland")
	battle.back_to_menu.connect(show_menu)
	battle.play_again.connect(func(): _after_battle(true))
	Net.message.connect(_on_message)
	Net.disconnected.connect(_on_disconnected)

	show_login("")
	if OS.get_cmdline_user_args().has("--autoplay"):
		var bot := preload("res://scripts/autoplay.gd").new()
		bot.name = "Autoplay"
		add_child(bot)
		bot.setup(self)


func _hide_all() -> void:
	login.visible = false
	menu.visible = false
	battle.visible = false
	for key in sub_screens:
		(sub_screens[key] as Control).visible = false


func show_login(msg: String) -> void:
	_hide_all()
	login.visible = true
	return_screen = "menu"
	if msg != "":
		login.set_status(msg, true)


func show_menu() -> void:
	_hide_all()
	menu.visible = true
	return_screen = "menu"
	menu.on_show()


## 打开子界面（collection / packs / decks / borderland）
func show_screen(name: String) -> void:
	if not sub_screens.has(name):
		show_menu()
		return
	if Net.is_guest:
		toast("请先登录账号", true)
		return
	_hide_all()
	var sc: SubScreen = sub_screens[name]
	sc.visible = true
	sc.on_show()


## 结算界面的主按钮：弥留之国的对局回到弥留之国，其他模式直接再匹配一局
func _after_battle(again: bool) -> void:
	if return_screen == "borderland":
		show_screen("borderland")
		return
	show_menu()
	if again:
		menu.start_match(menu.last_mode)


## 当前显示的子界面（没有则为 null）
func current_sub() -> SubScreen:
	for key in sub_screens:
		var sc: SubScreen = sub_screens[key]
		if sc.visible:
			return sc
	return null


func show_battle() -> void:
	_hide_all()
	battle.visible = true
	# 菜单的提示条不要带进对战界面
	for c in toast_box.get_children():
		toast_box.remove_child(c)
		c.queue_free()


func _on_message(channel: String, data: Variant) -> void:
	if channel == "msg":
		_last_msg = str(data)
	if channel == "swap":
		var again := battle.result_overlay.find_child("Again", true, false) as Button
		if again:
			again.text = "返回弥留之国" if return_screen == "borderland" else "再来一局"
		show_battle()
	if battle.visible:
		battle.on_message(channel, data)
	else:
		var sub := current_sub()
		if sub != null:
			sub.on_message(channel, data)
		if menu.visible or channel == "myDeck":
			menu.on_message(channel, data)
		if channel == "warn" or (channel == "msg" and (menu.visible or sub != null) and _toast_msg(str(data))):
			toast(str(data), channel == "warn")
		elif channel == "alert":
			toast(str(data), false)
		elif channel == "battleInfo":
			# 对局进行中却不在对战界面（例如游戏重置时），切回对战界面
			show_battle()
			battle.on_message(channel, data)


## 菜单和子界面里哪些 msg 值得弹提示（登录欢迎、在线人数广播之类不弹）
func _toast_msg(text: String) -> bool:
	if text.contains("登录成功") or text.contains("【全体】"):
		return menu.visible
	return true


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
