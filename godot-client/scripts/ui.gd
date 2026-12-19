class_name UI
extends RefCounted
## 公共的界面样式：配色、字体、StyleBox、按钮皮肤。所有界面都用这里的函数，保证风格统一。

const GOLD := Color(0.96, 0.78, 0.40)
const GOLD_DIM := Color(0.62, 0.48, 0.22)
const INK := Color(0.06, 0.07, 0.13)
const PANEL := Color(0.08, 0.10, 0.19, 0.88)
const TEXT := Color(0.93, 0.92, 0.88)
const TEXT_DIM := Color(0.66, 0.68, 0.76)
const RED := Color(0.92, 0.28, 0.25)
const GREEN := Color(0.36, 0.86, 0.48)
const BLUE := Color(0.35, 0.65, 1.0)
const ATK := Color(0.98, 0.76, 0.22)
const HP := Color(0.90, 0.24, 0.24)

## 稀有度 -> 卡框颜色
const RARITY_COLORS := {
	"BRONZE": Color(0.70, 0.52, 0.32),
	"SILVER": Color(0.78, 0.82, 0.90),
	"GOLD": Color(0.98, 0.80, 0.30),
	"RAINBOW": Color(0.85, 0.55, 1.0),
	"LEGENDARY": Color(1.0, 0.55, 0.25),
}

## 卡牌类型 -> [卡底色, 插画主色, 插画亮色]
const TYPE_COLORS := {
	"FOLLOW": [Color(0.20, 0.10, 0.09), Color(0.30, 0.12, 0.10), Color(0.95, 0.55, 0.28)],
	"SPELL": [Color(0.08, 0.11, 0.24), Color(0.10, 0.16, 0.38), Color(0.45, 0.75, 1.0)],
	"AMULET": [Color(0.06, 0.17, 0.15), Color(0.07, 0.25, 0.22), Color(0.45, 0.95, 0.75)],
	"EQUIP": [Color(0.14, 0.11, 0.20), Color(0.22, 0.16, 0.32), Color(0.80, 0.70, 1.0)],
}

const TYPE_NAMES := {"FOLLOW": "随从", "SPELL": "法术", "AMULET": "护符", "EQUIP": "装备"}

static var _font: Font
static var _font_bold: Font


## 中文字体：优先用系统里常见的中文字体，找不到时 Godot 会自动回退
static func font(bold := false) -> Font:
	if bold:
		if _font_bold == null:
			var f := SystemFont.new()
			f.font_names = PackedStringArray(["Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC",
				"Source Han Sans SC", "WenQuanYi Zen Hei", "Hiragino Sans GB", "sans-serif"])
			f.font_weight = 700
			f.antialiasing = TextServer.FONT_ANTIALIASING_GRAY
			_font_bold = f
		return _font_bold
	if _font == null:
		var f2 := SystemFont.new()
		f2.font_names = PackedStringArray(["Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC",
			"Source Han Sans SC", "WenQuanYi Zen Hei", "Hiragino Sans GB", "sans-serif"])
		f2.antialiasing = TextServer.FONT_ANTIALIASING_GRAY
		_font = f2
	return _font


static func box(bg: Color, radius := 10, border := Color(0, 0, 0, 0), border_w := 0, shadow := 0, shadow_color := Color(0, 0, 0, 0.5)) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = bg
	s.set_corner_radius_all(radius)
	if border_w > 0:
		s.border_color = border
		s.set_border_width_all(border_w)
	if shadow > 0:
		s.shadow_size = shadow
		s.shadow_color = shadow_color
	s.anti_aliasing = true
	return s


static func label(text: String, size := 18, color := TEXT, bold := false) -> Label:
	var l := Label.new()
	l.text = text
	l.add_theme_font_override("font", font(bold))
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	l.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.85))
	l.add_theme_constant_override("outline_size", 4 if size >= 16 else 3)
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return l


