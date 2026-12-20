class_name CardView
extends Control
## 一张卡牌的显示。
##
## 两种尺寸：
##   - 完整（FULL）：手牌、换牌、发现、悬停预览，显示费用和完整描述；
##   - 紧凑（COMPACT）：战场上的随从/护符，只显示大插画、关键词和攻防。
## 数据就是服务端推送的卡牌 JSON（id、name、TYPE、cost、atk、hp、maxHp、keywords、mark……）。
## 所有子节点都忽略鼠标，事件统一由卡牌本身接收，交给对战界面处理（唯一例外是装备签条，见 equip_hover）。

## 鼠标进入/离开战场随从下沿的装备签条
signal equip_hover(on: bool)

const FULL_SIZE := Vector2(150, 210)
const COMPACT_SIZE := Vector2(124, 160)

var data: Dictionary = {}
var compact := false
var is_back := false
var card_id := -1
var highlight := ""          ## ""、"attack"、"dash"、"play"、"target"、"selected"
var hide_sub := false        ## 悬停大图：副描述（X等于N）不画在卡面上，由战斗界面放到右侧关键词说明下面
var marked := false          ## 换牌时被选中替换

var _glow: Panel
var _frame: Panel
var _art: ColorRect
var _icon: TextureRect          ## 卡面图标（game-icons），叠在着色器底色中间
var _icon_shadow: TextureRect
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
var _deco: Panel             ## 内框线：法术、护符、守护随从各有自己的内框，强化类型辨识
var _mech: HBoxContainer       ## 战场卡底部：亡语骷髅 / 触发闪电（炉石风格）
var _silence: Label         ## 战场卡被沉默时底部的“沉默”标记
var _emblem: Emblem          ## 类型徽记：法术（四角星）、护符（宝石）、守护（盾牌）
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
		# 签条能单独接收鼠标：悬停时单独查看装备卡（见 equip_hover），点击/滚轮由战场转交给随从处理
		_equip.mouse_filter = Control.MOUSE_FILTER_STOP
		_equip.mouse_entered.connect(func(): equip_hover.emit(true))
		_equip.mouse_exited.connect(func(): equip_hover.emit(false))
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
	_deco = Panel.new()
	_deco.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_deco.position = Vector2(5, 5)
	_deco.size = size - Vector2(10, 10)
	_deco.visible = false
	add_child(_deco)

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
	_icon_shadow = TextureRect.new()
	_icon = TextureRect.new()
	for t in [_icon_shadow, _icon]:
		t.mouse_filter = Control.MOUSE_FILTER_IGNORE
		t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		t.visible = false
		_art.add_child(t)
	_icon_shadow.modulate = Color(0, 0, 0, 0.55)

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

	_emblem = Emblem.new()
	_emblem.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_emblem.size = Vector2(30, 32)
	_emblem.pivot_offset = _emblem.size / 2.0
	if compact:
		_emblem.position = Vector2(w / 2.0 - 15, h - 38)
		_emblem.scale = Vector2(1.25, 1.25)
	else:
		# 完整卡面：放在卡图右下角，不压类型和描述文字
		_emblem.position = Vector2(w - 40, 76)
		_emblem.scale = Vector2(0.9, 0.9)
	_emblem.visible = false
	add_child(_emblem)
	_mech = HBoxContainer.new()
	_mech.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_mech.alignment = BoxContainer.ALIGNMENT_CENTER
	_mech.add_theme_constant_override("separation", 2)
	_mech.size = Vector2(w, 26)
	_mech.position = Vector2(0, h - 36)
	_mech.visible = false
	add_child(_mech)
	_silence = UI.label("沉默", 13, Color(0.85, 0.78, 1.0), true)
	_silence.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_silence.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_silence.add_theme_color_override("font_outline_color", Color(0.12, 0.04, 0.22))
	_silence.add_theme_constant_override("outline_size", 5)
	_silence.size = Vector2(w, 20)
	_silence.position = Vector2(0, h - 34)
	_silence.visible = false
	add_child(_silence)

	_chips = HBoxContainer.new()
	_chips.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_chips.add_theme_constant_override("separation", 3)
	# 关键词图标一排：战场紧凑版在卡图左上角，完整卡面在卡图左下角
	if compact:
		_chips.position = Vector2(7, 27)
		_chips.size = Vector2(w - 14, 22)
	else:
		_chips.position = Vector2(11, 84)
		_chips.size = Vector2(w - 60, 22)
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
const STAT_BUFF := Color(0.45, 1.0, 0.42)     ## 被增益：绿色
const STAT_DEBUFF := Color(0.98, 0.80, 0.24)   ## 被削弱：暗黄色（配深色粗描边，金色攻击徽章上也看得清）
const STAT_HURT := Color(1, 0.62, 0.58)        ## 受伤：红色


