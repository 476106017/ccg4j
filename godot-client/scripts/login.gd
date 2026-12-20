class_name LoginScreen
extends Control
## 登录界面：服务器地址 + 账号密码，或游客进入。

signal logged_in

var server_edit: LineEdit
var user_edit: LineEdit
var pass_edit: LineEdit
var status: Label
var buttons: Array[Button] = []


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(center)

	var panel := PanelContainer.new()
	var sb := UI.box(Color(0.06, 0.07, 0.14, 0.92), 18, Color(0.95, 0.78, 0.4, 0.6), 2, 30, Color(0, 0, 0, 0.6))
	sb.set_content_margin_all(36)
	panel.add_theme_stylebox_override("panel", sb)
	panel.custom_minimum_size = Vector2(520, 0)
	center.add_child(panel)

	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	panel.add_child(v)

	var title := UI.label("CCG4J", 64, UI.GOLD, true)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_constant_override("outline_size", 10)
	v.add_child(title)
	var sub := UI.label("卡牌对战 · 独立客户端", 20, UI.TEXT_DIM)
	sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(sub)
	v.add_child(_spacer(8))

	v.add_child(UI.label("服务器", 16, UI.TEXT_DIM))
	server_edit = UI.line_edit("http://localhost")
	server_edit.text = Net.server_url
	v.add_child(server_edit)
	v.add_child(UI.label("用户名", 16, UI.TEXT_DIM))
	user_edit = UI.line_edit("用户名")
	user_edit.text = Net.username
	v.add_child(user_edit)
	v.add_child(UI.label("密码", 16, UI.TEXT_DIM))
	pass_edit = UI.line_edit("密码（游客可不填）", true)
	pass_edit.text_submitted.connect(func(_t): do_login(false))
	v.add_child(pass_edit)
	v.add_child(_spacer(6))

	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	v.add_child(row)
	var login_btn := UI.button("登录", true, 22)
	login_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	login_btn.custom_minimum_size = Vector2(0, 52)
	login_btn.pressed.connect(func(): do_login(false))
	row.add_child(login_btn)
	var reg_btn := UI.button("注册", false, 22)
	reg_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	reg_btn.custom_minimum_size = Vector2(0, 52)
	reg_btn.pressed.connect(func(): do_login(true))
	row.add_child(reg_btn)
	var guest_btn := UI.button("游客进入", false, 18)
	guest_btn.custom_minimum_size = Vector2(0, 44)
	guest_btn.pressed.connect(do_guest)
	v.add_child(guest_btn)
	buttons = [login_btn, reg_btn, guest_btn]

	status = UI.label("", 17, UI.TEXT_DIM)
	status.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	status.custom_minimum_size = Vector2(440, 26)
	v.add_child(status)

	Net.connected.connect(_on_connected)
	Net.disconnected.connect(_on_disconnected)


func _spacer(h: float) -> Control:
	var c := Control.new()
	c.custom_minimum_size = Vector2(0, h)
	return c


func set_status(text: String, error := false) -> void:
	status.text = text
	status.add_theme_color_override("font_color", Color(1, 0.55, 0.5) if error else UI.TEXT_DIM)


func _busy(b: bool) -> void:
	for btn in buttons:
		btn.disabled = b


func do_login(register: bool) -> void:
	var user := user_edit.text.strip_edges()
	var pwd := pass_edit.text
	if user == "" or pwd == "":
		set_status("请输入用户名和密码", true)
		return
	Net.server_url = server_edit.text.strip_edges()
	_busy(true)
	set_status("正在注册……" if register else "正在登录……")
	var r := await Net.login(user, pwd, register)
	if not r.ok:
		_busy(false)
		set_status(r.message, true)
		return
	_connect()


func do_guest() -> void:
	# 游客总是用“游客xxxxx”这类名字：输入框里预填的是上次登录的账号名，
	# 拿注册过的名字以游客身份连接会被服务端拒绝（“该用户名已注册，请先登录”）
	var user := user_edit.text.strip_edges()
	if not user.begins_with("游客"):
		user = "游客%05d" % (randi() % 100000)
	Net.server_url = server_edit.text.strip_edges()
	Net.use_guest(user)
	_busy(true)
	_connect()


func _connect() -> void:
	set_status("正在连接对战服务器……")
	Net.fetch_keywords()
	if Net.connect_ws() != OK:
		_busy(false)
		set_status("无法建立 WebSocket 连接", true)


func _on_connected() -> void:
	if not visible:
		return
	_busy(false)
	set_status("")
	logged_in.emit()


func _on_disconnected(reason: String) -> void:
	_busy(false)
	if visible:
		set_status("连接失败：" + reason, true)
