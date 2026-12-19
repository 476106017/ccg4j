class_name CardView
extends Control
## 一张卡牌的显示。
##
## 两种尺寸：
##   - 完整（FULL）：手牌、换牌、发现、悬停预览，显示费用和完整描述；
##   - 紧凑（COMPACT）：战场上的随从/护符，只显示大插画、关键词和攻防。
## 数据就是服务端推送的卡牌 JSON（id、name、TYPE、cost、atk、hp、maxHp、keywords、mark……）。
## 所有子节点都忽略鼠标，事件统一由卡牌本身接收，交给对战界面处理。

const FULL_SIZE := Vector2(150, 210)
const COMPACT_SIZE := Vector2(124, 160)

var data: Dictionary = {}
var compact := false
var is_back := false
var card_id := -1
var highlight := ""          ## ""、"attack"、"dash"、"play"、"target"、"selected"
var marked := false          ## 换牌时被选中替换

var _glow: Panel
var _frame: Panel
var _art: ColorRect
var _foil: ColorRect
var _name_plate: Panel
var _name: Label
var _cost: Panel
var _type: Label
var _desc: RichTextLabel
var _atk: Panel
var _hp: Panel
var _extra: Panel
var _chips: HBoxContainer
var _mark: Panel
var _equip: Panel            ## 战场紧凑版：挂在随从下沿的装备签条
var _equip_label: Label
var _glow_style: StyleBoxFlat
var _t := 0.0


func _init(card: Dictionary = {}, is_compact := false, back := false) -> void:
	compact = is_compact
	is_back = back
	size = COMPACT_SIZE if compact else FULL_SIZE
	custom_minimum_size = size
	pivot_offset = size / 2.0
	mouse_filter = Control.MOUSE_FILTER_STOP
	_build()
	if not compact:
		gui_input.connect(_on_self_wheel)
	if back:
		_show_back()
	else:
		set_card(card)


