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