func _stat_color(value: int, base) -> Color:
	if base == null:
		return Color.WHITE
	var b := int(base)
	if value > b:
		return STAT_BUFF
	if value < b:
		return STAT_DEBUFF
	return Color.WHITE


## 变色的数字加深色粗描边，避免和徽章底色混在一起
func _paint_stat(l: Label, c: Color) -> void:
	l.add_theme_color_override("font_color", c)
	var colored := c != Color.WHITE
	l.add_theme_color_override("font_outline_color", Color(0.10, 0.05, 0.02) if colored else Color(0, 0, 0, 0.85))
	l.add_theme_constant_override("outline_size", 7 if colored else 4)


func set_card(card: Dictionary) -> void:
	# 光环赋予的关键词（如阿秋霸给的守护）并入 keywords，守护银边、关键词图标、守护攻击规则都按它算
	var aura_kw = card.get("auraKeywords")
	if aura_kw is Array and not aura_kw.is_empty():
		card = card.duplicate()
		card["keywords"] = (card.get("keywords", []) if card.get("keywords") is Array else []) + aura_kw
	data = card
	is_back = false
	card_id = int(card.get("id", -1)) if card.get("id") != null else -1
	var type := str(_s("TYPE", "FOLLOW"))
	var rarity := str(_s("rarity", "BRONZE"))
	var colors: Array = UI.TYPE_COLORS.get(type, UI.TYPE_COLORS["FOLLOW"])
	var rc: Color = UI.RARITY_COLORS.get(rarity, UI.RARITY_COLORS["BRONZE"])
	var keywords: Array = _s("keywords", [])
	var guard := keywords.has("守护") and type == "FOLLOW"
	_apply_shape(type, guard, colors, rc)

	var job := str(_s("job", ""))
	var m: ShaderMaterial = _art.material
	m.set_shader_parameter("shape", {"SPELL": 1, "AMULET": 2, "EQUIP": 3}.get(type, 0))
	m.set_shader_parameter("seed", UI.name_seed(str(_s("name", ""))))
	m.set_shader_parameter("color_a", UI.job_tint(job, colors[1]))
	m.set_shader_parameter("color_b", UI.job_tint(job, colors[2]))
	var shiny := rarity in ["GOLD", "RAINBOW", "LEGENDARY"]
	m.set_shader_parameter("shimmer", 1.0 if shiny else 0.0)
	_set_icon(Art.card(str(_s("name", "")), data if data.get("overdraw") != true else {}), Color(1, 0.97, 0.9, 0.93))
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

	_cost.visible = not compact and data.get("overdraw") != true
	(_cost.get_node("Text") as Label).text = str(_num("cost"))

	var is_follow := type == "FOLLOW"
	_atk.visible = is_follow or type == "EQUIP"
	_hp.visible = is_follow
	_extra.visible = false
	var atk_l: Label = _atk.get_node("Text")
	_paint_stat(atk_l, Color.WHITE)
	if is_follow:
		atk_l.text = str(_num("atk"))
		var hp_l: Label = _hp.get_node("Text")
		hp_l.text = str(_num("hp"))
		var hp := _num("hp")
		var max_hp := _num("maxHp")
		# 和原始数值比较：被增益绿色（炉石），被削弱暗黄色（影之诗）；受伤的生命值始终红色
		_paint_stat(atk_l, _stat_color(_num("atk"), data.get("baseAtk")))
		_paint_stat(hp_l, STAT_HURT if hp < max_hp else _stat_color(max_hp, data.get("baseMaxHp")))
	elif type == "EQUIP":
		atk_l.text = "+" + str(_num("addAtk"))
		# 持续时间无限（耐久 < 0）时不显示右下角
		var cd := _num("countdown")
		_extra.visible = cd >= 0
		(_extra.get_node("Text") as Label).text = str(cd)
	elif type == "AMULET":
		var cd2 := _num("countDown")
		_extra.visible = cd2 > 0
		(_extra.get_node("Text") as Label).text = str(cd2)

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

	if data.get("overdraw") == true:
		# 牌库已空时的“超抽效果”卡：暗红配色、无费用、无类型徽记
		m.set_shader_parameter("color_a", Color(0.25, 0.03, 0.04))
		m.set_shader_parameter("color_b", Color(0.95, 0.30, 0.15))
		m.set_shader_parameter("shape", 0)
		_emblem.visible = false
		var sb := UI.box(Color(0.16, 0.04, 0.05), 10, Color(0.85, 0.25, 0.2), 3, 6, Color(0, 0, 0, 0.6))
		_frame.add_theme_stylebox_override("panel", sb)
		_deco.visible = false
		_name_plate.position.x = 5.0
		_name_plate.size.x = size.x - 10.0
		_name.offset_left = 2

	# 关键词图标（吸血、灵魂绑定、速攻……），悬停卡牌时左侧有文字说明
	for c in _chips.get_children():
		c.queue_free()
	var shown := 0
	for k in _distinct(keywords):
		if not KeywordIcon.has_icon(str(k)):
			continue
		if shown >= (4 if compact else 4):
			break
		var ic := KeywordIcon.new()
		ic.setup(str(k), 22.0 if compact else 20.0)
		_chips.add_child(ic)
		shown += 1
	if compact:
		var eq := equipment()
		_equip.visible = not eq.is_empty()
		if not eq.is_empty():
			var t := str(eq.get("name", ""))
			var cd := int(eq.get("countdown", -1)) if eq.get("countdown") != null else -1
			if cd > 0:
				t += "（%d）" % cd
			_equip_label.text = t
	set_highlight(highlight)


