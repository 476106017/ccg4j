class_name KeywordIcon
extends Control
## 关键词图标：卡牌上用一个小圆章 + 几何符号表示关键词（类似影之诗卡面上的能力标记）。
## 全部用 draw_* 画出来，不依赖字体里有没有特殊符号；没有专门符号的关键词显示首字。

## 关键词 -> [底色, 符号]；只收录“状态/能力”类关键词，战吼、亡语等写在描述里的不在这里
const STYLES := {
	"速攻": [Color(0.10, 0.45, 0.75), "bolt"],
	"疾驰": [Color(0.75, 0.55, 0.05), "chevron2"],
	"突进": [Color(0.80, 0.38, 0.08), "chevron"],
	"吸血": [Color(0.62, 0.05, 0.12), "drop"],
	"剧毒": [Color(0.18, 0.48, 0.12), "drop"],
	"圣盾": [Color(0.78, 0.62, 0.15), "shield"],
	"魔法护盾": [Color(0.42, 0.22, 0.70), "shield"],
	"魔法免疫": [Color(0.42, 0.22, 0.70), "ring"],
	"扰魔": [Color(0.20, 0.50, 0.55), "ring"],
	"效果伤害免疫": [Color(0.42, 0.22, 0.70), "ring"],
	"灵魂绑定": [Color(0.30, 0.32, 0.55), "chain"],
	"复生": [Color(0.15, 0.52, 0.38), "cycle"],
	"恶魔转生": [Color(0.50, 0.08, 0.35), "cycle"],
	"冻结": [Color(0.25, 0.55, 0.80), "snow"],
	"眩晕": [Color(0.55, 0.45, 0.12), "spiral"],
	"缴械": [Color(0.42, 0.40, 0.40), "cross"],
	"远程": [Color(0.20, 0.42, 0.30), "target"],
	"游魂": [Color(0.35, 0.38, 0.52), "ghost"],
	"自愈": [Color(0.15, 0.55, 0.25), "plus"],
	"无法破坏": [Color(0.45, 0.45, 0.50), "diamond"],
	"死亡掉落": [Color(0.40, 0.25, 0.15), "down"],
	"穿透": [Color(0.55, 0.20, 0.20), "pierce"],
	"无视守护": [Color(0.55, 0.20, 0.20), "pierce"],
	"重伤": [Color(0.45, 0.10, 0.10), "cross"],
	"无法回复": [Color(0.45, 0.10, 0.10), "cross"],
	"护甲": [Color(0.40, 0.42, 0.48), "shield"],
	"虚无": [Color(0.25, 0.20, 0.35), "ring"],
	"中毒": [Color(0.35, 0.50, 0.10), ""],
}
## 没有专门符号时显示的字（默认取首字；首字没有代表性的在这里指定）
const GLYPH := {
	"中毒": "毒",
	"被控制": "控",
}
const SKIP := ["守护"]   ## 守护已经用银边和盾牌徽记表示

var keyword := ""
var base := Color(0.3, 0.3, 0.35)
var symbol := ""


static func has_icon(k: String) -> bool:
	return not SKIP.has(k)


func setup(k: String, diameter: float) -> void:
	keyword = k
	size = Vector2(diameter, diameter)
	custom_minimum_size = size
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	var st: Array = STYLES.get(k, [Color(0.28, 0.26, 0.22), ""])
	base = st[0]
	symbol = st[1]
	queue_redraw()


