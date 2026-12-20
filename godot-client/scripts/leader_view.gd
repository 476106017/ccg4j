class_name LeaderView
extends Control
## 主战者面板：头像（可作为攻击/效果目标）、生命值、技能按钮、PP 宝石、牌库/墓地/手牌数、状态提示。

signal portrait_input(event: InputEvent)
signal portrait_hover(on: bool)
signal skill_pressed
signal skill_drag(started: bool, global_pos: Vector2)   ## 从技能按钮拖出去：开始 / 松手（松手位置）
signal effects_hover(on: bool, statuses: Array)   ## 鼠标移到“状态与效果”上：显示来源卡牌
signal effects_clicked(statuses: Array)   ## 点击“！”：打开大图详情，逐张查看来源卡牌

const BASE_HP_MAX := 30   ## 主战者初始生命上限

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
var _last_pp := -1            ## 上次的 PP / 上限，用来识别回合开始的“上限 +1、补满”
var _last_pp_max := -1
var _stats: HBoxContainer  ## 牌库 / 墓地 / 手牌：图标 + 数字，悬停看是哪一项
var _stat_deck: Control
var _stat_grave: Control
var _block: BlockShield       ## 血量上方的格挡盾牌（类似炉石护甲），数字是剩余可抵消的伤害
var block := 0
var _status: Panel           ## 头像右上角的“！”图标：有状态或效果时出现，悬停显示概览、点击打开大图详情
var _status_count: Panel     ## 图标右下角的小数字（多于 1 项时）
var _status_n := 0
var _status_keys := {}        ## 本局见过的效果（键见 _status_key）：只有第一次获得才播动画。
                              ## 光环类效果（质数盾等）条件满足/不满足时会反复出现、消失，不能每次都当新获得