# region 类型外观
## 不同类型的卡牌用不同的卡框外形：随从是圆角矩形；法术顶部是拱形（像卷轴/法阵门）；
## 护符四角切成八角（像符牌）；装备下沿收成盾形。守护随从加银色粗边、内框和盾牌徽记。
func _apply_shape(type: String, guard: bool, colors: Array, rc: Color) -> void:
	var w := size.x
	var r_tl := 10
	var r_tr := 10
	var r_bl := 10
	var r_br := 10
	var detail := 8
	var border := rc
	var border_w := 3
	match type:
		"SPELL":
			r_tl = int(w * 0.34)
			r_tr = r_tl
		"AMULET":
			r_tl = 18 if compact else 24
			r_tr = r_tl
			r_bl = r_tl
			r_br = r_tl
			detail = 1
		"EQUIP":
			r_bl = 30
			r_br = 30
	if guard and compact:
		border = Color(0.86, 0.88, 0.93)
		border_w = 5
	var sb := UI.box(colors[0], 10, border, border_w, 6, Color(0, 0, 0, 0.6))
	if guard and compact:
		sb.shadow_color = Color(0.75, 0.80, 0.90, 0.55)
		sb.shadow_size = 8
	_set_radii(sb, r_tl, r_tr, r_bl, r_br, detail)
	_frame.add_theme_stylebox_override("panel", sb)
	_set_radii(_glow_style, r_tl, r_tr, r_bl, r_br, detail)

	# 内框线
	var deco_col := Color(0, 0, 0, 0)
	if guard and compact:
		deco_col = Color(0.62, 0.66, 0.74, 0.95)
	elif type in ["SPELL", "AMULET", "EQUIP"]:
		deco_col = Color(colors[2].r, colors[2].g, colors[2].b, 0.55)
	_deco.visible = deco_col.a > 0
	if _deco.visible:
		var inner := StyleBoxFlat.new()
		inner.bg_color = Color(0, 0, 0, 0)
		inner.border_color = deco_col
		inner.set_border_width_all(2 if guard and compact else 1)
		inner.anti_aliasing = true
		var k := 5
		_set_radii(inner, maxi(r_tl - k, 3), maxi(r_tr - k, 3), maxi(r_bl - k, 3), maxi(r_br - k, 3), detail)
		_deco.add_theme_stylebox_override("panel", inner)

	# 名牌：法术的拱顶、护符的切角会挤占顶部两侧，名牌往里收
	var narrow := type in ["SPELL", "AMULET"]
	_name_plate.position.x = 16.0 if narrow else 5.0
	_name_plate.size.x = w - (32.0 if narrow else 10.0)
	_name.offset_left = 2 if compact else (10 if narrow else 16)

	# 类型徽记
	var kind := ""
	if guard and compact:
		kind = "guard"
	elif type == "SPELL":
		kind = "spell"
	elif type == "AMULET":
		kind = "amulet"
	_emblem.visible = kind != "" and not is_back
	_emblem.kind = kind
	_emblem.tint = colors[2]
	_emblem.queue_redraw()

	# 亡语 / 触发效果图标（只在战场上的紧凑卡显示，和炉石一样）
	for ch in _mech.get_children():
		ch.queue_free()
	# 光环赋予的效果（auraMark）也算：例如荆棘之森在场时，全体随从显示触发图标
	var silenced := bool(_s("silenced", false))
	var mech: Array = mechanics(str(data.get("mark", "")) + "\n" + str(_s("auraMark", ""))) if compact and not is_back and not silenced else []
	_silence.visible = silenced and compact and not is_back
	# 提供光环的卡（服务端 hasAura）也算场上持续效果，显示闪电
	if bool(_s("hasAura", false)) and not silenced and compact and not is_back and not mech.has("trigger"):
		mech = mech.duplicate()
		mech.append("trigger")
	# 护符的触发闪电画进六边形徽记中间，不再单独放一行挡住卡面
	# 只有闪电时画进六边形里；同时有亡语就让图标一起压在六边形上
	_emblem.bolt = kind == "amulet" and mech.has("trigger") and not mech.has("deathrattle")
	_emblem.queue_redraw()
	if _emblem.bolt:
		mech = mech.filter(func(k): return k != "trigger")
	for k in mech:
		var mi := MechIcon.new()
		mi.kind = k
		mi.custom_minimum_size = Vector2(26, 26)
		mi.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_mech.add_child(mi)
	_mech.visible = not mech.is_empty()
	# 和守护徽记同在底部中间时往上挪一点避开；护符：图标直接压在六边形徽记上，不另起一行挡卡面
	if kind == "amulet" and _emblem.visible:
		_mech.position.y = _emblem.position.y + _emblem.size.y / 2.0 - _mech.size.y / 2.0   # 和六边形中心精确对齐
	else:
		_mech.position.y = size.y - (70.0 if _emblem.visible else 36.0)


