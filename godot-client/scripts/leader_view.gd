class_name LeaderView
extends Control
## 主战者面板：头像（可作为攻击/效果目标）、生命值、技能按钮、PP 宝石、牌库/墓地/手牌数、状态提示。

signal portrait_input(event: InputEvent)
signal portrait_hover(on: bool)
signal skill_pressed
signal skill_drag(started: bool, global_pos: Vector2)   ## 从技能按钮拖出去：开始 / 松手（松手位置）
signal effects_hover(on: bool, statuses: Array)   ## 鼠标移到“状态与效果”上：显示来源卡牌
signal effects_clicked(statuses: Array)   ## 点击“！”：打开大图详情，逐张查看来源卡牌

var is_enemy := false
var player: Dictionary = {}
var leader_id := -1
var highlight := ""

var portrait: ColorRect
var _ring: Panel
var _ring_style: StyleBoxFlat
var _hp: Panel
var _name: Label
var _leader_name: Label
var _skill: Button
var _skill_press := Vector2.ZERO
var _skill_dragging := false
var _portrait_icon: TextureRect   ## 头像中间的主战者图标（game-icons）
var _skill_cost: Label
var _evo: EvoOrbs        ## 技能是“进化”时，技能栏改成一排进化豆
var _pp_label: Label
var _gems: HBoxContainer
var _stats: Label
var _block: BlockShield       ## 血量上方的格挡盾牌（类似炉石护甲），数字是剩余可抵消的伤害
var block := 0
var _status: Panel           ## 头像右上角的“！”图标：有状态或效果时出现，悬停显示概览、点击打开大图详情
var _status_count: Panel     ## 图标右下角的小数字（多于 1 项时）
var _status_n := 0
var statuses: Array = []      ## 服务端 leaderStatuses：status（计数类状态）/ effect（某张卡给主战者挂的效果，带 card）
var _t := 0.0


func _init(enemy := false) -> void:
	is_enemy = enemy
	size = Vector2(330, 160)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_build()