func _build() -> void:
	var w := size.x
	var h := size.y
	# 发光层（在卡框下面，用 StyleBox 的阴影当光晕）
	_glow = Panel.new()
	_glow.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_glow.position = Vector2(2, 2)
	_glow.size = size - Vector2(4, 4)
	_glow_style = UI.box(Color(0, 0, 0, 0), 12, Color(0, 0, 0, 0), 0, 22, Color(0, 0, 0, 0))
	_glow.add_theme_stylebox_override("panel", _glow_style)
	_glow.visible = false
	add_child(_glow)

	if compact:
		# 装备签条加在卡框之前，压在卡框下面，只从卡牌下沿露出一截，看起来像挂在随从身上
		_equip = Panel.new()
		_equip.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_equip.position = Vector2(4, h - 10)
		_equip.size = Vector2(w - 8, 36)
		_equip.add_theme_stylebox_override("panel", UI.box(Color(0.24, 0.14, 0.38, 0.97), 7, Color(0.78, 0.62, 1.0), 2, 6, Color(0.5, 0.3, 0.9, 0.5)))
		_equip.visible = false
		add_child(_equip)
		_equip_label = UI.label("", 11, Color(0.93, 0.88, 1.0), true)
		_equip_label.position = Vector2(4, 12)
		_equip_label.size = Vector2(w - 16, 20)
		_equip_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_equip_label.clip_text = true
		_equip.add_child(_equip_label)

	_frame = Panel.new()
	_frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_frame.size = size
	_frame.clip_children = CanvasItem.CLIP_CHILDREN_DISABLED
	add_child(_frame)

	_art = ColorRect.new()
	_art.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_art.material = UI.shader_material("res://shaders/card_art.gdshader")
	if compact:
		_art.position = Vector2(6, 24)
		_art.size = Vector2(w - 12, h - 40)
	else:
		_art.position = Vector2(8, 30)
		_art.size = Vector2(w - 16, 78)
	add_child(_art)

	_name_plate = Panel.new()
	_name_plate.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_name_plate.position = Vector2(5, 5)
	_name_plate.size = Vector2(w - 10, 20 if compact else 23)
	_name_plate.add_theme_stylebox_override("panel", UI.box(Color(0.02, 0.02, 0.05, 0.82), 6))
	add_child(_name_plate)
	_name = UI.label("", 12 if compact else 14, UI.TEXT, true)
	_name.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_name.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_name.clip_text = true
	_name.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_name.offset_left = 16 if not compact else 2
	_name.offset_right = -2
	_name_plate.add_child(_name)

	if not compact:
		_type = UI.label("", 11, UI.TEXT_DIM)
		_type.position = Vector2(8, 109)
		_type.size = Vector2(w - 16, 15)
		_type.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_type.clip_text = true
		add_child(_type)

		_desc = RichTextLabel.new()
		_desc.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_desc.bbcode_enabled = true
		# 描述放不下时可以用滚轮滚动（见 wheel_over_desc / scroll_desc），右侧显示一条细滚动条提示还有内容
		_desc.scroll_active = true
		_desc.fit_content = false
		var vs := _desc.get_v_scroll_bar()
		var grab := UI.box(Color(0.96, 0.78, 0.38, 0.75), 2)
		grab.content_margin_left = 1.5
		grab.content_margin_right = 1.5
		var track := UI.box(Color(0, 0, 0, 0.25), 2)
		track.content_margin_left = 1.5
		track.content_margin_right = 1.5
		for k in ["grabber", "grabber_highlight", "grabber_pressed"]:
			vs.add_theme_stylebox_override(k, grab)
		vs.add_theme_stylebox_override("scroll", track)
		vs.add_theme_stylebox_override("scroll_focus", track)
		vs.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_desc.position = Vector2(9, 125)
		_desc.size = Vector2(w - 18, h - 125 - 24)
		_desc.add_theme_font_override("normal_font", UI.font())
		_desc.add_theme_font_override("bold_font", UI.font(true))
		_desc.add_theme_color_override("default_color", Color(0.90, 0.88, 0.82))
		_desc.add_theme_constant_override("line_separation", -1)
		add_child(_desc)

	_chips = HBoxContainer.new()
	_chips.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_chips.add_theme_constant_override("separation", 3)
	if compact:
		_chips.position = Vector2(8, h - 52)
		_chips.size = Vector2(w - 16, 16)
		_chips.alignment = BoxContainer.ALIGNMENT_CENTER
		add_child(_chips)

	_foil = ColorRect.new()
	_foil.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_foil.size = size
	_foil.material = UI.shader_material("res://shaders/foil.gdshader")
	_foil.visible = false
	add_child(_foil)

	_cost = UI.badge(Color(0.16, 0.38, 0.85), 34, "", 20)
	_cost.position = Vector2(-7, -7)
	add_child(_cost)

	var d := 38.0 if compact else 32.0
	_atk = UI.badge(Color(0.80, 0.55, 0.08), d, "", 21 if compact else 18)
	_atk.position = Vector2(-6, h - d + 6)
	add_child(_atk)
	_hp = UI.badge(Color(0.72, 0.12, 0.14), d, "", 21 if compact else 18)
	_hp.position = Vector2(w - d + 6, h - d + 6)
	add_child(_hp)
	_extra = UI.badge(Color(0.10, 0.48, 0.45), d, "", 17 if compact else 15)
	_extra.position = Vector2(w - d + 6, h - d + 6)
	add_child(_extra)

	_mark = Panel.new()
	_mark.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_mark.size = size
	_mark.add_theme_stylebox_override("panel", UI.box(Color(0.35, 0.02, 0.02, 0.55), 10, UI.RED, 3))
	var ml := UI.label("替换", 30, Color(1, 0.85, 0.8), true)
	ml.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	ml.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	ml.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_mark.add_child(ml)
	_mark.visible = false
	add_child(_mark)


func _s(key: String, def: Variant = "") -> Variant:
	var v = data.get(key)
	return def if v == null else v


func _num(key: String) -> int:
	var v = data.get(key)
	if v == null:
		return 0
	return int(v)