static func _set_radii(sb: StyleBoxFlat, tl: int, tr: int, bl: int, br: int, detail: int) -> void:
	sb.corner_radius_top_left = tl
	sb.corner_radius_top_right = tr
	sb.corner_radius_bottom_left = bl
	sb.corner_radius_bottom_right = br
	sb.corner_detail = detail


## 类型徽记：画在卡图下沿中间，用简单几何图形，不依赖字体里有没有特殊符号
## 从卡牌描述判断：亡语 → "deathrattle"；场上触发（回合结束时、攻击时、离场时……） → "trigger"
static func mechanics(mark: String) -> Array:
	var out := []
	var not_board := ["入场", "轮回", "被抽到"]   # 入场是打出时；轮回/被抽到在牌库里触发
	for raw in mark.split("\n"):
		var line := raw.strip_edges().trim_prefix("【")
		if line.begins_with("瞬念召唤"):
			continue
		if line.contains("亡语") and not out.has("deathrattle"):
			out.append("deathrattle")
			continue
		var cut := line.find("时：")
		if cut < 0:
			cut = line.find("时:")
		if cut > 0 and cut <= 12 and not out.has("trigger"):
			var head := line.substr(0, cut)
			if not not_board.has(head) and not head.contains("瞬念召唤"):
				out.append("trigger")
	return out