func _build() -> void:
	_ring = Panel.new()
	_ring.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_ring.position = Vector2(6, 11)
	_ring.size = Vector2(128, 128)
	_ring_style = UI.box(Color(0, 0, 0, 0), 64, Color(0, 0, 0, 0), 0, 0, Color(0, 0, 0, 0))
	_ring.add_theme_stylebox_override("panel", _ring_style)
	add_child(_ring)

	portrait = ColorRect.new()
	portrait.position = Vector2(0, 5)
	portrait.size = Vector2(140, 140)
	portrait.pivot_offset = portrait.size / 2.0
	portrait.material = UI.shader_material("res://shaders/leader.gdshader")
	var m: ShaderMaterial = portrait.material
	m.set_shader_parameter("base", Color(0.55, 0.14, 0.14) if is_enemy else Color(0.14, 0.30, 0.62))
	m.set_shader_parameter("seed", 7.0 if is_enemy else 2.0)
	portrait.mouse_filter = Control.MOUSE_FILTER_STOP
	portrait.gui_input.connect(func(e): portrait_input.emit(e))
	portrait.mouse_entered.connect(func(): portrait_hover.emit(true))
	portrait.mouse_exited.connect(func(): portrait_hover.emit(false))
	add_child(portrait)

	_portrait_icon = TextureRect.new()
	_portrait_icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_portrait_icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_portrait_icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_portrait_icon.size = Vector2(76, 76)
	_portrait_icon.position = Vector2(32, 22)
	_portrait_icon.modulate = Color(1, 0.96, 0.88, 0.9)
	portrait.add_child(_portrait_icon)
	_leader_name = UI.label("", 17, Color(1, 0.95, 0.85), true)
	_leader_name.position = Vector2(0, 52)
	_leader_name.size = Vector2(140, 40)
	_leader_name.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_leader_name.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	portrait.add_child(_leader_name)

	_hp = UI.badge(Color(0.70, 0.10, 0.12), 54, "20", 26)
	_hp.position = Vector2(96, 96)
	_hp.pivot_offset = Vector2(27, 27)
	add_child(_hp)
	_block = BlockShield.new()
	_block.size = Vector2(42, 46)
	_block.pivot_offset = _block.size / 2.0
	_block.position = Vector2(102, 50)
	_block.mouse_filter = Control.MOUSE_FILTER_PASS
	_block.visible = false
	add_child(_block)

	_name = UI.label("", 18, UI.TEXT, true)
	_name.position = Vector2(156, 8)
	_name.size = Vector2(170, 26)
	_name.clip_text = true
	add_child(_name)

	_skill = Button.new()
	_skill.focus_mode = Control.FOCUS_NONE
	_skill.position = Vector2(156, 38)
	_skill.size = Vector2(168, 40)
	_skill.add_theme_font_override("font", UI.font(true))
	_skill.add_theme_font_size_override("font_size", 15)
	_skill.alignment = HORIZONTAL_ALIGNMENT_LEFT
	_skill.add_theme_constant_override("h_separation", 0)
	_skill.clip_text = true
	_skill.pressed.connect(func(): skill_pressed.emit())
	# 拖动技能：按下后移出按钮就算拖动，松手时把位置告诉战场（落在目标上直接指向）
	_skill.button_down.connect(func():
		_skill_press = get_global_mouse_position()
		_skill_dragging = false)
	_skill.gui_input.connect(func(e):
		if e is InputEventMouseMotion and _skill.button_pressed and not _skill_dragging \
				and get_global_mouse_position().distance_to(_skill_press) > 24 and not _skill.disabled:
			_skill_dragging = true
			skill_drag.emit(true, get_global_mouse_position()))
	_skill.button_up.connect(func():
		if _skill_dragging:
			_skill_dragging = false
			if not _skill.get_global_rect().has_point(get_global_mouse_position()):
				skill_drag.emit(false, get_global_mouse_position())
			else:
				skill_drag.emit(false, Vector2.INF))
	add_child(_skill)
	_skill_cost = UI.label("", 15, Color.WHITE, true)
	_skill_cost.position = Vector2(124, 6)
	_skill_cost.size = Vector2(38, 28)
	_skill_cost.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_skill_cost.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_skill.add_child(_skill_cost)
	_evo = EvoOrbs.new()
	_evo.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_evo.position = Vector2.ZERO
	_evo.size = _skill.size
	_evo.visible = false
	_skill.add_child(_evo)

	_pp_label = UI.label("PP 0/0", 16, Color(0.75, 0.88, 1.0), true)
	_pp_label.position = Vector2(156, 86)
	add_child(_pp_label)
	_gems = HBoxContainer.new()
	_gems.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_gems.position = Vector2(232, 90)
	_gems.add_theme_constant_override("separation", 3)
	add_child(_gems)

	_stats = UI.label("", 14, UI.TEXT_DIM)
	_stats.position = Vector2(156, 114)
	_stats.mouse_filter = Control.MOUSE_FILTER_STOP
	add_child(_stats)

	_status = UI.badge(Color(0.95, 0.62, 0.10), 34, "!", 24)
	_status.position = Vector2(100, 2)
	_status.pivot_offset = _status.size / 2.0
	(_status.get_node("Text") as Label).add_theme_color_override("font_color", Color(0.18, 0.08, 0.0))
	(_status.get_node("Text") as Label).add_theme_color_override("font_outline_color", Color(1, 0.9, 0.6, 0.6))
	_status.mouse_filter = Control.MOUSE_FILTER_STOP
	_status.mouse_default_cursor_shape = Control.CURSOR_HELP
	_status.mouse_entered.connect(func(): effects_hover.emit(true, statuses))
	_status.mouse_exited.connect(func(): effects_hover.emit(false, statuses))
	_status.gui_input.connect(func(e: InputEvent):
		if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT and e.pressed:
			effects_clicked.emit(statuses))
	_status.visible = false
	add_child(_status)
	_status_count = UI.badge(Color(0.12, 0.10, 0.08), 18, "", 11)
	_status_count.position = Vector2(22, 21)
	_status.add_child(_status_count)