## 用服务端的卡牌数据刷新显示（同一张卡在对局中会反复刷新：攻防、关键词、可攻击状态都会变）
func set_card(card: Dictionary) -> void:
	data = card
	is_back = false
	card_id = int(card.get("id", -1)) if card.get("id") != null else -1
	var type := str(_s("TYPE", "FOLLOW"))
	var rarity := str(_s("rarity", "BRONZE"))
	var colors: Array = UI.TYPE_COLORS.get(type, UI.TYPE_COLORS["FOLLOW"])
	var rc: Color = UI.RARITY_COLORS.get(rarity, UI.RARITY_COLORS["BRONZE"])
	var keywords: Array = _s("keywords", [])
	var guard := keywords.has("守护")
	var border_w := 5 if (guard and compact) else 3
	var border := Color(0.80, 0.82, 0.86) if (guard and compact) else rc
	_frame.add_theme_stylebox_override("panel", UI.box(colors[0], 10, border, border_w, 6, Color(0, 0, 0, 0.6)))

	var job := str(_s("job", ""))
	var m: ShaderMaterial = _art.material
	m.set_shader_parameter("seed", UI.name_seed(str(_s("name", ""))))
	m.set_shader_parameter("color_a", UI.job_tint(job, colors[1]))
	m.set_shader_parameter("color_b", UI.job_tint(job, colors[2]))
	var shiny := rarity in ["GOLD", "RAINBOW", "LEGENDARY"]
	m.set_shader_parameter("shimmer", 1.0 if shiny else 0.0)
	_foil.visible = shiny
	if shiny:
		(_foil.material as ShaderMaterial).set_shader_parameter("rainbow", 1.0 if rarity != "GOLD" else 0.0)
		(_foil.material as ShaderMaterial).set_shader_parameter("strength", 0.22 if compact else 0.3)

	var nm := str(_s("name", "?"))
	if data.get("upgrade") == true:
		nm += "+"
	_name.text = nm
	var name_size := 12 if compact else 14
	if nm.length() > 7:
		name_size -= 2
	if nm.length() > 10:
		name_size -= 1
	_name.add_theme_font_size_override("font_size", name_size)

	_cost.visible = not compact
	(_cost.get_node("Text") as Label).text = str(_num("cost"))

	var is_follow := type == "FOLLOW"
	_atk.visible = is_follow or type == "EQUIP"
	_hp.visible = is_follow
	_extra.visible = false
	if is_follow:
		(_atk.get_node("Text") as Label).text = str(_num("atk"))
		var hp_l: Label = _hp.get_node("Text")
		hp_l.text = str(_num("hp"))
		var hp := _num("hp")
		var max_hp := _num("maxHp")
		hp_l.add_theme_color_override("font_color", Color(1, 0.62, 0.58) if hp < max_hp else Color.WHITE)
	elif type == "EQUIP":
		(_atk.get_node("Text") as Label).text = "+" + str(_num("addAtk"))
		var cd := _num("countdown")
		_extra.visible = true
		(_extra.get_node("Text") as Label).text = str(cd) if cd >= 0 else "∞"
	elif type == "AMULET":
		var cd2 := _num("countDown")
		_extra.visible = true
		(_extra.get_node("Text") as Label).text = str(cd2) if cd2 > 0 else "∞"

	if not compact:
		var race: Array = _s("race", [])
		var tline := str(UI.TYPE_NAMES.get(type, type))
		if race.size() > 0:
			tline += " · " + " ".join(race.map(func(x): return str(x)))
		if job != "":
			tline += " · " + job
		_type.text = tline
		_desc.text = description_bbcode()
		var plain_len := _desc.get_parsed_text().length()
		var fs := 12
		if plain_len > 40:
			fs = 11
		if plain_len > 62:
			fs = 10
		if plain_len > 90:
			fs = 9
		_desc.add_theme_font_size_override("normal_font_size", fs)
		_desc.add_theme_font_size_override("bold_font_size", fs)
		_desc.scroll_to_line(0)

	if compact:
		for c in _chips.get_children():
			c.queue_free()
		var shown := 0
		for k in _distinct(keywords):
			if shown >= 3:
				break
			_chips.add_child(_chip(str(k)))
			shown += 1
		var eq := equipment()
		_equip.visible = not eq.is_empty()
		if not eq.is_empty():
			var t := "装·" + str(eq.get("name", ""))
			var cd := int(eq.get("countdown", -1)) if eq.get("countdown") != null else -1
			if cd > 0:
				t += "（%d）" % cd
			_equip_label.text = t
	set_highlight(highlight)


# region 描述滚动
## 描述文字是否超出了显示区域
func desc_overflows() -> bool:
	if _desc == null or not _desc.visible or is_back:
		return false
	var vs := _desc.get_v_scroll_bar()
	return vs.max_value - vs.page > 1.0


## 滚动描述；dir 为 1 向下、-1 向上。返回是否真的滚动了
func scroll_desc(dir: int) -> bool:
	if not desc_overflows():
		return false
	var vs := _desc.get_v_scroll_bar()
	var old := vs.value
	vs.value = clampf(vs.value + dir * 22.0, 0.0, vs.max_value - vs.page)
	return not is_equal_approx(old, vs.value)


## 这个滚轮事件是否发生在可滚动的描述区上（考虑了卡牌缩放）
func wheel_over_desc(event: InputEvent) -> bool:
	if not (event is InputEventMouseButton) or not desc_overflows():
		return false
	var b: int = event.button_index
	if b != MOUSE_BUTTON_WHEEL_UP and b != MOUSE_BUTTON_WHEEL_DOWN:
		return false
	var local := _desc.get_global_transform().affine_inverse() * get_global_mouse_position()
	return Rect2(Vector2.ZERO, _desc.size).has_point(local)


static func wheel_dir(event: InputEvent) -> int:
	if event is InputEventMouseButton and event.pressed:
		if event.button_index == MOUSE_BUTTON_WHEEL_DOWN:
			return 1
		if event.button_index == MOUSE_BUTTON_WHEEL_UP:
			return -1
	return 0