class MechIcon extends Control:
	var kind := ""

	func _draw() -> void:
		var r := size.x / 2.0
		var c := Vector2(r, r)
		draw_circle(c, r, Color(0, 0, 0, 0.6))
		if kind == "deathrattle":
			draw_circle(c, r - 1.5, Color(0.22, 0.20, 0.24))
			draw_arc(c, r - 1.5, 0, TAU, 24, Color(0.75, 0.72, 0.78), 1.5, true)
			var bone := Color(0.93, 0.91, 0.86)
			draw_circle(c + Vector2(0, -2.5), r * 0.5, bone)            # 头骨
			draw_rect(Rect2(c + Vector2(-r * 0.3, r * 0.05), Vector2(r * 0.6, r * 0.42)), bone)  # 下颌
			var hole := Color(0.12, 0.10, 0.12)
			draw_circle(c + Vector2(-r * 0.2, -2.5), r * 0.15, hole)    # 眼窝
			draw_circle(c + Vector2(r * 0.2, -2.5), r * 0.15, hole)
			for dx in [-0.12, 0.12]:
				draw_line(c + Vector2(r * dx, r * 0.22), c + Vector2(r * dx, r * 0.47), hole, 1.2)  # 牙缝
		else:
			draw_circle(c, r - 1.5, Color(0.30, 0.20, 0.06))
			draw_arc(c, r - 1.5, 0, TAU, 24, Color(1.0, 0.82, 0.35), 1.5, true)
			var s := r * 0.7
			draw_colored_polygon(PackedVector2Array([c + Vector2(0.2, -1) * s, c + Vector2(-0.55, 0.15) * s, c + Vector2(-0.05, 0.15) * s,
				c + Vector2(-0.25, 1) * s, c + Vector2(0.55, -0.2) * s, c + Vector2(0.05, -0.2) * s]), Color(1.0, 0.86, 0.3))


class Emblem extends Control:
	var kind := ""
	var tint := Color.WHITE
	var bolt := false   ## 护符有场上触发效果：宝石换成闪电

	func _draw() -> void:
		var c := size / 2.0
		match kind:
			"guard":
				var pts := PackedVector2Array([c + Vector2(-12, -13), c + Vector2(12, -13), c + Vector2(12, 1),
					c + Vector2(6, 10), c + Vector2(0, 14), c + Vector2(-6, 10), c + Vector2(-12, 1)])
				draw_colored_polygon(pts, Color(0.80, 0.83, 0.90))
				var inner := PackedVector2Array()
				for p in pts:
					inner.append(c + (p - c) * 0.68 + Vector2(0, -0.5))
				draw_colored_polygon(inner, Color(0.30, 0.40, 0.58))
				pts.append(pts[0])
				draw_polyline(pts, Color(0.25, 0.27, 0.33), 1.5, true)
			"spell":
				draw_circle(c, 12.5, Color(0.05, 0.08, 0.20))
				draw_arc(c, 12.5, 0, TAU, 32, tint, 1.5, true)
				var star := PackedVector2Array()
				for i in 8:
					var a := -PI / 2 + i * PI / 4
					star.append(c + Vector2(cos(a), sin(a)) * (9.5 if i % 2 == 0 else 3.2))
				draw_colored_polygon(star, Color(0.85, 0.95, 1.0))
			"amulet":
				var hexa := PackedVector2Array()
				for i in 6:
					var a := -PI / 2 + i * TAU / 6
					hexa.append(c + Vector2(cos(a), sin(a)) * 13.0)
				draw_colored_polygon(hexa, Color(0.04, 0.16, 0.14))
				if bolt:
					var s := 9.5
					draw_colored_polygon(PackedVector2Array([c + Vector2(0.2, -1) * s, c + Vector2(-0.55, 0.15) * s, c + Vector2(-0.05, 0.15) * s,
						c + Vector2(-0.25, 1) * s, c + Vector2(0.55, -0.2) * s, c + Vector2(0.05, -0.2) * s]), Color(1.0, 0.86, 0.3))
				else:
					var gem := PackedVector2Array()
					for i in 6:
						var a := -PI / 2 + i * TAU / 6
						gem.append(c + Vector2(cos(a), sin(a)) * 7.5)
					draw_colored_polygon(gem, tint)
				hexa.append(hexa[0])
				draw_polyline(hexa, tint, 1.5, true)