func set_player(p: Dictionary) -> void:
	player = p
	var leader: Dictionary = p.get("leader", {}) if p.get("leader") is Dictionary else {}
	leader_id = int(leader.get("id", -1)) if leader.get("id") != null else -1
	_name.text = str(p.get("name", ""))
	_leader_name.text = str(leader.get("name", ""))
	var lt := Art.leader(_leader_name.text)
	_portrait_icon.texture = lt
	_portrait_icon.visible = lt != null
	# 有图标时名字挪到头像下沿，避免压住图标
	# 血量徽章在右下角，名字放在左下、宽度收窄，长名字缩小字号
	if lt != null:
		_leader_name.position = Vector2(4, 96)
		_leader_name.size = Vector2(98, 30)
		_leader_name.clip_text = true
		_leader_name.add_theme_font_size_override("font_size", 14 if _leader_name.text.length() <= 5 else 11)
	else:
		_leader_name.position = Vector2(0, 52)
		_leader_name.size = Vector2(140, 40)
		_leader_name.clip_text = false
		_leader_name.add_theme_font_size_override("font_size", 17)
	portrait.tooltip_text = str(leader.get("mark", "")) if leader.get("mark") != null else ""
	_update_block(p)
	(_hp.get_node("Text") as Label).text = str(int(p.get("hp", 0)))
	_hp.tooltip_text = "%d / %d" % [int(p.get("hp", 0)), int(p.get("hpMax", 0))]

	var skill_cost = leader.get("skillCost", 0)
	var skill_name := str(leader.get("skillName", "技能")) if leader.get("skillName") != null else "技能"
	_skill.text = " " + skill_name
	_skill.icon = Art.skill(skill_name)
	_skill.expand_icon = true
	_skill.add_theme_constant_override("icon_max_width", 22)
	for st in ["icon_normal_color", "icon_hover_color", "icon_pressed_color", "icon_focus_color", "icon_hover_pressed_color"]:
		_skill.add_theme_color_override(st, Color(1, 0.92, 0.75))
	_skill.add_theme_color_override("icon_disabled_color", Color(0.6, 0.6, 0.65, 0.7))
	_skill_cost.text = str(int(skill_cost if skill_cost != null else 0))
	_skill.tooltip_text = str(leader.get("skillMark", "")) if leader.get("skillMark") != null else ""
	# canUseSkill 不考虑 PP，这里再判断一次 PP 是否足够，避免按钮亮着却用不了
	var cost_n := int(skill_cost if skill_cost != null else 0)
	var can_use: bool = leader.get("canUseSkill") == true and not is_enemy and int(p.get("ppNum", 0)) >= cost_n
	_skill.disabled = not can_use
	var base := Color(0.30, 0.20, 0.55) if can_use else Color(0.14, 0.14, 0.20)
	var border := UI.GOLD if can_use else Color(0.35, 0.35, 0.45)
	var styles := {
		"normal": UI.box(base, 20, border, 2, 8 if can_use else 0, Color(0.7, 0.5, 1.0, 0.5)),
		"hover": UI.box(base.lightened(0.2), 20, border, 2, 12, Color(0.7, 0.5, 1.0, 0.6)),
		"pressed": UI.box(base.darkened(0.2), 20, border, 2),
		"disabled": UI.box(base, 20, border, 2),
	}
	for k in styles:
		var sb: StyleBoxFlat = styles[k]
		sb.content_margin_left = 14   # 圆角按钮左边留白，图标别贴着边
		sb.content_margin_right = 30  # 右边是费用数字
		_skill.add_theme_stylebox_override(k, sb)
	_skill.add_theme_color_override("font_disabled_color", Color(0.55, 0.55, 0.62))
	_skill.add_theme_color_override("font_color", Color(1, 0.95, 0.85))
	_skill.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND if can_use else Control.CURSOR_ARROW
	_update_evo(p, skill_name, can_use)

	var pp := int(p.get("ppNum", 0))
	var pp_max := int(p.get("ppMax", 0))
	_pp_label.text = "PP %d/%d" % [pp, pp_max]
	for c in _gems.get_children():
		c.queue_free()
	for i in range(min(pp_max, 10)):
		var g := Panel.new()
		g.mouse_filter = Control.MOUSE_FILTER_IGNORE
		g.custom_minimum_size = Vector2(9, 15)
		var lit := i < pp
		g.add_theme_stylebox_override("panel", UI.box(Color(0.35, 0.75, 1.0) if lit else Color(0.10, 0.14, 0.24), 4,
			Color(0.75, 0.92, 1.0) if lit else Color(0.25, 0.32, 0.48), 1, 5 if lit else 0, Color(0.3, 0.7, 1.0, 0.6)))
		_gems.add_child(g)

	var hand_n := (p.get("hand") as Array).size() if p.get("hand") is Array else 0
	_stats.text = "牌库 %d   墓地 %d   手牌 %d" % [int(p.get("deckCount", 0)), int(p.get("graveyardCount", 0)), hand_n]
	var over := str(leader.get("overDrawMark", "")) if leader.get("overDrawMark") != null else ""
	_stats.tooltip_text = "牌库抽空时：" + (over if over != "" else "无特殊效果")

	statuses = p.get("leaderStatuses", []) if p.get("leaderStatuses") is Array else []
	# 有状态或主战者效果时，在头像右上角显示一个“！”图标（类似触发标记），悬停查看是哪些卡牌提供的
	_status.visible = not statuses.is_empty()
	_status_count.visible = statuses.size() > 1
	(_status_count.get_node("Text") as Label).text = str(statuses.size())
	if statuses.size() > _status_n:
		# 新增了效果：图标弹一下
		var tw := _status.create_tween()
		_status.scale = Vector2(1.6, 1.6)
		tw.tween_property(_status, "scale", Vector2.ONE, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_status_n = statuses.size()


## 头像中心的全局坐标（用于箭头、攻击动画）
func portrait_center() -> Vector2:
	return portrait.global_position + portrait.size / 2.0


func hp_badge() -> Control:
	return _hp


func set_highlight(mode: String) -> void:
	highlight = mode
	var col := Color(0, 0, 0, 0)
	match mode:
		"target": col = Color(1.0, 0.40, 0.20, 0.95)
		"selected": col = Color(1.0, 0.85, 0.35, 1.0)
	_ring_style.shadow_color = col
	_ring_style.shadow_size = 0 if mode == "" else 20
	_ring.queue_redraw()


func flash_hurt() -> void:
	var m: ShaderMaterial = portrait.material
	var tw := create_tween()
	tw.tween_method(func(v): m.set_shader_parameter("hurt", v), 1.0, 0.0, 0.45)


func _process(delta: float) -> void:
	if highlight == "":
		return
	_t += delta
	_ring_style.shadow_size = int(18 + 8 * sin(_t * 5.0))


# region 卡牌移动动画的锚点：“牌库 N   墓地 N”文字的位置（相对战斗界面），以及到达时的闪动
func _stats_part_center(prefix: String, part: String) -> Vector2:
	var f := _stats.get_theme_font("font")
	var fs := _stats.get_theme_font_size("font_size")
	var x0 := f.get_string_size(prefix, HORIZONTAL_ALIGNMENT_LEFT, -1, fs).x
	var w := f.get_string_size(part, HORIZONTAL_ALIGNMENT_LEFT, -1, fs).x
	return position + _stats.position + Vector2(x0 + w / 2.0, _stats.size.y / 2.0)


func deck_anchor() -> Vector2:
	var t := _stats.text
	return _stats_part_center("", t.get_slice("   ", 0))


func grave_anchor() -> Vector2:
	var t := _stats.text
	return _stats_part_center(t.get_slice("   ", 0) + "   ", t.get_slice("   ", 1))


func pulse_stats() -> void:
	_stats.pivot_offset = _stats.size / 2.0
	var tw := _stats.create_tween()
	_stats.modulate = Color(1.6, 1.4, 0.8)
	_stats.scale = Vector2(1.12, 1.12)
	tw.set_parallel(true)
	tw.tween_property(_stats, "modulate", Color.WHITE, 0.5)
	tw.tween_property(_stats, "scale", Vector2.ONE, 0.4)
# endregion


## 进化：剩余次数在 counter 里键含“剩余EP数”。总数服务端没下发，取本局见过的最大值（先手 2、后手 3）
func _update_evo(p: Dictionary, skill_name: String, can_use: bool) -> void:
	var is_evo := skill_name == "进化"
	_evo.visible = is_evo
	_skill_cost.visible = not is_evo
	if not is_evo:
		return
	var left := 0
	var counter = p.get("counter")
	if counter is Dictionary:
		for k in counter:
			if str(k).contains("剩余EP数"):
				left = int(counter[k]) if counter[k] != null else 0
	_evo.total = maxi(_evo.total, left)
	if left < _evo.left and _evo.left > 0:
		_evo.pop(left)   # 用掉一颗：那颗闪一下再熄灭
	_evo.left = left
	_evo.active = can_use
	_evo.queue_redraw()
	# 豆子占满按钮，隐藏文字、图标和底板（只留可点击区域）
	_skill.text = ""
	_skill.icon = null
	var clear := StyleBoxEmpty.new()
	for k in ["normal", "hover", "pressed", "disabled", "focus"]:
		_skill.add_theme_stylebox_override(k, clear)
	_skill.tooltip_text = "进化（剩余 %d / %d）\n" % [left, _evo.total] + _skill.tooltip_text


## 格挡：服务端 counter 里键为“🛡️格挡”的计数（主战者受到伤害时先扣格挡）
func _update_block(p: Dictionary) -> void:
	var v := 0
	var counter = p.get("counter")
	if counter is Dictionary:
		for k in counter:
			if str(k).ends_with("格挡"):
				v = int(counter[k]) if counter[k] != null else 0
	var old := block
	block = maxi(v, 0)
	_block.value = block
	_block.tooltip_text = "格挡：抵消接下来 %d 点伤害" % block
	_block.queue_redraw()
	if block == old:
		_block.visible = block > 0
		return
	if block > old:
		# 获得格挡：盾牌弹出、发金光
		_block.visible = true
		_block.scale = Vector2(0.3, 0.3) if old == 0 else Vector2(1.35, 1.35)
		_block.modulate = Color(1.8, 1.6, 1.0)
		var tw := _block.create_tween().set_parallel(true)
		tw.tween_property(_block, "scale", Vector2.ONE, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		tw.tween_property(_block, "modulate", Color.WHITE, 0.5)
		_float_small("+%d" % (block - old), Color(0.85, 0.88, 0.95))
	else:
		# 格挡吸收伤害：盾牌闪白、抖动，数字飘出；用完后碎掉消失
		_block.modulate = Color(2.2, 2.2, 2.2)
		var base := _block.position
		var tw := _block.create_tween()
		for i in 4:
			tw.tween_property(_block, "position", base + Vector2(randf_range(-5, 5), randf_range(-4, 4)), 0.04)
		tw.tween_property(_block, "position", base, 0.05)
		tw.tween_property(_block, "modulate", Color.WHITE, 0.25)
		if block == 0:
			tw.set_parallel(true)
			tw.tween_property(_block, "scale", Vector2(1.5, 1.5), 0.25)
			tw.tween_property(_block, "modulate:a", 0.0, 0.25)
			tw.set_parallel(false)
			tw.tween_callback(func():
				_block.visible = false
				_block.scale = Vector2.ONE
				_block.modulate = Color.WHITE)
		_float_small("-%d" % (old - block), Color(0.75, 0.80, 0.90))


func _float_small(text: String, color: Color) -> void:
	var l := UI.label(text, 22, color, true)
	l.add_theme_constant_override("outline_size", 7)
	l.z_index = 60
	add_child(l)
	l.reset_size()
	l.position = _block.position + Vector2(_block.size.x + 2, 4)
	var tw := l.create_tween().set_parallel(true)
	tw.tween_property(l, "position:y", l.position.y - 30, 0.8).set_ease(Tween.EASE_OUT)
	tw.tween_property(l, "modulate:a", 0.0, 0.8).set_delay(0.3)
	tw.chain().tween_callback(l.queue_free)


class BlockShield extends Control:
	var value := 0

	func _draw() -> void:
		var w := size.x
		var h := size.y
		var pts := PackedVector2Array([Vector2(2, 3), Vector2(w / 2.0, 0), Vector2(w - 2, 3), Vector2(w - 2, h * 0.5),
			Vector2(w / 2.0, h - 1), Vector2(2, h * 0.5)])
		draw_colored_polygon(pts, Color(0, 0, 0, 0.55))
		var inner := PackedVector2Array()
		var c := Vector2(w / 2.0, h * 0.42)
		for q in pts:
			inner.append(c + (q - c) * 0.9)
		draw_colored_polygon(inner, Color(0.55, 0.60, 0.68))
		var top := PackedVector2Array([inner[0], inner[1], inner[2], Vector2(inner[2].x, h * 0.3), Vector2(inner[0].x, h * 0.3)])
		draw_colored_polygon(top, Color(0.72, 0.76, 0.84))   # 上半部高光
		inner.append(inner[0])
		draw_polyline(inner, Color(0.92, 0.94, 1.0), 2.0, true)
		var f := UI.font(true)
		var t := str(value)
		var fs := 22 if value < 100 else 17
		var ts := f.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, fs)
		var pos := Vector2(w / 2.0 - ts.x / 2.0, h * 0.42 + fs * 0.36)
		draw_string_outline(f, pos, t, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, 6, Color(0.1, 0.12, 0.18))
		draw_string(f, pos, t, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, Color.WHITE)


## 影之诗式进化豆：剩余的发黄光，可用时呼吸闪烁，用掉的是暗槽
class EvoOrbs extends Control:
	var total := 0
	var left := 0
	var active := false
	var _t := 0.0
	var _pop_i := -1
	var _pop := 0.0

	func pop(i: int) -> void:
		_pop_i = i
		_pop = 1.0

	func _process(delta: float) -> void:
		if not visible:
			return
		_t += delta
		if _pop > 0.0:
			_pop = maxf(0.0, _pop - delta * 2.0)
		if active or _pop > 0.0:
			queue_redraw()

	func _draw() -> void:
		var n := maxi(total, left)
		if n <= 0:
			return
		var r := 13.0
		var gap := 10.0
		var w := n * r * 2.0 + (n - 1) * gap
		var x0 := size.x / 2.0 - w / 2.0 + r
		var cy := size.y / 2.0
		var breathe := 0.5 + 0.5 * sin(_t * 4.0)
		for i in range(n):
			var c := Vector2(x0 + i * (r * 2.0 + gap), cy)
			if i < left:
				var glow_a := (0.30 + 0.35 * breathe) if active else 0.12
				for g in range(5, 0, -1):   # 外发光：几圈渐淡的黄色
					draw_circle(c, r + g * 2.6, Color(1.0, 0.82, 0.25, glow_a / float(g + 1)))
				var body := Color(1.0, 0.80, 0.18) if active else Color(0.78, 0.62, 0.22)
				draw_circle(c, r, Color(0.45, 0.30, 0.02))
				draw_circle(c, r - 1.5, body)
				draw_circle(c + Vector2(0, r * 0.25), r * 0.62, body.darkened(0.12))
				draw_circle(c - Vector2(r * 0.32, r * 0.36), r * 0.32, Color(1, 1, 0.85, 0.85 if active else 0.5))   # 高光
			else:
				draw_circle(c, r, Color(0.06, 0.05, 0.04, 0.85))
				draw_arc(c, r - 1, 0, TAU, 24, Color(0.45, 0.38, 0.22, 0.8), 2.0, true)
				if i == _pop_i and _pop > 0.0:
					draw_circle(c, r + (1.0 - _pop) * 14.0, Color(1.0, 0.9, 0.4, _pop * 0.7))