var _status_seen := false     ## 第一次收到数据时不播动画（进对局/重连时已有的效果）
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

	# PP 只用 5 个水晶表示（不再显示“PP x/y”文字），具体数值放在悬停提示里
	_pp_label = UI.label("PP 0/0", 16, Color(0.75, 0.88, 1.0), true)
	_pp_label.visible = false
	add_child(_pp_label)
	_gems = HBoxContainer.new()
	_gems.mouse_filter = Control.MOUSE_FILTER_STOP
	_gems.position = Vector2(158, 88)
	_gems.add_theme_constant_override("separation", 4)
	add_child(_gems)

	_stats = HBoxContainer.new()
	_stats.position = Vector2(156, 112)
	_stats.add_theme_constant_override("separation", 14)
	_stats.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_stats)
	_stat_deck = _make_stat("files")
	_stat_grave = _make_stat("tombstone")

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
	# 和随从一样上色：没满血红色；满血时上限被加了绿色、被减了黄色（主战者初始上限 30）
	var hp_now := int(p.get("hp", 0))
	var hp_max := int(p.get("hpMax", 30))
	var hp_col := Color.WHITE
	if hp_now < hp_max:
		hp_col = CardView.STAT_HURT
	elif hp_max > BASE_HP_MAX:
		hp_col = CardView.STAT_BUFF
	elif hp_max < BASE_HP_MAX:
		hp_col = CardView.STAT_DEBUFF
	var hp_l := _hp.get_node("Text") as Label
	hp_l.add_theme_color_override("font_color", hp_col)
	hp_l.add_theme_color_override("font_outline_color", Color(0.10, 0.05, 0.02) if hp_col != Color.WHITE else Color(0, 0, 0, 0.85))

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
	_gems.tooltip_text = "PP %d/%d" % [pp, pp_max]
	for c in _gems.get_children():
		_gems.remove_child(c)   # 立刻移出：只 queue_free 的话本帧旧水晶还在，新水晶会被排到后面，动画位置算错
		c.queue_free()
	# 回合开始：PP 从没满变成补满（上限可能同时 +1）→ 播放补充仪式。消耗 PP 时不播
	var refill := _last_pp >= 0 and pp == pp_max and pp > _last_pp
	var max_up := _last_pp_max >= 0 and pp_max > _last_pp_max
	var old_pp := _last_pp
	var old_max := _last_pp_max
	_last_pp = pp
	_last_pp_max = pp_max
	var crystals := []
	# 固定 5 个水晶，每 5 点 PP 叠一层颜色：1~5 蓝，6~10 紫，11~15 橙，16~20 红（第 i 个水晶在 PP≥5k+i+1 时升到第 k+1 层）
	# 边框是 PP 上限对应的层，里面的亮色是当前 PP 还剩的层；一层都不剩就是暗的空水晶
	for i in range(5):
		var g := Crystal.new()
		g.tier_top = _crystal_tier(pp_max, i)
		g.tier_cur = _crystal_tier(pp, i)
		g.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		_gems.add_child(g)
		crystals.append(g)
	if refill or max_up:
		_play_refill(crystals, old_pp if refill else pp, old_max if max_up else pp_max, pp, pp_max)
	# 21 费以上：5 个都是红水晶，右边加一个“+”表示超出（具体数值看悬停提示）
	if pp_max > 20:
		var plus := UI.label("+", 22, Color(1.0, 0.4, 0.32), true)
		plus.mouse_filter = Control.MOUSE_FILTER_IGNORE
		plus.size_flags_vertical = Control.SIZE_SHRINK_CENTER
		_gems.add_child(plus)

	var over := str(leader.get("overDrawMark", "")) if leader.get("overDrawMark") != null else ""
	_set_stat(_stat_deck, int(p.get("deckCount", 0)), "牌库 %d 张\n牌库抽空时：%s" % [int(p.get("deckCount", 0)), over if over != "" else "无特殊效果"])
	_set_stat(_stat_grave, int(p.get("graveyardCount", 0)), "墓地 %d 张" % int(p.get("graveyardCount", 0)))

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
	# 新获得的主战者效果 / 状态：播放获得动画
	var fresh := []
	var seen_now := {}
	for st in statuses:
		if not (st is Dictionary):
			continue
		var skey := _status_key(st)
		# 同名的第几个（第二张同名卡给的效果算新的）
		var nth := int(seen_now.get(skey, 0))
		seen_now[skey] = nth + 1
		var k := skey + "#" + str(nth)
		if _status_seen and not _status_keys.has(k):
			fresh.append(st)
		_status_keys[k] = true
	_status_seen = true
	for i in fresh.size():
		_play_gain(fresh[i], i * 0.35, i)


# region 回合开始补充 PP 动画
## 上限 +1：新解锁的水晶弹出并扩散一圈光环；补满：用掉的水晶从左到右依次点亮
func _play_refill(crystals: Array, old_pp: int, old_max: int, pp: int, pp_max: int) -> void:
	var lit := []   # [水晶, 新层数]
	for i in crystals.size():
		var g: Crystal = crystals[i]
		var new_cur := g.tier_cur
		var old_cur := _crystal_tier(maxi(old_pp, 0), i)
		var new_top := g.tier_top
		var old_top := _crystal_tier(maxi(old_max, 0), i)
		g.pivot_offset = g.custom_minimum_size / 2.0
		if new_top > old_top:
			# 新解锁（或升了一层颜色）的水晶：先藏起来，稍后弹出
			g.tier_top = old_top
			g.tier_cur = mini(old_cur, old_top)
			g.queue_redraw()
			_pop_crystal(g, new_top, new_cur, 0.05)
		elif new_cur > old_cur:
			g.tier_cur = old_cur
			g.queue_redraw()
			lit.append([g, new_cur])
	if pp_max > old_max and old_max >= 0:
		_float_pp_text("PP上限 +%d" % (pp_max - old_max))
	for k in lit.size():
		var g: Crystal = lit[k][0]
		var cur: int = lit[k][1]
		var tw := g.create_tween()
		tw.tween_interval(0.35 + k * 0.09)
		tw.tween_callback(func():
			g.tier_cur = cur
			g.queue_redraw()
			g.modulate = Color(2.2, 2.2, 2.2))
		tw.set_parallel(true)
		tw.tween_property(g, "modulate", Color.WHITE, 0.35)
		tw.tween_property(g, "scale", Vector2(1.35, 1.35), 0.1).set_trans(Tween.TRANS_QUAD)
		tw.chain().tween_property(g, "scale", Vector2.ONE, 0.2).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