func _on_self_wheel(event: InputEvent) -> void:
	var d := wheel_dir(event)
	if d != 0 and wheel_over_desc(event):
		scroll_desc(d)
		accept_event()
# endregion


## 随从挂着的装备（服务端字段 equipmentInfo），没有时返回空字典
func equipment() -> Dictionary:
	var e = data.get("equipmentInfo")
	if e is Dictionary:
		return e
	e = data.get("equipment")
	return e if e is Dictionary else {}


func _chip(text: String) -> Control:
	var p := PanelContainer.new()
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var col := Color(0.12, 0.10, 0.06, 0.88)
	if text in ["冻结", "眩晕", "缴械"]:
		col = Color(0.08, 0.20, 0.38, 0.9)
	elif text in ["剧毒", "重伤"]:
		col = Color(0.10, 0.30, 0.10, 0.9)
	elif text == "守护":
		col = Color(0.30, 0.30, 0.34, 0.92)
	var sb := UI.box(col, 5, UI.GOLD_DIM, 1)
	sb.content_margin_left = 3
	sb.content_margin_right = 3
	p.add_theme_stylebox_override("panel", sb)
	var l := UI.label(text.left(2), 10, Color(1, 0.92, 0.7), true)
	p.add_child(l)
	return p


func _distinct(arr: Array) -> Array:
	var out := []
	for x in arr:
		if not out.has(x):
			out.append(x)
	return out


## 卡牌描述（BBCode）：关键词金色加粗，重复关键词显示层数
func description_bbcode() -> String:
	var keywords: Array = _s("keywords", [])
	var counts := {}
	for k in keywords:
		counts[str(k)] = counts.get(str(k), 0) + 1
	var parts := []
	for k in counts.keys():
		parts.append(k + (str(counts[k]) if counts[k] > 1 else ""))
	var text := ""
	if parts.size() > 0:
		text += "[color=#f5c862][b]" + " ".join(parts) + "[/b][/color]\n"
	text += _escape(str(_s("mark", "")).strip_edges())
	var sub := str(_s("subMarkStr", "")).strip_edges()
	if sub != "":
		text += "\n[color=#9fb6ff][i]" + _escape(sub) + "[/i][/color]"
	return text


func _escape(s: String) -> String:
	return s.replace("[", "［").replace("]", "］")


func _show_back() -> void:
	_frame.add_theme_stylebox_override("panel", UI.box(Color(0.10, 0.08, 0.20), 10, UI.GOLD_DIM, 3, 6, Color(0, 0, 0, 0.6)))
	var m: ShaderMaterial = _art.material
	m.set_shader_parameter("seed", 3.3)
	m.set_shader_parameter("color_a", Color(0.12, 0.06, 0.25))
	m.set_shader_parameter("color_b", Color(0.55, 0.40, 0.95))
	m.set_shader_parameter("shimmer", 0.4)
	_art.position = Vector2(8, 8)
	_art.size = size - Vector2(16, 16)
	_name_plate.visible = false
	_cost.visible = false
	_atk.visible = false
	_hp.visible = false
	_extra.visible = false
	if _type:
		_type.visible = false
	if _desc:
		_desc.visible = false
	var emblem := UI.label("CCG", 26, UI.GOLD, true)
	emblem.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	emblem.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	emblem.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	add_child(emblem)


## 设置高亮状态（可攻击 / 可使用 / 可选目标 / 已选中）
func set_highlight(mode: String) -> void:
	highlight = mode
	var col := Color(0, 0, 0, 0)
	match mode:
		"attack": col = Color(0.35, 1.0, 0.45, 0.85)
		"dash": col = Color(0.85, 1.0, 0.35, 0.85)
		"play": col = Color(0.35, 0.80, 1.0, 0.75)
		"target": col = Color(1.0, 0.40, 0.20, 0.95)
		"selected": col = Color(1.0, 0.85, 0.35, 1.0)
	_glow.visible = mode != ""
	_glow_style.shadow_color = col
	_glow_style.border_color = col
	_glow_style.set_border_width_all(2 if mode != "" else 0)
	_glow.queue_redraw()


func set_marked(v: bool) -> void:
	marked = v
	_mark.visible = v


func set_dim(v: bool) -> void:
	(_art.material as ShaderMaterial).set_shader_parameter("dim", 0.65 if v else 0.0)
	modulate = Color(0.78, 0.78, 0.82) if v else Color.WHITE


func _process(delta: float) -> void:
	if highlight == "":
		return
	_t += delta
	var speed := 5.0 if highlight == "target" else 3.0
	_glow_style.shadow_size = int(16 + 8 * sin(_t * speed))