## 金色描边的主按钮 / 普通按钮
static func button(text: String, primary := false, size := 20) -> Button:
	var b := Button.new()
	b.text = text
	b.focus_mode = Control.FOCUS_NONE
	b.add_theme_font_override("font", font(true))
	b.add_theme_font_size_override("font_size", size)
	var base := Color(0.55, 0.36, 0.10) if primary else Color(0.13, 0.16, 0.28)
	var border := GOLD if primary else Color(0.45, 0.50, 0.68)
	b.add_theme_stylebox_override("normal", box(base, 10, border, 2, 6, Color(0, 0, 0, 0.45)))
	b.add_theme_stylebox_override("hover", box(base.lightened(0.18), 10, border.lightened(0.2), 2, 10, Color(border, 0.35)))
	b.add_theme_stylebox_override("pressed", box(base.darkened(0.2), 10, border, 2, 2))
	b.add_theme_stylebox_override("disabled", box(Color(0.12, 0.12, 0.15), 10, Color(0.3, 0.3, 0.35), 2))
	b.add_theme_color_override("font_color", Color(1, 0.96, 0.86) if primary else TEXT)
	b.add_theme_color_override("font_hover_color", Color(1, 1, 1))
	b.add_theme_color_override("font_disabled_color", Color(0.5, 0.5, 0.55))
	b.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	return b


static func line_edit(placeholder: String, secret := false) -> LineEdit:
	var e := LineEdit.new()
	e.placeholder_text = placeholder
	e.secret = secret
	e.add_theme_font_override("font", font())
	e.add_theme_font_size_override("font_size", 20)
	e.add_theme_stylebox_override("normal", box(Color(0.04, 0.05, 0.10, 0.9), 8, Color(0.35, 0.40, 0.58), 1))
	e.add_theme_stylebox_override("focus", box(Color(0.05, 0.06, 0.12, 0.95), 8, GOLD, 2))
	e.add_theme_color_override("font_color", TEXT)
	e.add_theme_color_override("font_placeholder_color", Color(0.5, 0.52, 0.6))
	e.custom_minimum_size = Vector2(0, 46)
	return e


## 圆形徽章（费用、攻击、生命）
static func badge(color: Color, diameter: float, text: String, font_size: int) -> Panel:
	var p := Panel.new()
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	p.size = Vector2(diameter, diameter)
	var s := box(color, int(diameter / 2.0), color.lightened(0.45), 2, 3, Color(0, 0, 0, 0.6))
	p.add_theme_stylebox_override("panel", s)
	var l := label(text, font_size, Color.WHITE, true)
	l.name = "Text"
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	p.add_child(l)
	return p


static func shader_material(path: String) -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load(path)
	return m


## 名字 -> 稳定的 0..1 随机数（用作卡面插画种子）
static func name_seed(text: String) -> float:
	return float(abs(text.hash()) % 10007) / 10007.0 * 37.0


## 职业 -> 插画色相偏移，让同类型不同职业的卡也有区别
static func job_tint(job: String, base: Color) -> Color:
	if job == "" or job == "中立":
		return base
	var h := float(abs(job.hash()) % 360) / 360.0
	var c := Color.from_hsv(h, 0.55, 1.0)
	return base.lerp(c, 0.35)


## 半透明面板
static func panel(bg := Color(0.06, 0.07, 0.14, 0.86), radius := 14, margin := 16) -> PanelContainer:
	var p := PanelContainer.new()
	var sb := box(bg, radius, Color(0.95, 0.78, 0.4, 0.35), 1, 8, Color(0, 0, 0, 0.45))
	sb.set_content_margin_all(margin)
	p.add_theme_stylebox_override("panel", sb)
	return p


## 子界面的顶栏：返回按钮 + 标题 + 右侧区域（放资源数量、操作按钮）。
## 返回 {"bar": HBoxContainer, "back": Button, "title": Label, "right": HBoxContainer}
static func screen_header(title_text: String) -> Dictionary:
	var bar := HBoxContainer.new()
	bar.add_theme_constant_override("separation", 16)
	var back := button("◀ 返回", false, 18)
	back.custom_minimum_size = Vector2(110, 44)
	bar.add_child(back)
	var t := label(title_text, 32, GOLD, true)
	t.add_theme_constant_override("outline_size", 8)
	bar.add_child(t)
	var spacer := Control.new()
	spacer.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	bar.add_child(spacer)
	var right := HBoxContainer.new()
	right.add_theme_constant_override("separation", 14)
	right.alignment = BoxContainer.ALIGNMENT_END
	bar.add_child(right)
	return {"bar": bar, "back": back, "title": t, "right": right}