func _pop_crystal(g: Crystal, top: int, cur: int, delay: float) -> void:
	g.scale = Vector2.ZERO
	var tw := g.create_tween()
	tw.tween_interval(delay)
	tw.tween_callback(func():
		g.tier_top = top
		g.tier_cur = cur
		g.queue_redraw()
		g.modulate = Color(2.5, 2.5, 2.5)
		# 光环（等布局完成后才有正确位置）
		var ring := GainRing.new()
		ring.color = Crystal.COLORS[clampi(top - 1, 0, 3)].lightened(0.3)
		ring.position = g.position + g.size / 2.0
		ring.z_index = 60
		_gems.add_child(ring)   # 挂在水晶栏下（Node2D 不参与容器排版），用水晶的局部坐标
		var rt := ring.create_tween()
		rt.tween_method(func(r: float): ring.radius = r; ring.queue_redraw(), 6.0, 34.0, 0.5).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_CUBIC)
		rt.parallel().tween_property(ring, "modulate:a", 0.0, 0.5)
		rt.tween_callback(ring.queue_free))
	tw.tween_property(g, "scale", Vector2(1.5, 1.5), 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(g, "modulate", Color.WHITE, 0.45)
	tw.tween_property(g, "scale", Vector2.ONE, 0.2)


func _float_pp_text(text: String) -> void:
	var l := UI.label(text, 16, Color(0.6, 0.85, 1.0), true)
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	l.add_theme_color_override("font_outline_color", Color(0.02, 0.05, 0.12))
	l.add_theme_constant_override("outline_size", 5)
	l.z_index = 62
	add_child(l)
	l.reset_size()
	var start := _gems.position + Vector2(_gems.size.x + 10, -2)
	l.position = start
	l.modulate.a = 0.0
	var tw := l.create_tween()
	tw.tween_property(l, "modulate:a", 1.0, 0.15)
	tw.parallel().tween_property(l, "position:y", start.y - 22, 0.8).set_ease(Tween.EASE_OUT)
	tw.tween_interval(0.4)
	tw.tween_property(l, "modulate:a", 0.0, 0.3)
	tw.tween_callback(l.queue_free)
# endregion


# region 获得主战者效果动画
## 新的一局：清空见过的效果
func reset_status_memory() -> void:
	_status_keys = {}
	_status_seen = false
	_status_n = 0
	_last_pp = -1
	_last_pp_max = -1


## 不能用卡牌 id：服务端每次推送都复制一份来源卡，id 每次都不同
func _status_key(st: Dictionary) -> String:
	if str(st.get("type", "")) == "effect":
		return "effect:" + str(st.get("label", ""))
	return "status:" + str(st.get("key", st.get("label", "")))


## 来源卡牌在头像上方亮出，金色光环扩散，再缩小飞进右上角的效果图标；计数类状态只飘出名字
func _play_gain(st: Dictionary, delay: float, idx := 0) -> void:
	var center := portrait.position + portrait.size / 2.0
	var target := _status.position + _status.size / 2.0
	var is_effect := str(st.get("type", "")) == "effect"
	var col := Color(1.0, 0.82, 0.35) if is_effect else Color(0.75, 0.6, 1.0)

	# 光环
	var ring := GainRing.new()
	ring.color = col
	ring.position = center
	ring.z_index = 60
	ring.modulate.a = 0.0
	add_child(ring)
	var rt := ring.create_tween()
	rt.tween_interval(delay)
	rt.tween_property(ring, "modulate:a", 1.0, 0.05)
	rt.tween_method(func(r: float): ring.radius = r; ring.queue_redraw(), 40.0, 110.0, 0.55).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_CUBIC)
	rt.parallel().tween_property(ring, "modulate:a", 0.0, 0.55)
	rt.tween_callback(ring.queue_free)

	# 文字
	var label := ("获得效果：" if is_effect else "") + str(st.get("label", ""))
	var l := UI.label(label, 18, col, true)
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	l.add_theme_color_override("font_outline_color", Color(0.08, 0.04, 0.0))
	l.add_theme_constant_override("outline_size", 6)
	l.z_index = 62
	l.modulate.a = 0.0
	add_child(l)
	l.reset_size()
	var lift := idx * 26.0   # 同时获得多个时逐行错开
	l.position = Vector2(center.x - l.size.x / 2.0, center.y - 8 + lift)
	var lt := l.create_tween()
	lt.tween_interval(delay + 0.1)
	lt.tween_property(l, "modulate:a", 1.0, 0.15)
	lt.parallel().tween_property(l, "position:y", center.y - 44 + lift, 0.6).set_ease(Tween.EASE_OUT)
	lt.tween_interval(0.5)
	lt.tween_property(l, "modulate:a", 0.0, 0.35)
	lt.tween_callback(l.queue_free)

	# 来源卡牌
	var c = st.get("card")
	if not (is_effect and c is Dictionary):
		return
	var v := CardView.new((c as Dictionary).duplicate(), true)
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.z_index = 61
	v.pivot_offset = v.size / 2.0
	v.scale = Vector2(0.3, 0.3)
	v.modulate.a = 0.0
	v.position = center - v.size / 2.0 + Vector2(0, -20)
	add_child(v)
	var ct := v.create_tween()
	ct.tween_interval(delay)
	ct.set_parallel(true)
	ct.tween_property(v, "scale", Vector2(0.9, 0.9), 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	ct.tween_property(v, "modulate:a", 1.0, 0.2)
	ct.tween_property(v, "position:y", center.y - v.size.y / 2.0 - 70, 0.3).set_ease(Tween.EASE_OUT)
	ct.set_parallel(false)
	ct.tween_interval(0.45)
	ct.set_parallel(true)
	ct.tween_property(v, "position", target - v.size / 2.0, 0.35).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	ct.tween_property(v, "scale", Vector2(0.12, 0.12), 0.35).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	ct.tween_property(v, "modulate:a", 0.3, 0.35)
	ct.set_parallel(false)
	ct.tween_callback(func():
		v.queue_free()
		_status.scale = Vector2(1.6, 1.6)
		_status.create_tween().tween_property(_status, "scale", Vector2.ONE, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT))


class GainRing extends Node2D:
	var radius := 40.0
	var color := Color.WHITE

	func _draw() -> void:
		draw_arc(Vector2.ZERO, radius, 0, TAU, 48, color, 5.0, true)
		draw_arc(Vector2.ZERO, radius * 0.82, 0, TAU, 48, Color(color, 0.4), 3.0, true)
# endregion


## 第 i 个（0 起）水晶在 PP 为 n 时叠到第几层（0 = 空）
func _crystal_tier(n: int, i: int) -> int:
	if n <= i:
		return 0
	return mini(4, (n - i - 1) / 5 + 1)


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


## 一项统计：图标 + 数字，整块可以悬停看提示
func _make_stat(icon: String) -> Control:
	var box := HBoxContainer.new()
	box.mouse_filter = Control.MOUSE_FILTER_STOP
	box.add_theme_constant_override("separation", 3)
	var tr := TextureRect.new()
	tr.texture = load("res://art/icons/%s.svg" % icon)
	tr.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	tr.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	tr.custom_minimum_size = Vector2(18, 18)
	tr.modulate = Color(0.78, 0.82, 0.92)
	tr.mouse_filter = Control.MOUSE_FILTER_IGNORE
	box.add_child(tr)
	var l := UI.label("0", 15, UI.TEXT_DIM, true)
	l.name = "Num"
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	box.add_child(l)
	_stats.add_child(box)
	return box


func _set_stat(box: Control, n: int, tip: String) -> void:
	(box.get_node("Num") as Label).text = str(n)
	box.tooltip_text = tip


# region 卡牌移动动画的锚点：牌库 / 墓地图标的位置（相对战斗界面），以及到达时的闪动
func _stat_center(box: Control) -> Vector2:
	return position + _stats.position + box.position + box.size / 2.0


func deck_anchor() -> Vector2:
	return _stat_center(_stat_deck)


func grave_anchor() -> Vector2:
	return _stat_center(_stat_grave)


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


## PP 水晶：竖长六边形宝石，左右切面明暗不同，顶部高光；满的发光，用掉的变暗只留轮廓
class Crystal extends Control:
	const COLORS := [Color(0.35, 0.75, 1.0), Color(0.70, 0.42, 1.0), Color(1.0, 0.60, 0.15), Color(1.0, 0.28, 0.24)]
	var tier_top := 0   ## PP 上限对应的层（边框颜色），0 = 这个水晶还没解锁
	var tier_cur := 0   ## 当前 PP 剩下的层（填充颜色），0 = 用掉了

	func _init() -> void:
		custom_minimum_size = Vector2(16, 22)
		mouse_filter = Control.MOUSE_FILTER_IGNORE

	func _col(t: int) -> Color:
		return COLORS[clampi(t - 1, 0, 3)]

	func _draw() -> void:
		var w := size.x
		var h := size.y
		var cx := w / 2.0
		var top := Vector2(cx, 1)
		var bot := Vector2(cx, h - 1)
		var lt := Vector2(1.5, h * 0.3)
		var lb := Vector2(1.5, h * 0.7)
		var rt := Vector2(w - 1.5, h * 0.3)
		var rb := Vector2(w - 1.5, h * 0.7)
		var outline := PackedVector2Array([top, rt, rb, bot, lb, lt, top])
		if tier_top == 0:
			# 未解锁：只有一圈暗淡的虚影
			draw_colored_polygon(PackedVector2Array([top, rt, rb, bot, lb, lt]), Color(0.08, 0.10, 0.16, 0.55))
			draw_polyline(outline, Color(0.22, 0.26, 0.36, 0.8), 1.0, true)
			return
		var edge := _col(tier_top)
		if tier_cur == 0:
			# 用掉了：深色宝石 + 上限颜色的轮廓
			draw_colored_polygon(PackedVector2Array([top, rt, rb, bot, lb, lt]), Color(0.09, 0.10, 0.17))
			draw_colored_polygon(PackedVector2Array([top, Vector2(cx, h * 0.5), lt]), Color(1, 1, 1, 0.05))
			draw_polyline(outline, edge.darkened(0.35), 1.4, true)
			return
		var c := _col(tier_cur)
		# 外发光
		for g in range(3):
			var k := 1.0 + 0.18 * (g + 1)
			var glow := PackedVector2Array()
			for v in [top, rt, rb, bot, lb, lt]:
				glow.append(Vector2(cx, h / 2.0) + (v - Vector2(cx, h / 2.0)) * k)
			draw_colored_polygon(glow, Color(c.r, c.g, c.b, 0.16 / (g + 1)))
		var mid := Vector2(cx, h * 0.5)
		# 切面：左上亮、右下暗，中间一条棱
		draw_colored_polygon(PackedVector2Array([top, mid, lt]), c.lightened(0.45))
		draw_colored_polygon(PackedVector2Array([lt, mid, lb]), c.lightened(0.15))
		draw_colored_polygon(PackedVector2Array([lb, mid, bot]), c.darkened(0.15))
		draw_colored_polygon(PackedVector2Array([top, rt, mid]), c.lightened(0.2))
		draw_colored_polygon(PackedVector2Array([rt, rb, mid]), c.darkened(0.1))
		draw_colored_polygon(PackedVector2Array([rb, bot, mid]), c.darkened(0.35))
		draw_polyline(outline, edge.lightened(0.5), 1.4, true)
		# 高光小星点
		draw_circle(Vector2(cx - w * 0.16, h * 0.27), 1.6, Color(1, 1, 1, 0.9))