# endregion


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


## 战场紧凑版的装备签条（非紧凑版为 null）
func equip_panel() -> Panel:
	return _equip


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
	if bool(_s("silenced", false)):
		# 被沉默：原效果灰色划掉
		text += "[color=#c8b8ff][b]已被沉默[/b][/color]\n[color=#8a8794][s]" + _escape(str(_s("mark", "")).strip_edges()) + "[/s][/color]"
	else:
		text += _escape(str(_s("mark", "")).strip_edges())
	var aura := str(_s("auraMark", "")).strip_edges()
	if aura != "":
		text += ("\n" if text.strip_edges() != "" else "") + "[color=#9be38a]" + _escape(aura) + "[/color]"
	var sub := str(_s("subMarkStr", "")).strip_edges()
	if sub != "" and not hide_sub:
		text += "\n[color=#9fb6ff][i]" + _escape(sub) + "[/i][/color]"
	return text


func _escape(s: String) -> String:
	return s.replace("[", "［").replace("]", "］")


## 图标放在卡图区域中间，带一层偏移的暗影增加立体感
func _set_icon(tex: Texture2D, tint: Color, frac := 0.72) -> void:
	_icon.visible = tex != null
	_icon_shadow.visible = tex != null
	if tex == null:
		return
	var a := _art.size
	var side := minf(a.x, a.y) * frac
	_icon.texture = tex
	_icon_shadow.texture = tex
	_icon.size = Vector2(side, side)
	_icon.position = (a - _icon.size) / 2.0
	_icon_shadow.size = _icon.size
	_icon_shadow.position = _icon.position + Vector2(2, 3)
	_icon.modulate = tint


func _show_back() -> void:
	_frame.add_theme_stylebox_override("panel", UI.box(Color(0.10, 0.08, 0.20), 10, UI.GOLD_DIM, 3, 6, Color(0, 0, 0, 0.6)))
	var m: ShaderMaterial = _art.material
	m.set_shader_parameter("shape", 0)
	m.set_shader_parameter("seed", 3.3)
	_set_radii(_glow_style, 10, 10, 10, 10, 8)
	_deco.visible = false
	_emblem.visible = false
	_mech.visible = false
	_silence.visible = false
	m.set_shader_parameter("color_a", Color(0.12, 0.06, 0.25))
	m.set_shader_parameter("color_b", Color(0.55, 0.40, 0.95))
	m.set_shader_parameter("shimmer", 0.4)
	_art.position = Vector2(8, 8)
	_art.size = size - Vector2(16, 16)
	_set_icon(Art.back(), Color(1.0, 0.85, 0.45, 0.85), 0.62)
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
		"quick": col = Color(0.55, 0.85, 1.0, 1.0)   # 对方回合可用的速攻卡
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
	var speed := 5.0 if highlight in ["target", "quick"] else 3.0
	_glow_style.shadow_size = int(16 + 8 * sin(_t * speed))