## 资源显示（抽奖券、奥术之尘等）
static func resource_chip(icon_text: String, color: Color) -> Label:
	var l := label(icon_text, 20, color, true)
	return l


## 全屏遮罩 + 居中的对话框，返回 {"overlay": ColorRect, "box": VBoxContainer}
static func modal(parent: Control, title_text := "", min_width := 420) -> Dictionary:
	var overlay := ColorRect.new()
	overlay.color = Color(0.01, 0.01, 0.04, 0.78)
	overlay.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	overlay.mouse_filter = Control.MOUSE_FILTER_STOP
	overlay.visible = false
	parent.add_child(overlay)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	overlay.add_child(center)
	var p := panel(Color(0.06, 0.07, 0.14, 0.97), 16, 24)
	center.add_child(p)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	v.custom_minimum_size = Vector2(min_width, 0)
	p.add_child(v)
	if title_text != "":
		var t := label(title_text, 28, GOLD, true)
		t.name = "Title"
		t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		v.add_child(t)
	return {"overlay": overlay, "box": v}


## 确认对话框：显示后等待玩家选择，返回 true/false
static func confirm(parent: Control, text: String, ok_text := "确定", danger := false) -> bool:
	var m := modal(parent, "", 440)
	var l := label(text, 20, TEXT)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.custom_minimum_size = Vector2(400, 0)
	m.box.add_child(l)
	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 20)
	m.box.add_child(row)
	var ok := button(ok_text, not danger, 20)
	ok.custom_minimum_size = Vector2(150, 48)
	if danger:
		ok.add_theme_stylebox_override("normal", box(Color(0.5, 0.12, 0.10), 10, Color(1, 0.5, 0.45), 2, 6))
	row.add_child(ok)
	var cancel := button("取消", false, 20)
	cancel.custom_minimum_size = Vector2(150, 48)
	row.add_child(cancel)
	var result := [false]
	var done := [false]
	ok.pressed.connect(func():
		result[0] = true
		done[0] = true)
	cancel.pressed.connect(func(): done[0] = true)
	m.overlay.visible = true
	while not done[0] and is_instance_valid(m.overlay) and m.overlay.is_inside_tree():
		await m.overlay.get_tree().process_frame
	if is_instance_valid(m.overlay):
		m.overlay.queue_free()
	return result[0]


## 输入框对话框，返回输入的文字；取消返回 null
static func prompt(parent: Control, title_text: String, initial := "", placeholder := "") -> Variant:
	var m := modal(parent, title_text, 440)
	var e := line_edit(placeholder)
	e.text = initial
	e.max_length = 30
	m.box.add_child(e)
	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 20)
	m.box.add_child(row)
	var ok := button("确定", true, 20)
	ok.custom_minimum_size = Vector2(150, 48)
	row.add_child(ok)
	var cancel := button("取消", false, 20)
	cancel.custom_minimum_size = Vector2(150, 48)
	row.add_child(cancel)
	var state := {"done": false, "value": null}
	var submit := func():
		if e.text.strip_edges() != "":
			state.value = e.text.strip_edges()
			state.done = true
	ok.pressed.connect(submit)
	e.text_submitted.connect(func(_t): submit.call())
	cancel.pressed.connect(func(): state.done = true)
	m.overlay.visible = true
	e.grab_focus()
	e.select_all()
	while not state.done and is_instance_valid(m.overlay) and m.overlay.is_inside_tree():
		await m.overlay.get_tree().process_frame
	if is_instance_valid(m.overlay):
		m.overlay.queue_free()
	return state.value


## 关键词说明（来自 keyword.json）拼成 BBCode
static func keyword_help(card: Dictionary) -> String:
	var out := ""
	var seen := {}
	for k in (card.get("keywords", []) as Array):
		var key := str(k)
		if seen.has(key) or not Net.keywords.has(key):
			continue
		seen[key] = true
		out += "[color=#f5c766][b]%s[/b][/color]：%s\n" % [key, Net.keywords[key]]
	return out
