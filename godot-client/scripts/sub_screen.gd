class_name SubScreen
extends Control
## 子界面（收藏、抽卡、卡组、弥留之国）的公共部分：铺满屏幕的边距、顶栏（返回 + 标题 + 右侧区域）、提示条。
## 子类在 _build_body(body) 里搭界面，在 on_show() 里刷新数据。

signal back

var header: Dictionary
var body: VBoxContainer
var busy := false            ## 有请求进行中（防止连点）

# 加载层：进页面拉数据、生成卡牌期间盖住内容区显示进度条，渲染完再淡入，避免先空白再突然刷出来
var _loading: Control
var _loading_bar: ProgressBar
var _loading_text: Label
var _loading_tween: Tween
var _loading_token := 0
var _loading_value := 0.0     ## 当前进度 0~1（假进度和真实阶段取大的）
var _loaded_once := false     ## 第一次加载完成后，之后的刷新（内容已经在）不再盖加载层


func _init(title_text := "") -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	visible = false
	var margin := MarginContainer.new()
	margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	for side in ["left", "right", "top", "bottom"]:
		margin.add_theme_constant_override("margin_" + side, 26)
	add_child(margin)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	margin.add_child(v)
	header = UI.screen_header(title_text)
	(header.back as Button).pressed.connect(func(): _on_back())
	v.add_child(header.bar)
	body = VBoxContainer.new()
	body.size_flags_vertical = Control.SIZE_EXPAND_FILL
	body.add_theme_constant_override("separation", 12)
	v.add_child(body)
	_build_loading()


func _build_loading() -> void:
	_loading = Control.new()
	_loading.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_loading.offset_top = 96   # 留出顶栏，加载中也能点返回
	_loading.mouse_filter = Control.MOUSE_FILTER_STOP
	_loading.visible = false
	add_child(_loading)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_loading.add_child(center)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	v.custom_minimum_size = Vector2(420, 0)
	center.add_child(v)
	_loading_text = UI.label("加载中……", 18, UI.TEXT_DIM)
	_loading_text.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(_loading_text)
	_loading_bar = ProgressBar.new()
	_loading_bar.min_value = 0.0
	_loading_bar.max_value = 1.0
	_loading_bar.step = 0.0
	_loading_bar.show_percentage = false
	_loading_bar.custom_minimum_size = Vector2(420, 12)
	_loading_bar.add_theme_stylebox_override("background", UI.box(Color(0.10, 0.11, 0.20, 0.9), 6, Color(0.35, 0.32, 0.50), 1))
	_loading_bar.add_theme_stylebox_override("fill", UI.box(UI.GOLD, 6))
	v.add_child(_loading_bar)


## 开始加载：内容区先隐藏（保留布局尺寸，卡牌网格按尺寸排版），进度条慢慢走到 85% 等真实进度
func begin_loading(text := "加载中……") -> void:
	if _loaded_once:
		return
	_loading_token += 1
	if _loading_tween:
		_loading_tween.kill()
	_loading_value = 0.0
	_loading_bar.value = 0.0
	_loading_text.text = text
	_loading.modulate.a = 1.0
	_loading.visible = true
	body.modulate.a = 0.0
	_loading_tween = create_tween()
	_loading_tween.tween_method(_fake_progress, 0.0, 0.85, 2.5).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_CUBIC)


func _fake_progress(v: float) -> void:
	_loading_value = maxf(_loading_value, v)
	_loading_bar.value = _loading_value


## 报告真实阶段进度（0~1），可同时换提示文字
func set_loading(ratio: float, text := "") -> void:
	if not _loading.visible:
		return
	_loading_value = maxf(_loading_value, clampf(ratio, 0.0, 0.95))
	_loading_bar.value = _loading_value
	if text != "":
		_loading_text.text = text


## 数据已经放进界面：等两帧让卡牌真正画出来，进度条走满，再淡出加载层、淡入内容
func end_loading() -> void:
	_loaded_once = true
	if not _loading.visible:
		body.modulate.a = 1.0
		return
	var token := _loading_token
	await get_tree().process_frame
	await get_tree().process_frame
	if token != _loading_token:
		return
	if _loading_tween:
		_loading_tween.kill()
	_loading_tween = create_tween()
	_loading_tween.tween_property(_loading_bar, "value", 1.0, 0.12)
	_loading_tween.tween_property(_loading, "modulate:a", 0.0, 0.18)
	_loading_tween.parallel().tween_property(body, "modulate:a", 1.0, 0.25)
	_loading_tween.tween_callback(func():
		if token == _loading_token:
			_loading.visible = false)


func on_show() -> void:
	pass


func on_message(_channel: String, _data: Variant) -> void:
	pass


## 返回按钮 / Esc。子类可以覆盖（例如卡组编辑时先回到列表）
func _on_back() -> void:
	back.emit()


## 顶部提示条（由根节点 main 显示）
func toast(text: String, warn := false) -> void:
	var m := get_parent()
	if m and m.has_method("toast"):
		m.toast(text, warn)


func _unhandled_input(event: InputEvent) -> void:
	if visible and event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
		get_viewport().set_input_as_handled()
		_on_back()