func _draw() -> void:
	var r := size.x / 2.0
	var c := Vector2(r, r)
	draw_circle(c, r, Color(0, 0, 0, 0.55))
	draw_circle(c, r - 1.0, base)
	draw_arc(c, r - 1.0, 0, TAU, 24, base.lightened(0.5), 1.2, true)
	var w := Color(1, 0.97, 0.9)
	var s := r * 0.62   # 符号尺寸
	match symbol:
		"bolt":
			draw_colored_polygon(PackedVector2Array([c + Vector2(0.15, -1) * s, c + Vector2(-0.55, 0.15) * s, c + Vector2(-0.05, 0.15) * s,
				c + Vector2(-0.2, 1) * s, c + Vector2(0.55, -0.2) * s, c + Vector2(0.05, -0.2) * s]), w)
		"chevron":
			draw_polyline(PackedVector2Array([c + Vector2(-0.45, -0.7) * s, c + Vector2(0.35, 0) * s, c + Vector2(-0.45, 0.7) * s]), w, maxf(2.0, r * 0.22), true)
		"chevron2":
			for dx in [-0.45, 0.2]:
				draw_polyline(PackedVector2Array([c + Vector2(dx - 0.3, -0.65) * s, c + Vector2(dx + 0.3, 0) * s, c + Vector2(dx - 0.3, 0.65) * s]), w, maxf(1.6, r * 0.18), true)
		"drop":
			var pts := PackedVector2Array([c + Vector2(0, -1.0) * s])
			for i in 13:
				var a := -0.15 * PI + i * (1.3 * PI / 12.0)
				pts.append(c + Vector2(0, 0.25) * s + Vector2(cos(a), sin(a)) * 0.62 * s)
			draw_colored_polygon(pts, w)
		"shield":
			draw_colored_polygon(PackedVector2Array([c + Vector2(-0.75, -0.8) * s, c + Vector2(0.75, -0.8) * s, c + Vector2(0.75, 0.05) * s,
				c + Vector2(0, 0.95) * s, c + Vector2(-0.75, 0.05) * s]), w)
		"ring":
			draw_arc(c, 0.7 * s, 0, TAU, 20, w, maxf(1.6, r * 0.2), true)
			draw_circle(c, 0.22 * s, w)
		"chain":
			draw_arc(c + Vector2(-0.35, 0) * s, 0.45 * s, 0, TAU, 16, w, maxf(1.5, r * 0.16), true)
			draw_arc(c + Vector2(0.35, 0) * s, 0.45 * s, 0, TAU, 16, w, maxf(1.5, r * 0.16), true)
		"cycle":
			draw_arc(c, 0.65 * s, -PI * 0.3, PI * 1.35, 18, w, maxf(1.6, r * 0.18), true)
			var tip := c + Vector2(cos(-PI * 0.3), sin(-PI * 0.3)) * 0.65 * s
			draw_colored_polygon(PackedVector2Array([tip + Vector2(-0.35, -0.3) * s, tip + Vector2(0.4, -0.15) * s, tip + Vector2(0.05, 0.4) * s]), w)
		"snow":
			for i in 3:
				var a := i * PI / 3.0
				var d := Vector2(cos(a), sin(a)) * 0.85 * s
				draw_line(c - d, c + d, w, maxf(1.4, r * 0.15), true)
		"spiral":
			var sp := PackedVector2Array()
			for i in 24:
				var a := i * 0.5
				sp.append(c + Vector2(cos(a), sin(a)) * (0.08 + i * 0.035) * s)
			draw_polyline(sp, w, maxf(1.3, r * 0.13), true)
		"cross":
			draw_line(c + Vector2(-0.6, -0.6) * s, c + Vector2(0.6, 0.6) * s, w, maxf(2.0, r * 0.22), true)
			draw_line(c + Vector2(0.6, -0.6) * s, c + Vector2(-0.6, 0.6) * s, w, maxf(2.0, r * 0.22), true)
		"target":
			draw_arc(c, 0.7 * s, 0, TAU, 20, w, maxf(1.3, r * 0.13), true)
			draw_line(c + Vector2(-1, 0) * s, c + Vector2(1, 0) * s, w, maxf(1.2, r * 0.12), true)
			draw_line(c + Vector2(0, -1) * s, c + Vector2(0, 1) * s, w, maxf(1.2, r * 0.12), true)
		"ghost":
			var g := PackedVector2Array()
			for i in 9:
				var a := PI + i * PI / 8.0
				g.append(c + Vector2(0, -0.15) * s + Vector2(cos(a), sin(a)) * 0.6 * s)
			g.append_array(PackedVector2Array([c + Vector2(0.6, 0.85) * s, c + Vector2(0.3, 0.6) * s, c + Vector2(0, 0.85) * s,
				c + Vector2(-0.3, 0.6) * s, c + Vector2(-0.6, 0.85) * s]))
			draw_colored_polygon(g, w)
		"plus":
			draw_line(c + Vector2(-0.7, 0) * s, c + Vector2(0.7, 0) * s, w, maxf(2.2, r * 0.26), true)
			draw_line(c + Vector2(0, -0.7) * s, c + Vector2(0, 0.7) * s, w, maxf(2.2, r * 0.26), true)
		"diamond":
			draw_colored_polygon(PackedVector2Array([c + Vector2(0, -0.9) * s, c + Vector2(0.7, 0) * s, c + Vector2(0, 0.9) * s, c + Vector2(-0.7, 0) * s]), w)
		"down":
			draw_colored_polygon(PackedVector2Array([c + Vector2(-0.7, -0.1) * s, c + Vector2(0.7, -0.1) * s, c + Vector2(0, 0.85) * s]), w)
			draw_line(c + Vector2(0, -0.85) * s, c + Vector2(0, -0.1) * s, w, maxf(2.0, r * 0.22), true)
		"pierce":
			draw_line(c + Vector2(-0.8, 0.8) * s, c + Vector2(0.6, -0.6) * s, w, maxf(1.8, r * 0.18), true)
			draw_colored_polygon(PackedVector2Array([c + Vector2(0.9, -0.9) * s, c + Vector2(0.25, -0.65) * s, c + Vector2(0.65, -0.25) * s]), w)
		_:
			var f := UI.font(true)
			var fs := int(r * 1.15)
			var t: String = GLYPH.get(keyword, keyword.left(1))
			var ts := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, fs)
			draw_string(f, c + Vector2(-ts.x / 2.0, fs * 0.36), t, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, w)
