class_name SubScreen
extends Control
## 子界面（收藏、抽卡、卡组、弥留之国）的公共部分：铺满屏幕的边距、顶栏（返回 + 标题 + 右侧区域）、提示条。
## 子类在 _build_body(body) 里搭界面，在 on_show() 里刷新数据。

signal back

var header: Dictionary
var body: VBoxContainer
var busy := false            ## 有请求进行中（防止连点）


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
