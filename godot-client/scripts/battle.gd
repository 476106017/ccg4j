class_name BattleScreen
extends Control
## 对战界面
##
## 数据流：服务端每次状态变化都会推送一整张棋盘（battleInfo）。这里不自己推演规则，
## 只做“新旧两帧对比 → 播放动画”：
##   - 同一 id 的卡还在 → 移动到新位置、刷新数值（掉血/回血飘字）；
##   - 新出现的卡 → 入场动画（从牌库飞入手牌 / 从手牌落到战场 / 从对手手牌区弹出）；
##   - 消失的卡 → 破坏动画（闪红、碎裂粒子、淡出）。
##
## 操作和服务端指令（序号都从 1 开始）：
##   拖动/双击手牌      -> play::<手牌序号>         需要目标时服务端回 target，再发 play::<pref> <目标id> [<目标id2>]
##   拖动随从到目标      -> attack::<我方随从序号> <敌方随从序号，0 表示主战者>
##   技能按钮            -> skill                    需要目标时服务端回 skill，再发 skill::<目标id>
##   结束回合            -> end
##   换牌 / 发现         -> swap::<序号...> / discover::<序号>
##   投降                -> leave

signal back_to_menu
signal play_again

enum Mode { IDLE, ATTACK, TARGET, SKILL_TARGET }

const HAND_CARD := Vector2(150, 210)
const AREA_CARD := Vector2(124, 160)
const AREA_GAP := 14.0

var board: Dictionary = {}
var my_turn := false
var started := false
var game_over := false
var mode := Mode.IDLE

var my_hand_views := {}       ## id -> CardView
var my_area_views := {}       ## id -> CardView
var enemy_area_views := {}    ## id -> CardView
var enemy_hand_views: Array = []

# 选目标状态
var attacker_view: CardView = null
var target_pref := ""
var target_lists: Array = []
var target_step := 0
var target_picks: Array = []
var target_ids: Array = []    ## 当前这一步可选的 id

# 手牌拖动
var _press_view: CardView = null
var _press_pos := Vector2.ZERO
var _dragging := false
var _selected_hand: CardView = null
var _pending_play: CardView = null
var _hover_hand: CardView = null
var _arrow_from := Vector2.ZERO
# 框选群攻：在空白处拖出选框选中多张可攻击的随从，再点一个目标，依次攻击
var _box_start := Vector2.ZERO
var _boxing := false
var _box_rect: Panel
var _group: Array = []            ## 选中的攻击者 card_id
var _group_queue: Array = []      ## 待攻击的 card_id
var _group_target := 0            ## 目标随从 card_id；-1 表示对方主战者
var _group_waiting := false
# 拖出去直接指向：记下手牌/技能松手的位置，服务端要目标时如果这里正好是可选目标就直接选它
var _drop_pos := Vector2.INF
var _drop_ms := 0
var _skill_dragging := false
var auto_drop_picks := 0          ## 统计：拖到目标上直接指向的次数（自动测试用）

# 界面节点
var bg: ColorRect
var layer_board: Control
var layer_fx: Control
var layer_ui: Control
var my_leader: LeaderView
var enemy_leader: LeaderView
var end_btn: Button
var hint: Label
var preview: CardView
var _mv_me := {}        ## 本次棋盘刷新中我方各区域数量变化的“预算”：deck_in/deck_out/grave_in/grave_out/hand_in/hand_out
var _mv_enemy := {}
var _reveal: CardView = null       ## 对手刚打出的牌：先在左侧放大亮出来，再落到战场或消散
var _reveal_end := 0.0             ## 亮牌结束的时间（秒）
var _enemy_returning := 0   ## 从战场飞回对手手牌、还没在对手手牌里补上卡背的数量
var _returning := {}    ## 从战场回到我方手牌的卡：id -> 原来格子的位置
var overdraw_card: CardView        ## 我方牌库抽空时，牌库位置换成这张“超抽效果”卡（如疲劳）
var equip_preview: CardView          ## 悬停装备中的随从时，在大图旁边显示装备卡
var effects_panel: PanelContainer    ## 悬停主战者“状态与效果”时显示：状态说明 + 提供效果的卡牌
var _effects_text: Label
var _effects_row: HBoxContainer
var effects_overlay: Control          ## 点击主战者“！”打开：左边来源卡缩略图，右边选中卡的大图 + 完整描述
var _fx_title: Label
var _fx_status: Label
var _fx_thumbs: GridContainer
var _fx_big: CardView
var _fx_text: RichTextLabel
var _fx_thumb_views: Array = []
var keyword_panel: PanelContainer
var history_panel: PanelContainer  ## 悬停卡牌时大图下方显示这张卡的历史（谁让它+x/+x、获得关键词、沉默……）
var history_label: RichTextLabel
var keyword_label: RichTextLabel
var ticker: VBoxContainer
var log_panel: PanelContainer
var log_text: RichTextLabel
var log_preview: CardView      ## 战报里悬停卡名时显示的原始卡面
var _name_re: RegEx = null     ## 匹配战报里卡名的正则（按卡牌目录生成，目录变化时重建）
var _name_re_n := -1
var arrow: Line2D
var arrow_head: Polygon2D
var swap_overlay: Control
var swap_row: HBoxContainer
var swap_confirm: Button
var swap_wait: Label
var discover_overlay: Control
var choice_overlay: Control
var _choice_box: VBoxContainer
var _choice_title: Label
var _choice_view: CardView
var _choice_idx := -1
var discover_row: HBoxContainer
var result_overlay: Control
var result_title: Label
var result_text: Label
var confirm_overlay: Control
var banner: Control
var banner_label: Label
var deck_pile: Control
var enemy_deck_pile: Control          ## 右上角对手牌库卡背
var enemy_overdraw_card: CardView     ## 对手牌库抽空后换成对手的超抽效果卡
var deck_count_label: Label
var enemy_deck_count_label: Label

var turn_count := 0
var timer_label: Label
var _turn_deadline := 0.0        ## 本回合超时的时刻（秒，Time.get_ticks_msec 基准），0 表示未知
var _actions_this_turn := 0


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	_build()
	resized.connect(_relayout_all)


# region 构建界面
func _build() -> void:
	# 战场背景图（CC0，见 art/icons/CREDITS.txt），压暗并偏紫，和界面配色一致；缺图时退回菜单的着色器背景
	var bg_path := "res://art/bg/battlefield.jpg"
	if ResourceLoader.exists(bg_path):
		var bgi := TextureRect.new()
		bgi.texture = load(bg_path)
		bgi.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		bgi.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		bgi.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		bgi.mouse_filter = Control.MOUSE_FILTER_IGNORE
		bgi.modulate = Color(0.62, 0.55, 0.85)
		add_child(bgi)
		var shade := ColorRect.new()   # 上下加暗，让战场中间更亮、两端的 UI 字更清楚
		shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		shade.mouse_filter = Control.MOUSE_FILTER_IGNORE
		shade.color = Color(0.03, 0.02, 0.08, 0.35)
		add_child(shade)
	layer_board = Control.new()
	layer_board.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	layer_board.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(layer_board)

	# 两排战场的底板
	for i in 2:
		var lane := Panel.new()
		lane.name = "Lane%d" % i
		lane.mouse_filter = Control.MOUSE_FILTER_IGNORE
		lane.add_theme_stylebox_override("panel", UI.box(Color(0.02, 0.03, 0.08, 0.35), 18, Color(0.95, 0.78, 0.4, 0.18), 1))
		layer_board.add_child(lane)

	# 灵魂绑定连线：画在卡牌下面，所以比卡牌先加入
	var bind_lines := SoulBindLines.new()
	bind_lines.battle = self
	bind_lines.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bind_lines.mouse_filter = Control.MOUSE_FILTER_IGNORE
	layer_board.add_child(bind_lines)

	deck_pile = CardView.new({}, false, true)
	deck_pile.scale = Vector2(0.45, 0.45)
	deck_pile.mouse_filter = Control.MOUSE_FILTER_IGNORE
	deck_pile.rotation_degrees = 8
	layer_board.add_child(deck_pile)
	overdraw_card = _make_overdraw_card(4)
	enemy_deck_pile = CardView.new({}, false, true)
	enemy_deck_pile.scale = Vector2(0.45, 0.45)
	enemy_deck_pile.mouse_filter = Control.MOUSE_FILTER_IGNORE
	enemy_deck_pile.rotation_degrees = -8
	layer_board.add_child(enemy_deck_pile)
	enemy_overdraw_card = _make_overdraw_card(-4)
	deck_count_label = _make_deck_count()
	enemy_deck_count_label = _make_deck_count()

	enemy_leader = LeaderView.new(true)
	layer_board.add_child(enemy_leader)
	my_leader = LeaderView.new(false)
	layer_board.add_child(my_leader)
	enemy_leader.portrait_input.connect(_on_leader_input.bind(true))
	my_leader.portrait_input.connect(_on_leader_input.bind(false))
	my_leader.skill_pressed.connect(_on_skill_pressed)
	my_leader.skill_drag.connect(_on_skill_drag)
	enemy_leader.effects_hover.connect(_on_leader_effects_hover.bind(true))
	my_leader.effects_hover.connect(_on_leader_effects_hover.bind(false))
	enemy_leader.effects_clicked.connect(_open_effects_detail.bind(true))
	my_leader.effects_clicked.connect(_open_effects_detail.bind(false))

	layer_fx = Control.new()
	layer_fx.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	layer_fx.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(layer_fx)

	arrow = Line2D.new()
	arrow.width = 16
	arrow.texture_mode = Line2D.LINE_TEXTURE_STRETCH
	arrow.material = UI.shader_material("res://shaders/arrow.gdshader")
	arrow.begin_cap_mode = Line2D.LINE_CAP_ROUND
	arrow.visible = false
	arrow.z_index = 50
	layer_fx.add_child(arrow)
	arrow_head = Polygon2D.new()
	arrow_head.polygon = PackedVector2Array([Vector2(0, -16), Vector2(30, 0), Vector2(0, 16)])
	arrow_head.color = Color(1.0, 0.55, 0.3)
	arrow_head.visible = false
	arrow_head.z_index = 51
	layer_fx.add_child(arrow_head)

	layer_ui = Control.new()
	layer_ui.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	layer_ui.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(layer_ui)

	end_btn = Button.new()
	end_btn.focus_mode = Control.FOCUS_NONE
	end_btn.size = Vector2(150, 150)
	end_btn.pivot_offset = end_btn.size / 2.0
	end_btn.add_theme_font_override("font", UI.font(true))
	end_btn.add_theme_font_size_override("font_size", 24)
	end_btn.pressed.connect(_on_end_pressed)
	layer_ui.add_child(end_btn)
	timer_label = UI.label("", 20, UI.TEXT_DIM, true)
	timer_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	timer_label.size = Vector2(180, 30)
	layer_ui.add_child(timer_label)

	hint = UI.label("", 20, Color(1, 0.9, 0.7), true)
	hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	layer_ui.add_child(hint)

	var top_bar := HBoxContainer.new()
	top_bar.name = "TopBar"
	top_bar.add_theme_constant_override("separation", 8)
	layer_ui.add_child(top_bar)
	var log_btn := UI.button("日志", false, 16)
	log_btn.custom_minimum_size = Vector2(76, 38)
	log_btn.pressed.connect(func():
		log_panel.visible = not log_panel.visible
		if log_panel.visible:
			# 打开日志时直接显示最新的内容
			await get_tree().process_frame
			log_text.scroll_to_line(maxi(log_text.get_line_count() - 1, 0)))
	top_bar.add_child(log_btn)
	var surrender := UI.button("投降", false, 16)
	surrender.custom_minimum_size = Vector2(76, 38)
	surrender.pressed.connect(func(): confirm_overlay.visible = true)
	top_bar.add_child(surrender)

	ticker = VBoxContainer.new()
	ticker.mouse_filter = Control.MOUSE_FILTER_IGNORE
	ticker.add_theme_constant_override("separation", 2)
	layer_ui.add_child(ticker)

	log_panel = PanelContainer.new()
	log_panel.add_theme_stylebox_override("panel", _panel_box())
	log_panel.visible = false
	log_text = RichTextLabel.new()
	log_text.bbcode_enabled = true
	log_text.scroll_following = true   # 日志开着时有新内容自动滚到底
	log_text.add_theme_font_override("normal_font", UI.font())
	log_text.add_theme_font_size_override("normal_font_size", 14)
	log_text.add_theme_color_override("default_color", UI.TEXT)
	log_text.meta_underlined = false
	log_text.meta_hover_started.connect(_on_log_card_hover)
	log_text.meta_hover_ended.connect(func(_m): log_preview.visible = false)
	log_panel.add_child(log_text)
	layer_ui.add_child(log_panel)
	log_preview = CardView.new({"name": ""}, false)
	log_preview.mouse_filter = Control.MOUSE_FILTER_IGNORE
	log_preview.visible = false
	log_preview.z_index = 97
	layer_ui.add_child(log_preview)

	preview = CardView.new({"name": ""}, false)
	preview.mouse_filter = Control.MOUSE_FILTER_IGNORE
	preview.scale = Vector2(1.35, 1.35)
	preview.pivot_offset = Vector2.ZERO
	preview.visible = false
	preview.z_index = 95
	layer_ui.add_child(preview)
	equip_preview = CardView.new({"name": ""}, false)
	equip_preview.mouse_filter = Control.MOUSE_FILTER_IGNORE
	equip_preview.visible = false
	equip_preview.z_index = 95
	layer_ui.add_child(equip_preview)
	_build_effects_panel()
	keyword_panel = PanelContainer.new()
	keyword_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	keyword_panel.add_theme_stylebox_override("panel", _panel_box())
	keyword_panel.visible = false
	keyword_panel.z_index = 95
	keyword_label = RichTextLabel.new()
	keyword_label.bbcode_enabled = true
	keyword_label.fit_content = true
	keyword_label.custom_minimum_size = Vector2(250, 0)
	keyword_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	keyword_label.add_theme_font_override("normal_font", UI.font())
	keyword_label.add_theme_font_override("bold_font", UI.font(true))
	keyword_label.add_theme_font_size_override("normal_font_size", 14)
	keyword_label.add_theme_font_size_override("bold_font_size", 14)
	keyword_panel.add_child(keyword_label)
	layer_ui.add_child(keyword_panel)
	history_panel = PanelContainer.new()
	history_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	history_panel.add_theme_stylebox_override("panel", _panel_box())
	history_panel.visible = false
	history_panel.z_index = 95
	history_label = RichTextLabel.new()
	history_label.bbcode_enabled = true
	history_label.fit_content = true
	history_label.custom_minimum_size = Vector2(CardView.FULL_SIZE.x + 40, 0)
	history_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	history_label.add_theme_font_override("normal_font", UI.font())
	history_label.add_theme_font_override("bold_font", UI.font(true))
	history_label.add_theme_font_size_override("normal_font_size", 13)
	history_label.add_theme_font_size_override("bold_font_size", 13)
	history_panel.add_child(history_label)
	layer_ui.add_child(history_panel)

	banner = Control.new()
	banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
	banner.visible = false
	var band := Panel.new()
	band.name = "Band"
	band.mouse_filter = Control.MOUSE_FILTER_IGNORE
	band.add_theme_stylebox_override("panel", UI.box(Color(0.03, 0.03, 0.08, 0.8), 0, UI.GOLD, 0))
	banner.add_child(band)
	banner_label = UI.label("", 64, UI.GOLD, true)
	banner_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	banner_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	banner_label.add_theme_constant_override("outline_size", 10)
	banner.add_child(banner_label)
	layer_ui.add_child(banner)

	_build_swap()
	_build_discover()
	_build_choice()
	_build_effects_detail()
	_build_result()
	_build_confirm()
	_set_end_button()
	_relayout_all()


func _panel_box() -> StyleBoxFlat:
	var s := UI.box(UI.PANEL, 12, Color(0.95, 0.78, 0.4, 0.45), 1, 12, Color(0, 0, 0, 0.5))
	s.set_content_margin_all(12)
	return s


func _overlay() -> Control:
	var o := ColorRect.new()
	o.color = Color(0.01, 0.01, 0.04, 0.78)
	o.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	o.mouse_filter = Control.MOUSE_FILTER_STOP
	o.visible = false
	o.z_index = 100   # 手牌用了 z_index 排序，遮罩要盖在它们上面
	layer_ui.add_child(o)
	return o


func _centered_box(parent: Control) -> VBoxContainer:
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	parent.add_child(center)
	var v := VBoxContainer.new()
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	v.add_theme_constant_override("separation", 22)
	center.add_child(v)
	return v


func _build_swap() -> void:
	swap_overlay = _overlay()
	var v := _centered_box(swap_overlay)
	var t := UI.label("选择要替换的手牌", 34, UI.GOLD, true)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t)
	var sub := UI.label("点击卡牌标记替换，再点一次取消", 18, UI.TEXT_DIM)
	sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(sub)
	swap_row = HBoxContainer.new()
	swap_row.alignment = BoxContainer.ALIGNMENT_CENTER
	swap_row.add_theme_constant_override("separation", 26)
	swap_row.custom_minimum_size = Vector2(0, 300)
	v.add_child(swap_row)
	swap_confirm = UI.button("确定", true, 24)
	swap_confirm.custom_minimum_size = Vector2(220, 56)
	swap_confirm.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	swap_confirm.pressed.connect(confirm_swap)
	v.add_child(swap_confirm)
	swap_wait = UI.label("等待对手换牌……", 22, UI.TEXT_DIM)
	swap_wait.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	swap_wait.visible = false
	v.add_child(swap_wait)


func _build_discover() -> void:
	discover_overlay = _overlay()
	var v := _centered_box(discover_overlay)
	var t := UI.label("发现：选择一张卡牌", 34, UI.GOLD, true)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t)
	discover_row = HBoxContainer.new()
	discover_row.alignment = BoxContainer.ALIGNMENT_CENTER
	discover_row.add_theme_constant_override("separation", 30)
	discover_row.custom_minimum_size = Vector2(0, 300)
	v.add_child(discover_row)


## 抉择弹窗：带 choices 的手牌打出前先选效果
func _build_effects_detail() -> void:
	effects_overlay = _overlay()
	# 点暗处或右键关闭
	effects_overlay.gui_input.connect(func(e: InputEvent):
		if e is InputEventMouseButton and e.pressed and e.button_index in [MOUSE_BUTTON_LEFT, MOUSE_BUTTON_RIGHT]:
			effects_overlay.visible = false)
	var v := _centered_box(effects_overlay)
	v.add_theme_constant_override("separation", 14)
	_fx_title = UI.label("", 30, UI.GOLD, true)
	_fx_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(_fx_title)
	_fx_status = UI.label("", 16, UI.TEXT, false)
	_fx_status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_fx_status.custom_minimum_size = Vector2(900, 0)
	v.add_child(_fx_status)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 26)
	v.add_child(row)
	# 左：来源卡缩略图（多了可以滚动），点一张就在右边放大
	var scroll := ScrollContainer.new()
	scroll.custom_minimum_size = Vector2(CardView.FULL_SIZE.x * 0.6 * 2 + 30, CardView.FULL_SIZE.y * 1.6)
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	row.add_child(scroll)
	_fx_thumbs = GridContainer.new()
	_fx_thumbs.columns = 2
	_fx_thumbs.add_theme_constant_override("h_separation", 10)
	_fx_thumbs.add_theme_constant_override("v_separation", 10)
	scroll.add_child(_fx_thumbs)
	# 中：选中卡的大图
	var big_holder := Control.new()
	big_holder.mouse_filter = Control.MOUSE_FILTER_IGNORE
	big_holder.custom_minimum_size = CardView.FULL_SIZE * 1.6
	row.add_child(big_holder)
	_fx_big = CardView.new({"name": ""}, false)
	_fx_big.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_fx_big.pivot_offset = Vector2.ZERO
	_fx_big.scale = Vector2(1.6, 1.6)
	big_holder.add_child(_fx_big)
	# 右：完整描述，和大图等高，超出时用滚轮滚动（鼠标在详情任意位置都可以滚）
	var text_panel := PanelContainer.new()
	text_panel.add_theme_stylebox_override("panel", _panel_box())
	text_panel.custom_minimum_size = Vector2(380, CardView.FULL_SIZE.y * 1.6)
	text_panel.size_flags_vertical = Control.SIZE_SHRINK_BEGIN
	row.add_child(text_panel)
	_fx_text = RichTextLabel.new()
	_fx_text.bbcode_enabled = true
	_fx_text.fit_content = false
	_fx_text.scroll_active = true
	_fx_text.custom_minimum_size = Vector2(380, CardView.FULL_SIZE.y * 1.6 - 24)
	_fx_text.add_theme_font_size_override("normal_font_size", 17)
	_fx_text.add_theme_font_size_override("bold_font_size", 17)
	text_panel.add_child(_fx_text)
	effects_overlay.gui_input.connect(_on_fx_wheel)
	var close := UI.button("关闭", false, 18)
	close.pressed.connect(func(): effects_overlay.visible = false)
	close.custom_minimum_size = Vector2(180, 0)
	close.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	v.add_child(close)


## 点击主战者的“！”：列出状态说明，来源卡逐张放大查看
func _open_effects_detail(statuses: Array, enemy: bool) -> void:
	if statuses.is_empty():
		return
	effects_panel.visible = false
	for c in _fx_thumbs.get_children():
		c.queue_free()
	_fx_thumb_views = []
	_fx_title.text = "%s主战者的状态与效果" % ("对方" if enemy else "我方")
	var lines := []
	var cards := []
	for st in statuses:
		if not (st is Dictionary):
			continue
		if st.get("type") == "status":
			lines.append("%s ×%s：%s" % [str(st.get("label", "")), str(int(st.get("value", 0))), str(st.get("description", ""))])
		elif st.get("card") is Dictionary:
			cards.append(st.get("card"))
		else:
			lines.append("效果：" + str(st.get("label", "")))
	_fx_status.text = "\n".join(lines)
	_fx_status.visible = not lines.is_empty()
	var s := 0.6
	for card in cards:
		var holder := Control.new()
		holder.custom_minimum_size = CardView.FULL_SIZE * s
		holder.mouse_filter = Control.MOUSE_FILTER_STOP
		holder.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
		var t := CardView.new(card, false)
		t.mouse_filter = Control.MOUSE_FILTER_IGNORE
		t.pivot_offset = Vector2.ZERO
		t.scale = Vector2(s, s)
		holder.add_child(t)
		var idx := _fx_thumb_views.size()
		holder.gui_input.connect(func(e: InputEvent):
			if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
				_select_effect_card(idx))
		holder.mouse_entered.connect(func(): _select_effect_card(idx))
		_fx_thumbs.add_child(holder)
		_fx_thumb_views.append(t)
	var has_cards := not cards.is_empty()
	_fx_big.get_parent().visible = has_cards
	_fx_text.get_parent().visible = has_cards
	_fx_thumbs.get_parent().visible = has_cards
	if has_cards:
		_select_effect_card(0)
	effects_overlay.visible = true


## 详情里的滚轮：滚动右侧完整描述（左侧缩略图列表自己会滚，不经过这里）
func _on_fx_wheel(event: InputEvent) -> void:
	var d := CardView.wheel_dir(event)
	if d == 0 or not _fx_text.is_visible_in_tree():
		return
	var vs := _fx_text.get_v_scroll_bar()
	vs.value = clampf(vs.value + d * 40.0, 0.0, maxf(0.0, vs.max_value - vs.page))
	_fx_big.scroll_desc(d)
	effects_overlay.accept_event()


func _select_effect_card(i: int) -> void:
	if i < 0 or i >= _fx_thumb_views.size():
		return
	for j in _fx_thumb_views.size():
		(_fx_thumb_views[j] as CardView).set_highlight("target" if j == i else "")
	var card: Dictionary = (_fx_thumb_views[i] as CardView).data
	_fx_big.set_card(card)
	_fx_big.set_highlight("")
	_fx_text.text = "[b][color=#f5c862]%s[/color][/b]\n%s" % [str(card.get("name", "")), _fx_big.description_bbcode()]
	_fx_text.scroll_to_line(0)


func _build_choice() -> void:
	choice_overlay = _overlay()
	var v := _centered_box(choice_overlay)
	_choice_title = UI.label("抉择", 34, UI.GOLD, true)
	_choice_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(_choice_title)
	_choice_box = VBoxContainer.new()
	_choice_box.add_theme_constant_override("separation", 14)
	_choice_box.custom_minimum_size = Vector2(460, 0)
	v.add_child(_choice_box)
	var cancel := UI.button("取消", false, 18)
	cancel.pressed.connect(cancel_choice)
	v.add_child(cancel)


func _show_choice(v: CardView, idx: int, choices: Array) -> void:
	for c in _choice_box.get_children():
		c.queue_free()
	_choice_view = v
	_choice_idx = idx
	_choice_title.text = "抉择：" + str(v.data.get("name", ""))
	var me = board.get("me")
	var pp := int(me.get("ppNum", 0)) if me is Dictionary else 0
	var cost := int(v.data.get("cost", 0))
	var re := RegEx.create_from_string("额外消耗(\\d+)PP")
	for i in choices.size():
		var text := str(choices[i])
		var b := UI.button("%d. %s" % [i + 1, text], true, 20)
		var m := re.search(text)
		if m != null and pp < cost + int(m.get_string(1)):
			b.disabled = true
			b.tooltip_text = "PP 不足"
		var n := i + 1
		b.pressed.connect(func(): choose_choice(n))
		_choice_box.add_child(b)
	choice_overlay.visible = true


func choose_choice(n: int) -> void:
	if not choice_overlay.visible or _choice_view == null:
		return
	choice_overlay.visible = false
	var v := _choice_view
	_choice_view = null
	_send_play(v, _choice_idx, " s%d" % n)


func cancel_choice() -> void:
	choice_overlay.visible = false
	_choice_view = null
	_layout_hand(true)


func _build_result() -> void:
	result_overlay = _overlay()
	var v := _centered_box(result_overlay)
	result_title = UI.label("胜利", 110, UI.GOLD, true)
	result_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	result_title.add_theme_constant_override("outline_size", 14)
	result_title.pivot_offset = Vector2(200, 70)
	v.add_child(result_title)
	result_text = UI.label("", 24, UI.TEXT)
	result_text.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(result_text)
	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 24)
	v.add_child(row)
	var again := UI.button("再来一局", true, 22)
	again.name = "Again"
	again.custom_minimum_size = Vector2(200, 56)
	again.pressed.connect(func(): play_again.emit())
	row.add_child(again)
	var back := UI.button("返回菜单", false, 22)
	back.name = "Back"
	back.custom_minimum_size = Vector2(200, 56)
	back.pressed.connect(func(): back_to_menu.emit())
	row.add_child(back)


func _build_confirm() -> void:
	confirm_overlay = _overlay()
	var v := _centered_box(confirm_overlay)
	var t := UI.label("确定要投降吗？", 32, UI.TEXT, true)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t)
	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 24)
	v.add_child(row)
	var yes := UI.button("投降", true, 22)
	yes.custom_minimum_size = Vector2(160, 52)
	yes.pressed.connect(func():
		confirm_overlay.visible = false
		Net.send("leave"))
	row.add_child(yes)
	var no := UI.button("继续对战", false, 22)
	no.custom_minimum_size = Vector2(160, 52)
	no.pressed.connect(func(): confirm_overlay.visible = false)
	row.add_child(no)
# endregion


# region 布局
func _w() -> float:
	return size.x


func _h() -> float:
	return size.y


## 战场两排的左右边界：左边只留一点边距（主战者在上下角，不占中间高度），右边让出结束回合按钮
func _lane_left() -> float:
	return 30.0


func _lane_right() -> float:
	return _w() - 228.0


func _board_cx() -> float:
	return (_lane_left() + _lane_right()) * 0.5


## 手牌和对手手牌仍按原来的中心排列，避免压到左下角的主战者信息
func _hand_cx() -> float:
	return _w() * 0.5 + 40.0


func _enemy_row_y() -> float:
	return _h() * 0.335


func _my_row_y() -> float:
	return _h() * 0.585


func _area_slot(i: int, n: int, row_y: float) -> Vector2:
	var step := AREA_CARD.x + AREA_GAP
	var avail := _lane_right() - _lane_left() - 40.0
	if n > 1 and step * (n - 1) + AREA_CARD.x > avail:
		step = (avail - AREA_CARD.x) / float(n - 1)
	var x := _board_cx() + (i - (n - 1) / 2.0) * step - AREA_CARD.x / 2.0
	return Vector2(x, row_y - AREA_CARD.y / 2.0)


## 手牌呈扇形排列，返回 [位置, 角度]
func _hand_slot(i: int, n: int) -> Array:
	var step := HAND_CARD.x - 14.0
	var max_w := minf(_w() - 760.0, 980.0)
	if n > 1 and step * (n - 1) > max_w - HAND_CARD.x:
		step = (max_w - HAND_CARD.x) / float(n - 1)
	var off := i - (n - 1) / 2.0
	var x := _hand_cx() + off * step - HAND_CARD.x / 2.0
	var y := _h() - HAND_CARD.y + 30.0 + absf(off) * absf(off) * 2.6
	return [Vector2(x, y), off * 2.6]


func _enemy_hand_slot(i: int, n: int) -> Vector2:
	var step := 52.0
	var x := _hand_cx() + (i - (n - 1) / 2.0) * step - HAND_CARD.x * 0.42 / 2.0
	return Vector2(x, -46)


func _relayout_all() -> void:
	if layer_board == null:
		return
	var lane0 := layer_board.get_node("Lane0") as Panel
	var lane1 := layer_board.get_node("Lane1") as Panel
	var lane_w := _lane_right() - _lane_left()
	lane0.position = Vector2(_board_cx() - lane_w / 2.0, _enemy_row_y() - 96)
	lane0.size = Vector2(lane_w, 192)
	lane1.position = Vector2(_board_cx() - lane_w / 2.0, _my_row_y() - 96)
	lane1.size = Vector2(lane_w, 192)
	enemy_leader.position = Vector2(34, 28)
	my_leader.position = Vector2(34, _h() - 190)
	end_btn.position = Vector2(_w() - 196, _h() * 0.46 - 75)
	timer_label.position = Vector2(_w() - 211, _h() * 0.46 + 82)
	deck_pile.position = Vector2(_w() - 150, _h() * 0.46 + 110)
	overdraw_card.position = deck_pile.position + deck_pile.size / 2.0 - overdraw_card.size / 2.0
	enemy_deck_pile.position = Vector2(_w() - 150, _h() * 0.46 - 300)
	enemy_overdraw_card.position = enemy_deck_pile.position + enemy_deck_pile.size / 2.0 - enemy_overdraw_card.size / 2.0
	for pair in [[deck_pile, deck_count_label], [enemy_deck_pile, enemy_deck_count_label]]:
		var pile: Control = pair[0]
		# 卡牌以中心为缩放原点：实际中心 = position + FULL_SIZE/2，实际高度 = FULL_SIZE.y * scale
		var c := pile.position + CardView.FULL_SIZE / 2.0
		(pair[1] as Label).position = Vector2(c.x - 75, c.y + CardView.FULL_SIZE.y * pile.scale.y / 2.0 + 8)
	hint.position = Vector2(_board_cx() - 300, _h() * 0.46 - 16)
	hint.size = Vector2(600, 32)
	var bar := layer_ui.get_node("TopBar") as HBoxContainer
	bar.position = Vector2(_w() - 180, 18)
	# 滚动战报放在右侧结束回合按钮上方那一栏，不压战场
	ticker.position = Vector2(_w() - 214, 70)
	ticker.size = Vector2(200, _h() * 0.46 - 160)
	log_panel.position = Vector2(_w() - 420, 66)
	log_panel.size = Vector2(400, _h() * 0.46 - 100)
	preview.position = Vector2(30, _h() * 0.5 - 142)
	keyword_panel.position = Vector2(240, _h() * 0.5 - 142)
	equip_preview.position = Vector2(240, _h() * 0.5 - 142)
	var band := banner.get_node("Band") as Panel
	banner.position = Vector2(0, _h() * 0.46 - 60)
	banner.size = Vector2(_w(), 120)
	band.size = banner.size
	banner_label.size = banner.size
	banner.pivot_offset = banner.size / 2.0
	_layout_area(board.get("me", {}).get("area", []) if board.get("me") is Dictionary else [], my_area_views, _my_row_y(), false)
	_layout_area(board.get("enemy", {}).get("area", []) if board.get("enemy") is Dictionary else [], enemy_area_views, _enemy_row_y(), false)
	_layout_hand(false)
	_layout_enemy_hand(false)
# endregion


# region 消息处理
func on_message(channel: String, data: Variant) -> void:
	match channel:
		"swap":
			_show_swap(data if data is Array else [])
		"swapOver":
			swap_overlay.visible = false
			started = true
		"battleInfo":
			if data is Dictionary:
				_apply_board(data)
		"yourTurn":
			my_turn = true
			turn_count += 1
			_actions_this_turn = 0
			_cancel_mode()
			_show_banner("你的回合", UI.GOLD)
			_set_end_button()
			_update_highlights()
		"enemyTurn":
			my_turn = false
			_cancel_mode()
			_show_banner("对手回合", Color(0.85, 0.55, 0.55))
			_set_end_button()
			_update_highlights()
			_update_highlights()
		"target":
			if data is Dictionary:
				_enter_target_mode(str(data.get("pref", "")), data.get("targetLists", []), Mode.TARGET)
		"skill":
			if data is Array:
				_enter_target_mode("", [data], Mode.SKILL_TARGET)
		"discover":
			_show_discover(data if data is Array else [])
		"msg":
			var text := str(data)
			# 服务端每回合开始发“倒计时N秒！”，据此在结束回合按钮下显示剩余时间
			if text.begins_with("倒计时") and text.contains("秒"):
				var sec := text.trim_prefix("倒计时").get_slice("秒", 0)
				if sec.is_valid_int():
					_turn_deadline = Time.get_ticks_msec() / 1000.0 + int(sec)
				return
			_log(text, false)
			_maybe_enemy_attack(text)
			_maybe_enemy_play(text)
			_maybe_burial(text)
			_maybe_hand_fx(text)
			_maybe_deck_buff(text)
		"borderland-invaded":
			_show_banner("被猎杀者入侵！", Color(1, 0.4, 0.35))
			_log(str(data), true)
		"warn":
			var w := str(data)
			# 服务端在发 target/skill 目标列表时会顺带发一条“请指定目标……”的文字说明，界面已经高亮目标，不用再提示
			if w.begins_with("请指定目标"):
				return
			_log(w, true)
			if mode == Mode.IDLE:
				_restore_pending()
		"alert":
			_show_result(str(data))
# endregion


# region 棋盘同步与动画
func reset() -> void:
	Catalog.ensure_loaded()   # 对手亮牌时按卡名查卡面（不等待）
	if _reveal != null and is_instance_valid(_reveal):
		_reveal.queue_free()
	_reveal = null
	for d in [my_hand_views, my_area_views, enemy_area_views]:
		for v in d.values():
			v.queue_free()
		d.clear()
	for v in enemy_hand_views:
		v.queue_free()
	enemy_hand_views.clear()
	board = {}
	my_leader.reset_status_memory()
	enemy_leader.reset_status_memory()
	_turn_deadline = 0.0
	my_turn = false
	started = false
	game_over = false
	turn_count = 0
	mode = Mode.IDLE
	attacker_view = null
	_pending_play = null
	_selected_hand = null
	_press_view = null
	_dragging = false
	log_text.clear()
	for c in ticker.get_children():
		c.queue_free()
	swap_overlay.visible = false
	discover_overlay.visible = false
	choice_overlay.visible = false
	result_overlay.visible = false
	confirm_overlay.visible = false
	effects_overlay.visible = false
	preview.visible = false
	equip_preview.visible = false
	keyword_panel.visible = false
	history_panel.visible = false
	_hide_arrow()
	hint.text = ""
	_set_end_button()


func _apply_board(new_board: Dictionary) -> void:
	var old := board
	var equips_before := _snapshot_equips()
	board = new_board
	var me: Dictionary = new_board.get("me", {})
	var enemy: Dictionary = new_board.get("enemy", {})
	my_leader.set_player(me)
	enemy_leader.set_player(enemy)
	_update_overdraw(me, deck_pile, overdraw_card, deck_count_label)
	_update_overdraw(enemy, enemy_deck_pile, enemy_overdraw_card, enemy_deck_count_label)
	_plan_moves(old, new_board)
	# 先记下离开手牌的卡的位置，从手牌落到战场时要从这里飞出
	var hand_ids := _ids(me.get("hand", []))
	var leaving_hand := {}
	for id in my_hand_views.keys():
		if not hand_ids.has(id):
			leaving_hand[id] = my_hand_views[id]
	_sync_area(me.get("area", []), my_area_views, _my_row_y(), false, leaving_hand, old)
	_sync_area(enemy.get("area", []), enemy_area_views, _enemy_row_y(), true, {}, old)
	_play_equip_breaks(equips_before, new_board)
	# 离开手牌但没有上场的：法术、洗回牌库、被弃掉的牌
	for id in leaving_hand.keys():
		var v: CardView = leaving_hand[id]
		my_hand_views.erase(id)
		if v == _pending_play or v == _selected_hand:
			_cast_away(v)
		elif _take(_mv_me, "deck_in"):
			_fly_view(v, _deck_center(false), func(): _pulse_deck(false))
		elif _take(_mv_me, "grave_in"):
			_fly_view(v, my_leader.grave_anchor(), my_leader.pulse_stats)
		else:
			_fade_away(v)
		if v == _pending_play:
			_pending_play = null
		if v == _selected_hand:
			_selected_hand = null
	_sync_hand(me.get("hand", []))
	_sync_enemy_hand((enemy.get("hand", []) as Array).size() if enemy.get("hand") is Array else 0)
	_leftover_moves()
	_leader_hp_fx(old, new_board)
	_update_highlights()
	_group_after_board()
	_drop_pos = Vector2.INF   # 已经结算完了，松手位置作废


func _make_overdraw_card(rot: float) -> CardView:
	var c := CardView.new({"name": ""}, false)
	c.scale = Vector2(0.6, 0.6)
	c.rotation_degrees = rot
	c.visible = false
	c.mouse_entered.connect(func(): _show_preview(c.data))
	c.mouse_exited.connect(func():
		preview.visible = false
		keyword_panel.visible = false
		history_panel.visible = false
		equip_preview.visible = false)
	layer_board.add_child(c)
	return c


func _make_deck_count() -> Label:
	var l := UI.label("", 15, Color(0.85, 0.85, 0.95), true)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.custom_minimum_size = Vector2(150, 0)
	l.add_theme_constant_override("outline_size", 6)
	l.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.85))
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	layer_board.add_child(l)
	return l


## 牌库为 0：牌库卡背换成“超抽效果”卡，写明再抽牌会发生什么（主战者的 overDrawMark，如疲劳伤害）。双方各一套
func _update_overdraw(p: Dictionary, pile: Control, card: CardView, count: Label) -> void:
	if not p.has("deckCount"):
		return
	var n := int(p.get("deckCount", 0))
	var empty := n <= 0
	var was := card.visible
	pile.visible = not empty
	card.visible = empty
	count.text = "牌库 %d" % n
	count.visible = not empty   # 空了以后超抽卡上已经写着“牌库已空”
	if not empty:
		return
	var leader: Dictionary = p.get("leader", {}) if p.get("leader") is Dictionary else {}
	var mark := str(leader.get("overDrawMark", "")).strip_edges() if leader.get("overDrawMark") != null else ""
	if mark == "":
		mark = "无特殊效果"
	card.set_card({"name": "牌库已空", "TYPE": "超抽效果", "cost": 0, "rarity": "BRONZE", "job": "",
		"race": [], "keywords": [], "mark": "再抽牌时：" + mark, "overdraw": true})
	card.set_highlight("target")   # 红色呼吸光，提醒牌库已空
	if not was:
		card.scale = Vector2(0.2, 0.2)
		card.create_tween().tween_property(card, "scale", Vector2(0.6, 0.6), 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


# region 对手亮牌
## 服务端在对手出牌时发“对手名使用了卡名”。从对手手牌位置飞出一张大卡在左侧停留，
## 随从/护符等随后的棋盘推送落到战场；法术停留后化为光点
func _maybe_enemy_play(text: String) -> void:
	var en = board.get("enemy")
	if not (en is Dictionary):
		return
	var who := str(en.get("name", ""))
	if who == "" or not text.begins_with(who + "使用了") or text.contains("的主战者技能"):
		return
	var card_name := text.trim_prefix(who + "使用了").strip_edges()
	var card: Dictionary = (Catalog.by_name[card_name] as Dictionary).duplicate() if Catalog.by_name.has(card_name) else {"name": card_name, "TYPE": "SPELL", "mark": ""}
	_show_reveal(card)


## from：飞出的起点（中心坐标），对手默认从对手手牌位置；hold：停留时间
func _show_reveal(card: Dictionary, from := Vector2.INF, hold := 1.25, start_scale := 0.4) -> void:
	if _reveal != null and is_instance_valid(_reveal):
		_dismiss_reveal(_reveal)
	if from == Vector2.INF:
		from = Vector2(_hand_cx(), -40)
	var v := CardView.new(card, false)
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.pivot_offset = v.size / 2.0
	v.z_index = 90
	var target := Vector2(_lane_left() + 150, _h() * 0.46) - v.size / 2.0
	v.position = from - v.size / 2.0
	v.scale = Vector2(start_scale, start_scale)
	v.rotation_degrees = 12
	layer_fx.add_child(v)
	_reveal = v
	_reveal_end = Time.get_ticks_msec() / 1000.0 + 0.32 + hold
	var tw := v.create_tween().set_parallel(true)
	tw.tween_property(v, "position", target, 0.32).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tw.tween_property(v, "scale", Vector2(1.45, 1.45), 0.32).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(v, "rotation_degrees", 0.0, 0.32)
	tw.chain().tween_callback(func(): _burst(target + v.size / 2.0, Color(1.0, 0.85, 0.5), 22))
	# 没有对应随从落地（法术，或亮牌后棋盘没推送）时，到时间自己消散
	tw.chain().tween_interval(hold)
	tw.chain().tween_callback(func():
		if _reveal == v:
			_reveal = null
			_dismiss_reveal(v))


func _dismiss_reveal(v: CardView) -> void:
	if not is_instance_valid(v) or v.get_meta("dismissed", false):
		return
	v.set_meta("dismissed", true)
	var c := v.position + v.size / 2.0
	var tw := v.create_tween().set_parallel(true)
	tw.tween_property(v, "scale", v.scale * 1.15, 0.25)
	tw.tween_property(v, "modulate", Color(2, 2, 2, 0), 0.25)
	tw.chain().tween_callback(func():
		_burst(c, Color(0.6, 0.8, 1.0), 26)
		v.queue_free())


## 亮出的随从：亮牌结束后，从亮牌的位置缩小落到格子
func _land_after_reveal(v2: CardView, slot: Vector2) -> void:
	var rv := _reveal
	_reveal = null
	v2.visible = false
	var wait := maxf(_reveal_end - Time.get_ticks_msec() / 1000.0, 0.0)
	var tw := v2.create_tween()
	tw.tween_interval(wait)
	tw.tween_callback(func():
		if is_instance_valid(rv):
			v2.position = rv.position + (rv.size - AREA_CARD) / 2.0
			rv.queue_free()
		v2.scale = Vector2(1.3, 1.3)
		v2.visible = true
		_land(v2, slot))


## 用战场上的实际数值（攻防、关键词）更新亮出的卡
func _with_stats(c: Dictionary) -> Dictionary:
	var d := c.duplicate()
	if _reveal != null and is_instance_valid(_reveal):
		for k in ["mark", "race", "job", "rarity"]:
			if d.get(k) == null and _reveal.data.get(k) != null:
				d[k] = _reveal.data[k]
	return d
# endregion


# region 卡牌移动动画
## 对比新旧棋盘，算出双方牌库、墓地、手牌数量的增减，作为本次刷新里推断卡牌去向的“预算”。
## 每用一次（某张卡被认定洗入牌库、从墓地复活……）就扣掉 1，剩下的在 _leftover_moves 里补动画
func _plan_moves(old: Dictionary, nb: Dictionary) -> void:
	_returning.clear()
	_enemy_returning = 0
	_mv_me = {}
	_mv_enemy = {}
	var om = old.get("me")
	var oe = old.get("enemy")
	if not (om is Dictionary) or not (oe is Dictionary) or om.is_empty():
		return   # 开局第一次推送：不做推断
	_mv_me = _count_moves(om, nb.get("me", {}))
	_mv_enemy = _count_moves(oe, nb.get("enemy", {}))
	# 我方：战场上消失、又出现在手牌里的同一张卡 = 回手
	var hand_ids := _ids((nb.get("me", {}) as Dictionary).get("hand", []))
	for id in my_area_views.keys():
		if hand_ids.has(id):
			_returning[id] = true


func _count_moves(o: Dictionary, n: Dictionary) -> Dictionary:
	var dd := int(n.get("deckCount", 0)) - int(o.get("deckCount", 0))
	var gd := int(n.get("graveyardCount", 0)) - int(o.get("graveyardCount", 0))
	var hd := (n.get("hand", []) as Array).size() - (o.get("hand", []) as Array).size() if n.get("hand") is Array and o.get("hand") is Array else 0
	return {"deck_in": maxi(dd, 0), "deck_out": maxi(-dd, 0), "grave_in": maxi(gd, 0), "grave_out": maxi(-gd, 0),
		"hand_in": maxi(hd, 0), "hand_out": maxi(-hd, 0)}


## 从预算里扣 1，扣得到返回 true
func _take(mv: Dictionary, key: String) -> bool:
	if int(mv.get(key, 0)) > 0:
		mv[key] = int(mv[key]) - 1
		return true
	return false


## 没有对应到具体卡牌的数量变化：墓地 -> 牌库（轮回），凭空洗入牌库（“将 X 洗入牌堆”）
func _leftover_moves() -> void:
	for enemy in [false, true]:
		var mv: Dictionary = _mv_enemy if enemy else _mv_me
		if mv.is_empty():
			continue
		var lv: LeaderView = enemy_leader if enemy else my_leader
		var k := 0
		while k < 6 and int(mv.get("deck_in", 0)) > 0:
			var from: Vector2
			if _take(mv, "grave_out"):
				from = lv.grave_anchor()     # 轮回：墓地里的牌回到牌库
			else:
				from = Vector2(_board_cx(), _h() * 0.46)   # 新生成的牌洗入牌库
				_burst(from, Color(1.0, 0.9, 0.55), 14)
			_take(mv, "deck_in")
			_fly_card({}, from, _deck_center(enemy), k * 0.12, func(): _pulse_deck(enemy))
			k += 1


func _deck_center(enemy: bool) -> Vector2:
	var pile := enemy_deck_pile if enemy else deck_pile
	return pile.position + pile.size / 2.0


func _pulse_deck(enemy: bool) -> void:
	if enemy:
		enemy_leader.pulse_stats()
	var pile := enemy_deck_pile if enemy else deck_pile
	var tw := pile.create_tween()
	pile.modulate = Color(1.5, 1.4, 1.0)
	tw.set_parallel(true)
	tw.tween_property(pile, "scale", Vector2(0.52, 0.52), 0.1)
	tw.tween_property(pile, "modulate", Color.WHITE, 0.45)
	tw.chain().tween_property(pile, "scale", Vector2(0.45, 0.45), 0.2).set_trans(Tween.TRANS_BACK)


## 把一张已有的卡（战场或手牌上的）换成飞行的替身飞到目的地，原卡立即移除
func _fly_view(v: CardView, to: Vector2, on_arrive: Callable) -> void:
	var from := v.position + v.size * v.scale / 2.0 if v.pivot_offset == Vector2.ZERO else v.position + v.size / 2.0
	var start := 0.8 if v.compact else v.scale.x
	_fly_card({} if v.is_back else v.data, from, to, 0.0, on_arrive, start)
	v.queue_free()


## 卡牌沿弧线飞行（中心点坐标），途中缩小，到达后回调（牌库/墓地闪动）
func _fly_card(card: Dictionary, from: Vector2, to: Vector2, delay: float, on_arrive: Callable, start_scale := 0.55) -> void:
	var f := CardView.new(card, false, card.is_empty())
	f.mouse_filter = Control.MOUSE_FILTER_IGNORE
	f.pivot_offset = f.size / 2.0
	f.position = from - f.size / 2.0
	f.scale = Vector2(start_scale, start_scale)
	f.z_index = 85
	if delay > 0:
		f.modulate.a = 0.0
	layer_fx.add_child(f)
	var lift := minf(220.0, from.distance_to(to) * 0.35) + 30.0
	var ctrl := (from + to) / 2.0 + Vector2(0, -lift)
	var tw := f.create_tween()
	if delay > 0:
		tw.tween_interval(delay)
		tw.tween_callback(func(): f.modulate.a = 1.0)
	tw.tween_method(func(t: float):
		var p := from.lerp(ctrl, t).lerp(ctrl.lerp(to, t), t)
		f.position = p - f.size / 2.0
		var sc := lerpf(start_scale, 0.22, t)
		f.scale = Vector2(sc, sc)
		f.rotation_degrees = sin(t * PI) * -14.0, 0.0, 1.0, 0.6).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	tw.tween_callback(func():
		_burst(to, Color(0.95, 0.85, 0.6), 10)
		if on_arrive.is_valid():
			on_arrive.call()
		f.queue_free())


## 战场上新出现的卡从某个位置（墓地、牌库）飞到格子里
func _enter_from(v: CardView, from: Vector2, slot: Vector2) -> void:
	v.position = from - AREA_CARD / 2.0
	v.scale = Vector2(0.35, 0.35)
	_burst(from, Color(0.75, 0.9, 1.0), 14)
	_land(v, slot)
# endregion


func _ids(list: Variant) -> Array:
	var out := []
	if list is Array:
		for c in list:
			if c is Dictionary and c.get("id") != null:
				out.append(int(c["id"]))
	return out


func _sync_area(list: Variant, views: Dictionary, row_y: float, enemy: bool, leaving_hand: Dictionary, old: Dictionary) -> void:
	var cards: Array = list if list is Array else []
	var ids := _ids(cards)
	# 离场的卡：回到手牌 / 洗入牌库 / 破坏（进墓地）
	var mv: Dictionary = _mv_enemy if enemy else _mv_me
	for id in views.keys():
		if not ids.has(id):
			var v: CardView = views[id]
			views.erase(id)
			if not enemy and _returning.has(id):
				_returning[id] = v.position   # 回手：手牌里同一张卡会从这里飞过去
				v.queue_free()
			elif enemy and _take(mv, "hand_in"):
				_fly_view(v, Vector2(_hand_cx(), 40), Callable())
				_enemy_returning += 1   # 对手手牌里对应新增的那张卡背等它飞到再出现
			elif _take(mv, "deck_in"):
				_fly_view(v, _deck_center(enemy), func(): _pulse_deck(enemy))
			else:
				_destroy_fx(v)
	var n := cards.size()
	for i in n:
		var c: Dictionary = cards[i]
		var id := int(c.get("id", -1))
		var slot := _area_slot(i, n, row_y)
		if views.has(id):
			var v: CardView = views[id]
			var prev: Dictionary = v.data
			v.set_card(c)
			_stat_fx(v, prev, c)
			_move(v, slot, 0.0, 0.28)
		else:
			var v2 := CardView.new(c, true)
			_connect_card(v2, "enemy_area" if enemy else "my_area")
			layer_board.add_child(v2)
			views[id] = v2
			if leaving_hand.has(id):
				# 从手牌打出：先在左侧放大亮一下，再从那里落到战场
				var hv: CardView = leaving_hand[id]
				_show_reveal(hv.data, hv.position + hv.size / 2.0, 0.55, hv.scale.x)
				_land_after_reveal(v2, slot)
				leaving_hand.erase(id)
				my_hand_views.erase(id)
				if hv == _pending_play:
					_pending_play = null
				if hv == _selected_hand:
					_selected_hand = null
				hv.queue_free()
			elif enemy and _take(mv, "hand_out"):
				# 对手从手牌打出：如果正在亮这张牌，等亮完再从亮牌的位置落到战场
				if _reveal != null and is_instance_valid(_reveal) and str(_reveal.data.get("name", "")) == str(c.get("name", "")):
					_reveal.set_card(_with_stats(c))
					_land_after_reveal(v2, slot)
				else:
					v2.position = Vector2(_hand_cx() - AREA_CARD.x / 2.0, -AREA_CARD.y)
					v2.scale = Vector2(0.4, 0.4)
					_land(v2, slot)
			elif _take(mv, "grave_out"):
				# 从墓地复活
				_enter_from(v2, (enemy_leader if enemy else my_leader).grave_anchor(), slot)
			elif _take(mv, "deck_out"):
				# 从牌库直接上场
				_enter_from(v2, _deck_center(enemy), slot)
			else:
				# 召唤、复生等直接出现在战场上的
				v2.position = slot
				v2.scale = Vector2(0.2, 0.2)
				v2.modulate.a = 0.0
				var tw := v2.create_tween().set_parallel(true)
				tw.tween_property(v2, "scale", Vector2.ONE, 0.32).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
				tw.tween_property(v2, "modulate:a", 1.0, 0.2)
				_burst(slot + AREA_CARD / 2.0, Color(0.6, 0.85, 1.0), 18)


func _layout_area(list: Variant, views: Dictionary, row_y: float, animate: bool) -> void:
	var cards: Array = list if list is Array else []
	var n := cards.size()
	for i in n:
		var id := int(cards[i].get("id", -1))
		if views.has(id):
			var v: CardView = views[id]
			if animate:
				_move(v, _area_slot(i, n, row_y), 0.0, 0.25)
			else:
				v.position = _area_slot(i, n, row_y)


func _sync_hand(list: Variant) -> void:
	var cards: Array = list if list is Array else []
	var new_count := 0
	for c in cards:
		var id := int(c.get("id", -1))
		if my_hand_views.has(id):
			var hv: CardView = my_hand_views[id]
			var before: Dictionary = hv.data
			hv.set_card(c)
			_hand_buff_fx(hv, before, c)
		else:
			var v := CardView.new(c, false)
			_connect_card(v, "hand")
			layer_board.add_child(v)
			my_hand_views[id] = v
			v.set_meta("delay", new_count * 0.09)
			new_count += 1
			if _returning.get(id) is Vector2:
				# 从战场回到手牌：从原来的格子飞回来
				var from: Vector2 = _returning[id]
				v.position = from - (HAND_CARD - AREA_CARD) / 2.0
				v.scale = Vector2(0.8, 0.8)
				_burst(from + AREA_CARD / 2.0, Color(0.6, 0.9, 1.0), 16)
			elif _take(_mv_me, "deck_out"):
				# 抽牌：从牌库位置翻面飞入
				v.position = deck_pile.position
				v.scale = Vector2(0.35, 0.35)
				v.rotation_degrees = 20
			elif _take(_mv_me, "grave_out"):
				# 从墓地回到手牌
				v.position = my_leader.grave_anchor() - HAND_CARD * 0.2
				v.scale = Vector2(0.4, 0.4)
				my_leader.pulse_stats()
			else:
				# 凭空加入手牌（发现、生成）：在战场中央出现再飞入手牌
				var c0 := Vector2(_board_cx(), _h() * 0.46)
				v.position = c0 - HAND_CARD / 2.0
				v.scale = Vector2(0.3, 0.3)
				v.modulate = Color(2, 2, 2, 1)
				v.create_tween().tween_property(v, "modulate", Color.WHITE, 0.5)
				_burst(c0, Color(1.0, 0.9, 0.55), 24)
	_layout_hand(true)


## 按手牌顺序排列（board.me.hand 的顺序就是服务端的手牌序号）
func _hand_order() -> Array:
	var out := []
	var me = board.get("me")
	if me is Dictionary and me.get("hand") is Array:
		for c in me["hand"]:
			var id := int(c.get("id", -1))
			if my_hand_views.has(id):
				out.append(my_hand_views[id])
	return out


func _layout_hand(animate: bool) -> void:
	var order := _hand_order()
	var n := order.size()
	for i in n:
		var v: CardView = order[i]
		if v == _pending_play or (v == _press_view and _dragging):
			continue
		var slot: Array = _hand_slot(i, n)
		var pos: Vector2 = slot[0]
		var rot: float = slot[1]
		var sc := Vector2.ONE
		v.z_index = 10 + i
		if v == _hover_hand or v == _selected_hand:
			pos.y = _h() - HAND_CARD.y - 40
			rot = 0.0
			sc = Vector2(1.12, 1.12)
			v.z_index = 40
		if animate:
			var delay: float = v.get_meta("delay", 0.0)
			v.set_meta("delay", 0.0)
			var tw := v.create_tween().set_parallel(true)
			tw.tween_property(v, "position", pos, 0.3).set_delay(delay).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
			tw.tween_property(v, "rotation_degrees", rot, 0.3).set_delay(delay)
			tw.tween_property(v, "scale", sc, 0.3).set_delay(delay).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		else:
			v.position = pos
			v.rotation_degrees = rot
			v.scale = sc


func _sync_enemy_hand(n: int) -> void:
	while enemy_hand_views.size() < n:
		var v := CardView.new({}, false, true)
		v.mouse_filter = Control.MOUSE_FILTER_IGNORE
		v.scale = Vector2(0.42, 0.42)
		v.pivot_offset = Vector2.ZERO
		# 对手抽牌从对手牌库飞来；凭空加入手牌的从战场中央出现
		if _enemy_returning > 0:
			# 刚从战场飞回对手手牌的那张：飞行替身到达后再显示
			_enemy_returning -= 1
			v.position = Vector2(_hand_cx(), 40) - CardView.FULL_SIZE * 0.21
			v.modulate.a = 0.0
			v.create_tween().tween_property(v, "modulate:a", 1.0, 0.15).set_delay(0.55)
		elif _take(_mv_enemy, "deck_out"):
			v.position = _deck_center(true) - CardView.FULL_SIZE * 0.21
			enemy_leader.pulse_stats()
		elif _take(_mv_enemy, "grave_out"):
			v.position = enemy_leader.grave_anchor() - CardView.FULL_SIZE * 0.21
			enemy_leader.pulse_stats()
		elif not _mv_enemy.is_empty():
			v.position = Vector2(_board_cx(), _h() * 0.46) - CardView.FULL_SIZE * 0.21
		else:
			v.position = Vector2(_w() - 150, -120)
		layer_board.add_child(v)
		enemy_hand_views.append(v)
	while enemy_hand_views.size() > n:
		var v2: CardView = enemy_hand_views.pop_back()
		if _take(_mv_enemy, "deck_in"):
			# 对手把手牌洗回牌库
			_fly_view(v2, _deck_center(true), func(): _pulse_deck(true))
			continue
		var tw := v2.create_tween()
		tw.tween_property(v2, "position:y", 120.0, 0.25)
		tw.parallel().tween_property(v2, "modulate:a", 0.0, 0.25)
		tw.tween_callback(v2.queue_free)
	_layout_enemy_hand(true)


func _layout_enemy_hand(animate: bool) -> void:
	var n := enemy_hand_views.size()
	for i in n:
		var v: CardView = enemy_hand_views[i]
		var pos := _enemy_hand_slot(i, n)
		var rot := -(i - (n - 1) / 2.0) * 3.0
		if animate:
			var tw := v.create_tween().set_parallel(true)
			tw.tween_property(v, "position", pos, 0.3).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
			tw.tween_property(v, "rotation_degrees", rot, 0.3)
		else:
			v.position = pos
			v.rotation_degrees = rot


func _move(v: Control, pos: Vector2, rot: float, t: float) -> void:
	if v.position.distance_to(pos) < 0.5 and abs(v.rotation_degrees - rot) < 0.1 and v.scale.is_equal_approx(Vector2.ONE):
		return
	var tw := v.create_tween().set_parallel(true)
	tw.tween_property(v, "position", pos, t).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tw.tween_property(v, "rotation_degrees", rot, t)
	tw.tween_property(v, "scale", Vector2.ONE, t)


## 落地：抛物线飞到格子，落地时压扁回弹 + 尘土粒子
func _land(v: CardView, slot: Vector2) -> void:
	v.z_index = 30
	var tw := v.create_tween()
	tw.set_parallel(true)
	tw.tween_property(v, "position", slot, 0.34).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_property(v, "scale", Vector2(1.08, 1.08), 0.34)
	tw.tween_property(v, "rotation_degrees", 0.0, 0.34)
	tw.set_parallel(false)
	tw.tween_callback(func():
		_burst(slot + Vector2(AREA_CARD.x / 2.0, AREA_CARD.y - 8), Color(0.95, 0.80, 0.55), 22)
		_shake(4.0, 0.15))
	tw.tween_property(v, "scale", Vector2(1.0, 1.0), 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_callback(func(): v.z_index = 0)


## 我方打出法术等不上场的牌：和对手亮牌一样，先在左侧放大展示，停留后化为光点
func _cast_away(v: CardView) -> void:
	_show_reveal(v.data, v.position + v.size / 2.0, 0.6, v.scale.x)
	v.queue_free()


func _fade_away(v: CardView) -> void:
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var tw := v.create_tween().set_parallel(true)
	tw.tween_property(v, "position:y", v.position.y + 80, 0.3)
	tw.tween_property(v, "modulate:a", 0.0, 0.3)
	tw.chain().tween_callback(v.queue_free)


## 破坏：闪红、抖动、碎裂粒子、淡出
func _destroy_fx(v: CardView) -> void:
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.z_index = 20
	var c := v.position + v.size / 2.0
	var tw := v.create_tween()
	tw.tween_property(v, "modulate", Color(2.2, 0.6, 0.5), 0.12)
	tw.tween_property(v, "rotation_degrees", 6.0, 0.05)
	tw.tween_property(v, "rotation_degrees", -6.0, 0.08)
	tw.tween_property(v, "rotation_degrees", 0.0, 0.05)
	tw.tween_callback(func(): _burst(c, Color(1.0, 0.45, 0.3), 36))
	tw.set_parallel(true)
	tw.tween_property(v, "scale", Vector2(0.6, 0.6), 0.3)
	tw.tween_property(v, "modulate", Color(1, 0.3, 0.2, 0), 0.3)
	tw.set_parallel(false)
	tw.tween_callback(v.queue_free)


## 攻防变化：飘字 + 受击抖动
func _stat_fx(v: CardView, prev: Dictionary, now: Dictionary) -> void:
	if prev.is_empty() or str(now.get("TYPE", "")) != "FOLLOW":
		return
	var dh := int(now.get("hp", 0) if now.get("hp") != null else 0) - int(prev.get("hp", 0) if prev.get("hp") != null else 0)
	var da := int(now.get("atk", 0) if now.get("atk") != null else 0) - int(prev.get("atk", 0) if prev.get("atk") != null else 0)
	var center := v.position + v.size / 2.0
	if dh < 0:
		_float_text(center, str(dh), UI.RED, 44)
		_hit(v)
	var dmax := _num(now, "maxHp") - _num(prev, "maxHp")
	if dh > 0 and dmax < dh:
		_heal_fx(v, center, dh)   # 生命上限没涨：是回复
	elif dh > 0 or da > 0:
		_buff_fx(v, center, da, maxi(dh, 0))   # 加攻 / 加血上限：增益
		return
	if da < 0:
		_float_text(center + Vector2(-34, 40), str(da) + "攻", UI.ATK, 26)


func _leader_hp_fx(old: Dictionary, now: Dictionary) -> void:
	if old.is_empty():
		return
	for side in ["me", "enemy"]:
		var o = old.get(side)
		var n = now.get(side)
		if not (o is Dictionary and n is Dictionary):
			continue
		var d := int(n.get("hp", 0)) - int(o.get("hp", 0))
		var lv: LeaderView = my_leader if side == "me" else enemy_leader
		var c := lv.portrait_center()
		if d < 0:
			_float_text(c, str(d), UI.RED, 56)
			lv.flash_hurt()
			_hit(lv.portrait)
			_shake(min(14.0, 3.0 + abs(d) * 1.2), 0.28)
			_burst(c, Color(1, 0.35, 0.25), 30)
		elif d > 0:
			_heal_fx(lv.portrait, c, d, 48)


# region 增益 / 回复动画
func _num(d: Dictionary, k: String) -> int:
	return int(d.get(k, 0)) if d.get(k) != null else 0


func _fx_center(v: Control) -> Vector2:
	return v.get_global_rect().get_center() - layer_fx.get_global_rect().position


## 回复生命：绿色光圈扩散 + 向上飘的光点 + 目标泛绿 + “+N”
func _heal_fx(target: Control, pos: Vector2, amount: int, fsize := 38) -> void:
	_ring(pos, UI.GREEN, 90.0)
	_rise(pos, Color(0.45, 1.0, 0.55), 22, 60.0)
	if is_instance_valid(target):
		target.modulate = Color(0.75, 1.6, 0.8)
		target.create_tween().tween_property(target, "modulate", Color.WHITE, 0.6)
	_float_text(pos + Vector2(0, 6), "+" + str(amount), UI.GREEN, fsize)


## 增益：金色闪光 + 卡牌弹跳 + 上升金光 + “+a/+b”
func _buff_fx(target: Control, pos: Vector2, da: int, dh: int, text := "") -> void:
	_ring(pos, UI.GOLD, 80.0)
	_rise(pos, Color(1.0, 0.85, 0.35), 18, 55.0)
	if is_instance_valid(target):
		var base := target.scale
		target.modulate = Color(1.7, 1.5, 0.9)
		var tw := target.create_tween()
		tw.set_parallel(true)
		tw.tween_property(target, "modulate", Color.WHITE, 0.6)
		tw.tween_property(target, "scale", base * 1.12, 0.12).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		tw.chain().tween_property(target, "scale", base, 0.18)
	if text == "":
		text = "%s%d/%s%d" % ["+" if da >= 0 else "", da, "+" if dh >= 0 else "", dh]
	_float_text(pos, text, UI.GOLD, 32)


## 手牌被加攻防或减费
func _hand_buff_fx(v: CardView, before: Dictionary, now: Dictionary) -> void:
	if before.is_empty() or v.is_back:
		return
	var da := _num(now, "atk") - _num(before, "atk")
	var dh := _num(now, "maxHp") - _num(before, "maxHp")
	if dh == 0:
		dh = _num(now, "hp") - _num(before, "hp")
	var dc := _num(now, "cost") - _num(before, "cost")
	if da <= 0 and dh <= 0 and dc >= 0:
		return
	var c := _fx_center(v)
	if da > 0 or dh > 0:
		_buff_fx(v, c, da, dh)
	if dc < 0:
		_float_text(c + Vector2(0, 40), "费用%d" % dc, Color(0.55, 0.8, 1.0), 26)


## 牌库里的卡被加攻防：服务端日志“某某的卡名获得了+a/+b”，卡名不在我方手牌/战场上 → 在牌库里
var _deck_buff_n := 0
var _deck_buff_text := ""
func _maybe_deck_buff(text: String) -> void:
	var me = board.get("me")
	if not (me is Dictionary):
		return
	var prefix := str(me.get("name", "")) + "的"
	var at := text.find("获得了")
	if at < 0:
		return
	var en = board.get("enemy")
	var eprefix := (str(en.get("name", "")) + "的") if en is Dictionary else "<无对手>"
	if text.begins_with(eprefix) and not text.begins_with(prefix):
		_maybe_enemy_hidden_buff(text, eprefix, at)
		return
	if not text.begins_with(prefix):
		return
	var card_name := text.substr(prefix.length(), at - prefix.length())
	for v in my_hand_views.values() + my_area_views.values():
		if str(v.data.get("name", "")) == card_name:
			return
	_deck_buff_n += 1
	_deck_buff_text = text.substr(at + 3).strip_edges()
	if _deck_buff_n == 1:
		# 同一时刻一般是一批（如“牌库中所有随从+X/+X”），攒一下合成一次动画
		get_tree().create_timer(0.15).timeout.connect(func():
			var t := _deck_buff_text + ("  ×%d" % _deck_buff_n if _deck_buff_n > 1 else "")
			_deck_buff_n = 0
			if deck_pile.visible:
				_buff_fx(deck_pile, _fx_center(deck_pile), 0, 0, t))


## 对手手牌/牌库被加攻防：看不到牌面，分不清在手牌还是牌库，就让对手手牌卡背和牌库计数一起闪金光
var _enemy_buff_n := 0
var _enemy_buff_text := ""
func _maybe_enemy_hidden_buff(text: String, eprefix: String, at: int) -> void:
	var card_name := text.substr(eprefix.length(), at - eprefix.length())
	for v in enemy_area_views.values():
		if str(v.data.get("name", "")) == card_name:
			return   # 场上的随从由攻防变化动画处理
	_enemy_buff_n += 1
	_enemy_buff_text = text.substr(at + 3).strip_edges()
	if _enemy_buff_n > 1:
		return
	get_tree().create_timer(0.15).timeout.connect(func():
		var t := _enemy_buff_text + ("  ×%d" % _enemy_buff_n if _enemy_buff_n > 1 else "")
		_enemy_buff_n = 0
		var sum := Vector2.ZERO
		var n := 0
		for v in enemy_hand_views:
			if not is_instance_valid(v):
				continue
			var c := _fx_center(v)
			sum += c
			n += 1
			_rise(c, Color(1.0, 0.85, 0.35), 8, 30.0)
			v.modulate = Color(1.8, 1.55, 0.8)
			v.create_tween().tween_property(v, "modulate", Color.WHITE, 0.7)
		enemy_leader.pulse_stats()
		var at_pos := sum / n + Vector2(0, 70) if n > 0 else _fx_center(enemy_leader) + Vector2(160, 40)
		_ring(at_pos, UI.GOLD, 70.0)
		_float_text(at_pos, t, UI.GOLD, 30))


## 扩散光圈
func _ring(pos: Vector2, color: Color, radius: float) -> void:
	var r := Panel.new()
	r.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color(color, 0.12)
	sb.border_color = Color(color.r * 1.3, color.g * 1.3, color.b * 1.3, 0.9)
	sb.set_border_width_all(4)
	sb.set_corner_radius_all(int(radius))
	r.add_theme_stylebox_override("panel", sb)
	r.size = Vector2(radius, radius) * 2.0
	r.pivot_offset = r.size / 2.0
	r.position = pos - r.size / 2.0
	r.scale = Vector2(0.2, 0.2)
	r.z_index = 70
	layer_fx.add_child(r)
	var tw := r.create_tween().set_parallel(true)
	tw.tween_property(r, "scale", Vector2.ONE, 0.45).set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_CUBIC)
	tw.tween_property(r, "modulate:a", 0.0, 0.45).set_delay(0.1)
	tw.chain().tween_callback(r.queue_free)


## 向上飘的光点
func _rise(pos: Vector2, color: Color, amount: int, spread_x: float) -> void:
	var p := CPUParticles2D.new()
	p.position = pos + Vector2(0, 30)
	p.amount = amount
	p.one_shot = true
	p.explosiveness = 0.6
	p.lifetime = 0.9
	p.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	p.emission_rect_extents = Vector2(spread_x, 20)
	p.direction = Vector2(0, -1)
	p.spread = 15
	p.initial_velocity_min = 60
	p.initial_velocity_max = 140
	p.gravity = Vector2(0, -60)
	p.scale_amount_min = 3.0
	p.scale_amount_max = 6.0
	var ramp := Gradient.new()
	ramp.set_color(0, Color(color.r * 1.4, color.g * 1.4, color.b * 1.4, 1))
	ramp.set_color(1, Color(color, 0))
	p.color_ramp = ramp
	p.z_index = 71
	layer_fx.add_child(p)
	p.emitting = true
	get_tree().create_timer(1.3).timeout.connect(p.queue_free)
# endregion


func _hit(v: Control) -> void:
	var base := v.position
	var tw := v.create_tween()
	for i in 4:
		tw.tween_property(v, "position", base + Vector2(randf_range(-7, 7), randf_range(-5, 5)), 0.04)
	tw.tween_property(v, "position", base, 0.05)


func _float_text(pos: Vector2, text: String, color: Color, fsize: int) -> void:
	var l := UI.label(text, fsize, color, true)
	l.add_theme_constant_override("outline_size", 9)
	l.z_index = 80
	layer_fx.add_child(l)
	l.reset_size()
	l.position = pos - l.size / 2.0
	l.position.x = clampf(l.position.x, 8.0, _w() - l.size.x - 8.0)   # 别飘出屏幕（牌库在最右边）
	l.pivot_offset = l.size / 2.0
	l.scale = Vector2(0.4, 0.4)
	var tw := l.create_tween()
	tw.tween_property(l, "scale", Vector2(1.15, 1.15), 0.12).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(l, "scale", Vector2.ONE, 0.08)
	tw.set_parallel(true)
	tw.tween_property(l, "position:y", l.position.y - 70, 0.9).set_ease(Tween.EASE_OUT)
	tw.tween_property(l, "modulate:a", 0.0, 0.9).set_delay(0.35)
	tw.set_parallel(false)
	tw.tween_callback(l.queue_free)


func _burst(pos: Vector2, color: Color, amount: int) -> void:
	var p := CPUParticles2D.new()
	p.position = pos
	p.amount = amount
	p.one_shot = true
	p.explosiveness = 0.95
	p.lifetime = 0.7
	p.spread = 180
	p.initial_velocity_min = 120
	p.initial_velocity_max = 320
	p.gravity = Vector2(0, 260)
	p.damping_min = 80
	p.damping_max = 140
	p.scale_amount_min = 3.0
	p.scale_amount_max = 6.0
	var ramp := Gradient.new()
	ramp.set_color(0, Color(color.r * 1.4, color.g * 1.4, color.b * 1.4, 1))
	ramp.set_color(1, Color(color, 0))
	p.color_ramp = ramp
	p.z_index = 70
	layer_fx.add_child(p)
	p.emitting = true
	get_tree().create_timer(1.2).timeout.connect(p.queue_free)


var _shake_tween: Tween
func _shake(strength: float, t: float) -> void:
	if _shake_tween and _shake_tween.is_valid():
		_shake_tween.kill()
	_shake_tween = create_tween()
	var steps := int(t / 0.035)
	for i in steps:
		var k := 1.0 - float(i) / steps
		_shake_tween.tween_property(layer_board, "position", Vector2(randf_range(-1, 1), randf_range(-1, 1)) * strength * k, 0.035)
	_shake_tween.tween_property(layer_board, "position", Vector2.ZERO, 0.04)


func _show_banner(text: String, color: Color) -> void:
	if game_over or not started:
		return
	banner_label.text = text
	banner_label.add_theme_color_override("font_color", color)
	banner.visible = true
	banner.modulate.a = 0.0
	banner.scale = Vector2(1.0, 0.2)
	var tw := banner.create_tween()
	tw.set_parallel(true)
	tw.tween_property(banner, "modulate:a", 1.0, 0.18)
	tw.tween_property(banner, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.set_parallel(false)
	tw.tween_interval(0.75)
	tw.tween_property(banner, "modulate:a", 0.0, 0.3)
	tw.tween_callback(func(): banner.visible = false)


## 对手的攻击：服务端先发“X的A攻击了对手的B！”再推送棋盘，这里用消息驱动冲撞动画
func _maybe_enemy_attack(text: String) -> void:
	var re := RegEx.new()
	re.compile("^(.+)的(.+?)攻击了对手的(.+?)！")
	var m := re.search(text)
	if m == null:
		return
	var enemy_name := str(board.get("enemy", {}).get("name", "")) if board.get("enemy") is Dictionary else ""
	if enemy_name == "" or m.get_string(1) != enemy_name:
		return
	var attacker: CardView = null
	for v in enemy_area_views.values():
		if str(v.data.get("name", "")) == m.get_string(2):
			attacker = v
			break
	if attacker == null:
		return
	var target_pos := my_leader.portrait_center()
	for v in my_area_views.values():
		if str(v.data.get("name", "")) == m.get_string(3):
			target_pos = v.position + v.size / 2.0
			break
	_lunge(attacker, target_pos, Callable())
# endregion


# region 高亮与按钮
func _set_end_button() -> void:
	var state := "enemy"
	if mode != Mode.IDLE:
		state = "cancel"
	elif my_turn:
		state = "mine"
	var col := Color(0.18, 0.18, 0.24)
	var border := Color(0.4, 0.4, 0.5)
	var text := "对方\n回合"
	match state:
		"mine":
			col = Color(0.62, 0.38, 0.08)
			border = UI.GOLD
			text = "结束\n回合"
		"cancel":
			col = Color(0.45, 0.12, 0.12)
			border = Color(1.0, 0.55, 0.45)
			text = "取消"
	end_btn.text = text
	end_btn.set_meta("state", state)
	end_btn.add_theme_stylebox_override("normal", UI.box(col, 75, border, 4, 14, Color(border, 0.45)))
	end_btn.add_theme_stylebox_override("hover", UI.box(col.lightened(0.15), 75, border.lightened(0.2), 4, 20, Color(border, 0.6)))
	end_btn.add_theme_stylebox_override("pressed", UI.box(col.darkened(0.2), 75, border, 4, 6, Color(border, 0.4)))
	end_btn.add_theme_color_override("font_color", Color(1, 0.96, 0.86) if state != "enemy" else Color(0.6, 0.6, 0.68))
	end_btn.add_theme_color_override("font_hover_color", Color(1, 1, 1))
	end_btn.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND if state != "enemy" else Control.CURSOR_ARROW


## 可用操作高亮。手牌：PP 足够即视为可用（与网页版一致，具体能否打出由服务端判定）
func _enemy_has_guard() -> bool:
	for e in enemy_area_views.values():
		if _has_kw(e.data, "守护"):
			return true
	return false


func _has_kw(card: Dictionary, k: String) -> bool:
	var kws = card.get("keywords")
	return kws is Array and kws.has(k)


func _update_highlights() -> void:
	var me = board.get("me")
	var pp := int(me.get("ppNum", 0)) if me is Dictionary else 0
	var any_action := false
	for v in my_hand_views.values():
		var cost := int(v.data.get("cost", 0) if v.data.get("cost") != null else 0)
		var ok: bool = mode == Mode.IDLE and cost <= pp
		if mode != Mode.IDLE and target_ids.has(v.card_id):
			v.set_highlight("target")
		elif v == _selected_hand:
			v.set_highlight("selected")
		elif not my_turn and ok and started and not game_over and _has_kw(v.data, "速攻"):
			# 对方回合：手里能用的速攻卡高亮提醒（服务端允许在对方回合打出）
			v.set_highlight("quick")
		else:
			v.set_highlight("play" if (ok and my_turn) else "")
		v.set_dim(not (cost <= pp) and mode == Mode.IDLE)
		if ok and my_turn:
			any_action = true
	for v in my_area_views.values():
		if mode != Mode.IDLE:
			if v == attacker_view or _group.has(v.card_id):
				v.set_highlight("selected")
			else:
				v.set_highlight("target" if target_ids.has(v.card_id) else "")
		elif my_turn and v.data.get("canAttack") == true:
			v.set_highlight("attack")
			any_action = true
		elif my_turn and v.data.get("canDash") == true:
			v.set_highlight("dash")
			any_action = true
		else:
			v.set_highlight("")
	for v in enemy_area_views.values():
		v.set_highlight("target" if (mode != Mode.IDLE and target_ids.has(v.card_id)) else "")
	enemy_leader.set_highlight("target" if (mode != Mode.IDLE and target_ids.has(enemy_leader.leader_id)) else "")
	my_leader.set_highlight("target" if (mode != Mode.IDLE and target_ids.has(my_leader.leader_id)) else "")
	if me is Dictionary and me.get("leader") is Dictionary and me["leader"].get("canUseSkill") == true and my_turn \
			and pp >= int(me["leader"].get("skillCost", 0) if me["leader"].get("skillCost") != null else 0):
		any_action = true
	# 没有可做的事时，结束回合按钮呼吸提示
	end_btn.set_meta("pulse", my_turn and mode == Mode.IDLE and not any_action)


var _pulse_t := 0.0
func _update_timer_label() -> void:
	if game_over or not started or _turn_deadline <= 0.0:
		timer_label.text = ""
		return
	var left := int(ceil(_turn_deadline - Time.get_ticks_msec() / 1000.0))
	if left < 0:
		left = 0
	timer_label.text = ("剩余 %d 秒" if my_turn else "对手 %d 秒") % left
	var urgent := left <= 20
	timer_label.add_theme_color_override("font_color", UI.RED if urgent and my_turn else (UI.TEXT if my_turn else UI.TEXT_DIM))


func _process(delta: float) -> void:
	_update_timer_label()
	if end_btn.get_meta("pulse", false):
		_pulse_t += delta
		var k := 1.0 + 0.05 * sin(_pulse_t * 4.0)
		end_btn.scale = Vector2(k, k)
	else:
		end_btn.scale = Vector2.ONE
	if arrow.visible:
		_draw_arrow(_arrow_from, get_local_mouse_position())
	if _press_view and _dragging:
		var m := get_local_mouse_position()
		_press_view.position = m - _press_view.size / 2.0
		_press_view.rotation_degrees = lerp(_press_view.rotation_degrees, 0.0, 0.3)


func _log(text: String, warn: bool) -> void:
	var t := _link_card_names(text.replace("[", "［").replace("]", "］"))
	log_text.append_text(("[color=#ff8a7a]" if warn else "") + t + ("[/color]" if warn else "") + "\n")
	var l := UI.label(text, 13, Color(1, 0.6, 0.55) if warn else Color(0.88, 0.88, 0.92))
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.custom_minimum_size = Vector2(200, 0)
	ticker.add_child(l)
	while ticker.get_child_count() > 5:
		var first := ticker.get_child(0)
		ticker.remove_child(first)
		first.queue_free()
	var tw := l.create_tween()
	tw.tween_interval(6.0)
	tw.tween_property(l, "modulate:a", 0.0, 1.0)
	tw.tween_callback(func():
		if is_instance_valid(l) and l.get_parent() == ticker:
			ticker.remove_child(l)
			l.queue_free())
	if warn:
		_toast(text)


# region 增幅 / 注能动画
## 服务端提示：“X、Y发动增幅效果”（只发给持有者）、“玩家的X发动【注能】效果”。
## 找到我方手牌里同名的卡，闪光 + 弹跳 + 飘字（同名有多张时都会闪）
func _maybe_hand_fx(text: String) -> void:
	if text.ends_with("发动增幅效果"):
		var names := text.trim_suffix("发动增幅效果").split("、", false)
		var k := 0
		for n in names:
			_hand_fx(n.strip_edges(), "增幅", Color(0.45, 0.75, 1.0), k * 0.08)
			k += 1
		return
	var mark := "发动【注能】效果"
	if text.ends_with(mark):
		var me = board.get("me")
		var my_name := str(me.get("name", "")) if me is Dictionary else ""
		var prefix := my_name + "的"
		if my_name == "" or not text.begins_with(prefix):
			return
		_hand_fx(text.substr(prefix.length(), text.length() - prefix.length() - mark.length()), "注能", Color(1.0, 0.7, 0.3), 0.0)


func _hand_fx(card_name: String, label: String, col: Color, delay: float) -> void:
	for id in my_hand_views.keys():
		var v: CardView = my_hand_views[id]
		if not is_instance_valid(v) or str(v.data.get("name", "")) != card_name:
			continue
		var tw := v.create_tween()
		tw.tween_interval(delay)
		tw.tween_callback(func():
			v.pivot_offset = v.size / 2.0
			v.modulate = Color(1.0 + col.r, 1.0 + col.g, 1.0 + col.b)
			var c := v.get_global_rect().get_center()
			_burst(c, col, 18)
			_float_text(c + Vector2(0, -v.get_global_rect().size.y * 0.55), label, col.lightened(0.3), 18))
		tw.set_parallel(true)
		tw.tween_property(v, "modulate", Color.WHITE, 0.5)
		tw.tween_property(v, "scale", v.scale * 1.12, 0.12).set_trans(Tween.TRANS_QUAD)
		tw.chain().tween_property(v, "scale", v.scale, 0.22).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
# endregion


# region 葬送动画
## 服务端发“玩家名正在葬送：卡名”：被葬送的随从在那一方战场最右边以沉默状态出场，碎裂后落进墓地
func _maybe_burial(text: String) -> void:
	var i := text.find("正在葬送：")
	if i <= 0:
		return
	var who := text.substr(0, i)
	var mine := board.get("me") is Dictionary and str(board["me"].get("name", "")) == who
	var theirs := board.get("enemy") is Dictionary and str(board["enemy"].get("name", "")) == who
	if not mine and not theirs:
		return
	var card_name := text.substr(i + "正在葬送：".length()).get_slice("（", 0).strip_edges()
	var card: Dictionary = (Catalog.by_name[card_name] as Dictionary).duplicate() if Catalog.by_name.has(card_name) else {"name": card_name, "TYPE": "FOLLOW"}
	card["keywords"] = []   # 葬送是沉默状态出场
	var views: Dictionary = my_area_views if mine else enemy_area_views
	var row_y := _my_row_y() if mine else _enemy_row_y()
	var n := views.size() + 1
	var slot := _area_slot(n - 1, n, row_y)
	var v := CardView.new(card, true)
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.z_index = 85
	v.pivot_offset = v.size / 2.0
	v.position = slot
	v.scale = Vector2(0.2, 0.2)
	v.modulate = Color(0.75, 0.8, 1.0, 0.0)
	layer_fx.add_child(v)
	var leader: LeaderView = my_leader if mine else enemy_leader
	var grave := leader.grave_anchor()
	var c := slot + v.size / 2.0
	var tw := v.create_tween()
	# 出场
	tw.set_parallel(true)
	tw.tween_property(v, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(v, "modulate", Color(0.75, 0.8, 1.0, 1.0), 0.2)
	tw.set_parallel(false)
	tw.tween_callback(func(): _burst(c, Color(0.55, 0.75, 1.0), 14))
	tw.tween_interval(0.35)
	# 死亡：变灰抖动、碎裂
	tw.tween_property(v, "modulate", Color(0.45, 0.45, 0.5, 1.0), 0.15)
	for k in 2:
		tw.tween_property(v, "rotation_degrees", 5.0 if k == 0 else -5.0, 0.05)
	tw.tween_property(v, "rotation_degrees", 0.0, 0.04)
	tw.tween_callback(func(): _burst(c, Color(0.5, 0.35, 0.65), 22))
	# 落进墓地
	tw.set_parallel(true)
	tw.tween_property(v, "position", grave - v.size / 2.0, 0.35).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN)
	tw.tween_property(v, "scale", Vector2(0.15, 0.15), 0.35)
	tw.tween_property(v, "modulate:a", 0.0, 0.35)
	tw.set_parallel(false)
	tw.tween_callback(func():
		leader.pulse_stats()
		v.queue_free())
# endregion


# region 装备破坏动画
## 记下场上每个随从挂的装备名和装备签条的位置（棋盘更新前调用）
func _snapshot_equips() -> Dictionary:
	var out := {}
	for views in [my_area_views, enemy_area_views]:
		for id in views.keys():
			var v: CardView = views[id]
			if not is_instance_valid(v):
				continue
			var eq := v.equipment()
			if eq.is_empty():
				continue
			var tag := v.equip_panel()
			var r := tag.get_global_rect() if tag != null and tag.visible else v.get_global_rect()
			out[int(id)] = {"name": str(eq.get("name", "装备")), "rect": r}
	return out


## 原来挂着装备、现在没了（被破坏、耐久用完，或随从一起死了）：在原位置碎掉
func _play_equip_breaks(before: Dictionary, new_board: Dictionary) -> void:
	if before.is_empty():
		return
	var now := {}
	for side in ["me", "enemy"]:
		var p = new_board.get(side)
		if not (p is Dictionary):
			continue
		for c in p.get("area", []):
			if c is Dictionary and c.get("id") != null:
				var e = c.get("equipmentInfo", c.get("equipment"))
				now[int(c["id"])] = str(e.get("name", "")) if e is Dictionary else ""
	for id in before.keys():
		var b: Dictionary = before[id]
		if now.get(id, "") == b["name"]:
			continue
		_equip_shatter(b["name"], b["rect"])


func _equip_shatter(eq_name: String, r: Rect2) -> void:
	var tag := PanelContainer.new()
	tag.mouse_filter = Control.MOUSE_FILTER_IGNORE
	tag.add_theme_stylebox_override("panel", UI.box(Color(0.30, 0.22, 0.45, 0.95), 6, Color(0.85, 0.75, 1.0), 2))
	var l := UI.label(eq_name, 13, Color(1, 0.95, 1.0), true)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	tag.add_child(l)
	tag.z_index = 92
	layer_fx.add_child(tag)
	tag.size = Vector2(maxf(r.size.x, 90), maxf(r.size.y, 24))
	tag.position = r.get_center() - tag.size / 2.0
	tag.pivot_offset = tag.size / 2.0
	var c := r.get_center()
	var tw := tag.create_tween()
	# 先抖两下，再裂开放大消散，迸出银色碎片
	for i in 3:
		tw.tween_property(tag, "rotation_degrees", 7.0 if i % 2 == 0 else -7.0, 0.05)
	tw.tween_property(tag, "rotation_degrees", 0.0, 0.04)
	tw.tween_callback(func():
		_burst(c, Color(0.85, 0.85, 0.95), 30)
		_burst(c, Color(0.70, 0.55, 1.0), 14)
		_float_text(c + Vector2(0, -24), eq_name + " 破碎", Color(0.85, 0.80, 1.0), 18))
	tw.set_parallel(true)
	tw.tween_property(tag, "scale", Vector2(1.5, 0.6), 0.28).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.tween_property(tag, "modulate", Color(2, 2, 2, 0), 0.28)
	tw.chain().tween_callback(tag.queue_free)
# endregion


## 战报里的卡名：黄色下划线链接，悬停看原始卡面
func _link_card_names(t: String) -> String:
	if Catalog.by_name.size() != _name_re_n:
		_name_re_n = Catalog.by_name.size()
		var names: Array = Catalog.by_name.keys().filter(func(n): return str(n).length() >= 2)
		names.sort_custom(func(a, b): return str(a).length() > str(b).length())   # 长名优先，“僵尸新娘”不会被拆成“僵尸”
		var parts := []
		for n in names:
			parts.append(_re_escape(str(n)))
		_name_re = RegEx.create_from_string("(" + "|".join(parts) + ")") if not parts.is_empty() else null
	if _name_re == null:
		return t
	return _name_re.sub(t, "[url=$1][color=#f5c862][u]$1[/u][/color][/url]", true)


func _re_escape(s: String) -> String:
	var out := ""
	for ch in s:
		out += ("\\" + ch) if ".*+?()[]{}|^$\\".contains(ch) else ch
	return out


func _on_log_card_hover(meta: Variant) -> void:
	var n := str(meta)
	if not Catalog.by_name.has(n):
		return
	log_preview.set_card((Catalog.by_name[n] as Dictionary).duplicate())
	log_preview.set_highlight("")
	# 放在战报面板左边，和鼠标同高（不超出屏幕）
	var y := clampf(get_global_mouse_position().y - CardView.FULL_SIZE.y / 2.0, 8.0, _h() - CardView.FULL_SIZE.y - 8.0)
	log_preview.position = Vector2(log_panel.position.x - CardView.FULL_SIZE.x - 12, y)
	log_preview.visible = true


func _toast(text: String) -> void:
	var p := PanelContainer.new()
	var sb := UI.box(Color(0.35, 0.06, 0.06, 0.92), 10, Color(1, 0.5, 0.45), 2, 10, Color(0, 0, 0, 0.5))
	sb.set_content_margin_all(12)
	p.add_theme_stylebox_override("panel", sb)
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := UI.label(text, 20, Color(1, 0.92, 0.9), true)
	p.add_child(l)
	p.z_index = 90
	layer_ui.add_child(p)
	p.reset_size()
	p.position = Vector2(_board_cx() - p.size.x / 2.0, _h() * 0.46 - 90)
	p.modulate.a = 0.0
	var tw := p.create_tween()
	tw.tween_property(p, "modulate:a", 1.0, 0.15)
	tw.tween_interval(1.6)
	tw.tween_property(p, "modulate:a", 0.0, 0.4)
	tw.tween_callback(p.queue_free)
# endregion


# region 输入
func _connect_card(v: CardView, zone: String) -> void:
	v.set_meta("zone", zone)
	v.gui_input.connect(_on_card_input.bind(v))
	v.mouse_entered.connect(_on_card_hover.bind(v, true))
	v.mouse_exited.connect(_on_card_hover.bind(v, false))
	var tag := v.equip_panel()
	if tag != null:
		# 签条上的点击/滚轮当作点在随从身上（滚轮会滚动左侧放大图的描述）
		tag.gui_input.connect(_on_card_input.bind(v))
		v.equip_hover.connect(_on_equip_hover.bind(v))


## 悬停装备签条：左侧大图单独显示这张装备卡，描述太长可以滚轮滚动
func _on_equip_hover(on: bool, v: CardView) -> void:
	if not is_instance_valid(v):
		return
	var eq := v.equipment()
	if on and not eq.is_empty():
		_show_preview(eq)
	else:
		preview.visible = false
		keyword_panel.visible = false
		history_panel.visible = false
		equip_preview.visible = false


func _on_card_hover(v: CardView, on: bool) -> void:
	if not is_instance_valid(v):
		return
	if on:
		_show_preview(v.data)
	else:
		preview.visible = false
		equip_preview.visible = false
		keyword_panel.visible = false
		history_panel.visible = false
		equip_preview.visible = false
	if v.get_meta("zone", "") == "hand":
		if on and not _dragging:
			_hover_hand = v
		elif not on and _hover_hand == v:
			_hover_hand = null
		_layout_hand(true)


func _show_preview(card: Dictionary) -> void:
	if card.is_empty():
		return
	preview.hide_sub = true
	preview.set_card(card)
	preview.set_highlight("")
	preview.visible = true
	var kws: Array = card.get("keywords", []) if card.get("keywords") is Array else []
	var lines := []
	var seen := {}
	for k in kws:
		var key := str(k)
		if seen.has(key):
			continue
		seen[key] = true
		if Net.keywords.has(key):
			lines.append("[color=#f5c862][b]%s[/b][/color]：%s" % [key, Net.keywords[key]])
	# 装备中的随从：大图右边并排显示装备卡，关键词说明再往右挪
	var eq: Dictionary = preview.equipment()
	equip_preview.visible = not eq.is_empty()
	var kw_x := 240.0
	if not eq.is_empty():
		equip_preview.set_card(eq)
		equip_preview.set_highlight("")
		kw_x += CardView.FULL_SIZE.x + 12
		lines.push_front("[color=#c8b6ff][b]装备中：%s[/b][/color]（攻击 +%d，生命 +%d）" % [str(eq.get("name", "")), int(eq.get("addAtk", 0)), int(eq.get("addHp", 0))])
	_show_history(card)
	# 副描述（如“X等于1”）放在关键词说明下面
	var sub := str(card.get("subMarkStr", "")).strip_edges().replace("[", "［").replace("]", "］")
	if sub != "":
		lines.append("[color=#9fb6ff][i]%s[/i][/color]" % sub)
	keyword_panel.position.x = kw_x
	if lines.is_empty():
		keyword_panel.visible = false
	else:
		keyword_label.text = "\n".join(lines)
		keyword_panel.visible = true
		keyword_panel.reset_size()


## 卡牌历史：最近 10 条，最新的在最下面
func _show_history(card: Dictionary) -> void:
	var hist: Array = card.get("history", []) if card.get("history") is Array else []
	if hist.is_empty():
		history_panel.visible = false
		return
	var rows := []
	for h in hist.slice(max(0, hist.size() - 10)):
		rows.append("· " + str(h))
	history_label.text = "\n".join(rows)
	history_panel.visible = true
	history_panel.reset_size()
	# 大图可能被缩放过，按实际显示大小摆在它正下方；放不下就往上挪，不超出屏幕底部
	var r := preview.get_global_rect()
	history_panel.position = Vector2(r.position.x, min(r.end.y + 8, _h() - history_panel.size.y - 8))


func _build_effects_panel() -> void:
	effects_panel = PanelContainer.new()
	effects_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	effects_panel.add_theme_stylebox_override("panel", _panel_box())
	effects_panel.visible = false
	effects_panel.z_index = 96
	var box := VBoxContainer.new()
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	box.add_theme_constant_override("separation", 8)
	effects_panel.add_child(box)
	_effects_text = Label.new()
	_effects_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_effects_text.custom_minimum_size = Vector2(320, 0)
	_effects_text.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_effects_text.add_theme_font_override("font", UI.font())
	_effects_text.add_theme_font_size_override("font_size", 14)
	_effects_text.add_theme_color_override("font_color", UI.TEXT)
	box.add_child(_effects_text)
	_effects_row = HBoxContainer.new()
	_effects_row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_effects_row.add_theme_constant_override("separation", 10)
	box.add_child(_effects_row)
	layer_ui.add_child(effects_panel)


## 悬停主战者的“状态与效果”：列出计数类状态，并把给主战者挂效果的卡牌原样画出来
func _on_leader_effects_hover(on: bool, statuses: Array, enemy: bool) -> void:
	if not on or statuses.is_empty():
		effects_panel.visible = false
		return
	for c in _effects_row.get_children():
		c.queue_free()
	var lines := ["【%s主战者的状态与效果】" % ("对方" if enemy else "我方")]
	var cards := []
	for st in statuses:
		if not (st is Dictionary):
			continue
		if st.get("type") == "status":
			lines.append("%s ×%s：%s" % [str(st.get("label", "")), str(int(st.get("value", 0))), str(st.get("description", ""))])
		elif st.get("card") is Dictionary:
			cards.append(st.get("card"))
		else:
			lines.append("效果：" + str(st.get("label", "")))
	if not cards.is_empty():
		lines.append("下列卡牌给主战者附加了效果：")
	_effects_text.text = "\n".join(lines)
	var s := 0.72
	for i in mini(cards.size(), 6):
		var holder := Control.new()
		holder.mouse_filter = Control.MOUSE_FILTER_IGNORE
		holder.custom_minimum_size = CardView.FULL_SIZE * s
		var v := CardView.new(cards[i], false)
		v.mouse_filter = Control.MOUSE_FILTER_IGNORE
		v.pivot_offset = Vector2.ZERO
		v.scale = Vector2(s, s)
		holder.add_child(v)
		_effects_row.add_child(holder)
	if cards.size() > 6:
		_effects_row.add_child(UI.label("…等 %d 张" % cards.size(), 14, UI.TEXT_DIM))
	effects_panel.visible = true
	effects_panel.reset_size()
	var lv: LeaderView = enemy_leader if enemy else my_leader
	var x := lv.position.x + 150
	var y := lv.position.y + 170 if enemy else lv.position.y - effects_panel.size.y - 8
	effects_panel.position = Vector2(clampf(x, 10, _w() - effects_panel.size.x - 10), clampf(y, 10, _h() - effects_panel.size.y - 10))


func _on_card_input(event: InputEvent, v: CardView) -> void:
	if game_over or not is_instance_valid(v):
		return
	var zone: String = v.get_meta("zone", "")
	# 滚轮：滚动左侧放大卡图的描述（战场上的紧凑卡牌没有描述，只能看放大图）
	var wd := CardView.wheel_dir(event)
	if wd != 0:
		if preview.visible:
			preview.scroll_desc(wd)
		accept_event()
		return
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_RIGHT and event.pressed:
		_cancel_mode()
		return
	if not (event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT):
		if event is InputEventMouseMotion and _press_view == v and not _dragging and zone == "hand" and mode == Mode.IDLE:
			if get_local_mouse_position().distance_to(_press_pos) > 12:
				_dragging = true
				v.z_index = 70
				_selected_hand = null
				preview.visible = false
				equip_preview.visible = false
				keyword_panel.visible = false
				history_panel.visible = false
		return
	if event.pressed:
		# 选目标中：点任何高亮的卡就是选中它
		if mode == Mode.TARGET or mode == Mode.SKILL_TARGET:
			if target_ids.has(v.card_id):
				_pick_target(v.card_id)
			return
		if mode == Mode.ATTACK:
			if zone == "enemy_area":
				_try_attack_target(v)
			elif v == attacker_view:
				_cancel_mode()
			return
		if zone == "hand":
			_press_view = v
			_press_pos = get_local_mouse_position()
			_dragging = false
		elif zone == "my_area" and my_turn and (v.data.get("canAttack") == true or v.data.get("canDash") == true):
			_begin_attack(v)
	else:
		# 松开
		if mode == Mode.ATTACK and attacker_view != null:
			var t := _attack_target_under_mouse()
			if t != null:
				_try_attack_target(t)
			return
		if zone == "hand" and _press_view == v:
			var was_drag := _dragging
			_dragging = false
			_press_view = null
			if was_drag:
				if get_local_mouse_position().y < _h() - HAND_CARD.y - 20:
					_remember_drop(get_global_mouse_position())
					play_hand(v)
				else:
					_layout_hand(true)
			else:
				# 单击：第一次选中抬起，第二次使用
				if _selected_hand == v:
					play_hand(v)
				else:
					_selected_hand = v
					hint.text = "再次点击或拖到战场上使用"
					_update_highlights()
					_layout_hand(true)


func _gui_input(event: InputEvent) -> void:
	# 点空白处：取消选择 / 退出选目标；在空白处按住拖动：框选多个随从一起攻击
	if event is InputEventMouseMotion and _boxing:
		_box_update(get_local_mouse_position())
		return
	if event is InputEventMouseButton and event.pressed:
		if event.button_index == MOUSE_BUTTON_RIGHT:
			_group_queue = []
			_boxing = false
			if _box_rect != null:
				_box_rect.visible = false
			_cancel_mode()
		elif event.button_index == MOUSE_BUTTON_LEFT:
			if mode == Mode.ATTACK:
				_cancel_mode()
			elif _selected_hand != null:
				_selected_hand = null
				hint.text = ""
				_update_highlights()
				_layout_hand(true)
			if mode == Mode.IDLE and my_turn and not game_over and _group_queue.is_empty():
				_box_begin(get_local_mouse_position())
	elif event is InputEventMouseButton and not event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		if _boxing:
			_box_end(get_local_mouse_position())
			return
		if mode == Mode.ATTACK and attacker_view != null:
			var t := _attack_target_under_mouse()
			if t != null:
				_try_attack_target(t)


func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		if event.keycode == KEY_ESCAPE:
			if effects_overlay.visible:
				effects_overlay.visible = false
				return
			_group_queue = []
			_cancel_mode()
		elif event.keycode == KEY_SPACE and visible:
			_on_end_pressed()


func _on_leader_input(event: InputEvent, enemy: bool) -> void:
	if game_over:
		return
	if not (event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT):
		return
	var lv := enemy_leader if enemy else my_leader
	if event.pressed:
		if mode == Mode.TARGET or mode == Mode.SKILL_TARGET:
			if target_ids.has(lv.leader_id):
				_pick_target(lv.leader_id)
		elif mode == Mode.ATTACK and enemy:
			_try_attack_target(enemy_leader)
	else:
		if mode == Mode.ATTACK and enemy and attacker_view != null and _attack_target_under_mouse() == enemy_leader:
			_try_attack_target(enemy_leader)


## 使用一张手牌：play::<序号>
func play_hand(v: CardView) -> void:
	var order := _hand_order()
	var idx := order.find(v)
	if idx < 0:
		return
	_selected_hand = null
	hint.text = ""
	var choices = v.data.get("choices")
	if choices is Array and not (choices as Array).is_empty():
		_show_choice(v, idx, choices)
		return
	_send_play(v, idx, "")


func _send_play(v: CardView, idx: int, suffix: String) -> void:
	_pending_play = v
	v.z_index = 70
	# 先抬到出牌位，等服务端回应（成功会刷新棋盘，失败会发 warn，需要目标会发 target）
	var tw := v.create_tween().set_parallel(true)
	tw.tween_property(v, "position", Vector2(_board_cx() - HAND_CARD.x / 2.0, _h() * 0.60 - HAND_CARD.y / 2.0), 0.18)
	tw.tween_property(v, "rotation_degrees", 0.0, 0.18)
	tw.tween_property(v, "scale", Vector2(1.05, 1.05), 0.18)
	_actions_this_turn += 1
	Net.send("play::%d%s" % [idx + 1, suffix])
	# 兜底：服务端没有任何回应（例如被静默忽略）时，1.5 秒后放回手牌。
	# 用 weakref：卡牌可能已经打出并被释放，直接捕获会报“lambda 捕获对象已释放”
	var pending: WeakRef = weakref(v)
	get_tree().create_timer(1.5).timeout.connect(func():
		var pv = pending.get_ref()
		if pv != null and _pending_play == pv and mode == Mode.IDLE:
			_restore_pending())


func _restore_pending() -> void:
	if _pending_play != null and is_instance_valid(_pending_play):
		_pending_play = null
		_layout_hand(true)
	else:
		_pending_play = null


## 某个随从当前能攻击的目标（守护规则与服务端 GameHandler 一致：对方有守护时只能打守护，“无视守护”除外）
func _attack_targets(v: CardView) -> Array:
	var out := []
	var guards := []
	for e in enemy_area_views.values():
		if _has_kw(e.data, "守护"):
			guards.append(e.card_id)
	var must_guard := not guards.is_empty() and not _has_kw(v.data, "无视守护")
	for e in enemy_area_views.values():
		if str(e.data.get("TYPE", "")) == "FOLLOW" and (not must_guard or guards.has(e.card_id)):
			out.append(e.card_id)
	if v.data.get("canAttack") == true and not must_guard:
		out.append(enemy_leader.leader_id)
	return out


func _begin_attack(v: CardView) -> void:
	mode = Mode.ATTACK
	attacker_view = v
	_group = []
	target_ids = _attack_targets(v)
	_arrow_from = v.position + v.size / 2.0
	_show_arrow()
	hint.text = "选择攻击目标（右键取消）"
	if has_pacifist():
		hint.text = "注意：反战之战生效中，攻击会直接判负！"
		_toast("反战之战生效中：发起攻击会直接判负")
	_set_end_button()
	_update_highlights()


## 我方主战者身上是否有“反战之战”（攻击即判负）
func has_pacifist() -> bool:
	var me = board.get("me")
	if not (me is Dictionary) or not (me.get("leaderStatuses") is Array):
		return false
	for st in me["leaderStatuses"]:
		if st is Dictionary and str(st.get("label", "")).contains("反战"):
			return true
		if st is Dictionary and st.get("card") is Dictionary and str(st["card"].get("name", "")).contains("反战"):
			return true
	return false


func _attack_target_under_mouse() -> Control:
	var m := get_global_mouse_position()
	for e in enemy_area_views.values():
		if e.get_global_rect().has_point(m) and target_ids.has(e.card_id):
			return e
	if enemy_leader.portrait.get_global_rect().has_point(m) and target_ids.has(enemy_leader.leader_id):
		return enemy_leader
	return null


# region 框选群攻
func _can_attack(v: CardView) -> bool:
	return v.data.get("canAttack") == true or v.data.get("canDash") == true


func _box_begin(pos: Vector2) -> void:
	_box_start = pos
	_boxing = true


func _box_update(pos: Vector2) -> void:
	if not _boxing:
		return
	var r := Rect2(_box_start, Vector2.ZERO).expand(pos)
	if r.size.length() < 10.0:
		return
	if _box_rect == null:
		_box_rect = Panel.new()
		_box_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_box_rect.add_theme_stylebox_override("panel", UI.box(Color(0.45, 0.85, 1.0, 0.12), 4, Color(0.55, 0.9, 1.0, 0.9), 2))
		_box_rect.z_index = 90
		layer_fx.add_child(_box_rect)
	_box_rect.visible = true
	_box_rect.position = r.position
	_box_rect.size = r.size
	# 预览：框住的可攻击随从先亮起来
	for v in my_area_views.values():
		if _can_attack(v):
			v.set_highlight("selected" if r.intersects(Rect2(v.position, v.size)) else "attack")


func _box_end(pos: Vector2) -> void:
	if not _boxing:
		return
	_boxing = false
	var r := Rect2(_box_start, Vector2.ZERO).expand(pos)
	if _box_rect != null:
		_box_rect.visible = false
	if r.size.length() < 10.0:
		return
	var picked: Array = []
	for id in _ids(board.get("me", {}).get("area", [])):   # 按场上从左到右的顺序
		var v: CardView = my_area_views.get(id)
		if v != null and _can_attack(v) and r.intersects(Rect2(v.position, v.size)):
			picked.append(v)
	if picked.is_empty():
		_update_highlights()
	elif picked.size() == 1:
		_begin_attack(picked[0])
	else:
		_begin_group_attack(picked)


## 多个攻击者：目标取它们共同能打的（有的只有突进不能打脸，就只能选随从）
func _begin_group_attack(views: Array) -> void:
	mode = Mode.ATTACK
	attacker_view = views[0]
	_group = []
	var common: Array = _attack_targets(views[0])
	var c := Vector2.ZERO
	for v in views:
		_group.append(v.card_id)
		c += v.position + v.size / 2.0
		var mine := _attack_targets(v)
		common = common.filter(func(id): return mine.has(id))
	target_ids = common
	_arrow_from = c / views.size()
	_show_arrow()
	hint.text = "已选 %d 个随从，选择共同的攻击目标（右键取消）" % views.size()
	if target_ids.is_empty():
		hint.text = "选中的随从没有共同可攻击的目标"
	if has_pacifist():
		hint.text = "注意：反战之战生效中，攻击会直接判负！"
	_set_end_button()
	_update_highlights()


## 选定目标后开始依次攻击；每次攻击后等服务端刷新棋盘再打下一个
func _start_group_attack(t: Control) -> void:
	var tid := -1 if t == enemy_leader else (t as CardView).card_id
	if not target_ids.has(enemy_leader.leader_id if tid == -1 else tid):
		_toast("选中的随从不能一起攻击这个目标")
		return
	_group_target = tid
	_group_queue = _group.duplicate()
	_group = []
	_group_next()


func _group_next() -> void:
	_group_waiting = false
	if game_over or not my_turn:
		_group_queue = []   # 对局结束或回合已经过去，剩下的不再攻击
		return
	while not _group_queue.is_empty():
		var id: int = _group_queue.pop_front()
		var v: CardView = my_area_views.get(id)
		if v == null or not is_instance_valid(v) or not _can_attack(v):
			continue   # 已经阵亡或不能再攻击
		var target: Control = enemy_leader
		if _group_target != -1:
			target = enemy_area_views.get(_group_target)
			if target == null or not is_instance_valid(target):
				_toast("目标已被消灭，停止群攻")
				_group_queue = []
				return
		var ts := _attack_targets(v)
		if not ts.has(enemy_leader.leader_id if _group_target == -1 else _group_target):
			continue
		attacker_view = v
		target_ids = ts
		mode = Mode.ATTACK
		_group_waiting = true
		_try_attack_target(target)
		# 兜底：服务端没回应时 2.5 秒后继续下一个
		var q_len := _group_queue.size()
		get_tree().create_timer(2.5).timeout.connect(func():
			if _group_waiting and _group_queue.size() == q_len:
				_group_next())
		return


## 棋盘刷新后（_apply_board 末尾调用）：如果在群攻中，稍等动画再打下一个
func _group_after_board() -> void:
	if _group_waiting:
		_group_waiting = false
		get_tree().create_timer(0.45).timeout.connect(func():
			if not game_over and my_turn:
				_group_next()
			else:
				_group_queue = [])
# endregion


func _try_attack_target(t: Control) -> void:
	if _group.size() > 1:
		_start_group_attack(t)
		return
	if attacker_view == null or not is_instance_valid(attacker_view):
		_cancel_mode()
		return
	var me_area: Array = board.get("me", {}).get("area", [])
	var en_area: Array = board.get("enemy", {}).get("area", [])
	var a_idx := _ids(me_area).find(attacker_view.card_id)
	var t_idx := 0
	var target_pos := enemy_leader.portrait_center()
	if t is CardView:
		if not target_ids.has(t.card_id):
			if _enemy_has_guard() and not _has_kw(attacker_view.data, "无视守护"):
				_toast("必须先攻击带有守护的随从")
			return
		t_idx = _ids(en_area).find(t.card_id) + 1
		target_pos = t.position + t.size / 2.0
	elif t == enemy_leader:
		if not target_ids.has(enemy_leader.leader_id):
			_toast("必须先攻击带有守护的随从" if _enemy_has_guard() and not _has_kw(attacker_view.data, "无视守护") else "该随从本回合不能攻击主战者")
			return
	if a_idx < 0 or (t is CardView and t_idx <= 0):
		_cancel_mode()
		return
	var a := attacker_view
	var cmd := "attack::%d %d" % [a_idx + 1, t_idx]
	_cancel_mode()
	_actions_this_turn += 1
	_lunge(a, target_pos, func():
		if not game_over:
			Net.send(cmd))


## 冲撞动画：后摆 → 冲向目标 → 撞击（回调发送指令）→ 回位
func _lunge(v: CardView, target_center: Vector2, on_hit: Callable) -> void:
	var home := v.position
	var c := home + v.size / 2.0
	var dir := (target_center - c)
	var hit_pos := home + dir * 0.78
	v.z_index = 45
	var tw := v.create_tween()
	tw.tween_property(v, "position", home - dir.normalized() * 22, 0.12).set_ease(Tween.EASE_OUT)
	tw.tween_property(v, "position", hit_pos, 0.14).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.tween_callback(func():
		_burst(target_center, Color(1, 0.8, 0.4), 24)
		_shake(6.0, 0.16)
		if on_hit.is_valid():
			on_hit.call())
	tw.tween_property(v, "position", home, 0.22).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	tw.tween_callback(func(): v.z_index = 0)


func _enter_target_mode(pref: String, lists: Variant, m: Mode) -> void:
	if not (lists is Array) or (lists as Array).is_empty():
		return
	mode = m
	target_pref = pref
	target_lists = lists
	target_step = 0
	target_picks = []
	_load_target_step()
	if _pending_play != null and is_instance_valid(_pending_play):
		_arrow_from = _pending_play.position + _pending_play.size / 2.0
	elif m == Mode.SKILL_TARGET:
		_arrow_from = my_leader.portrait_center()
	else:
		_arrow_from = Vector2(_board_cx(), _h() * 0.8)
	_show_arrow()
	_set_end_button()
	_auto_drop_target()


func _remember_drop(global_pos: Vector2) -> void:
	_drop_pos = global_pos
	_drop_ms = Time.get_ticks_msec()


## 松手的位置正好在可选目标上：直接以它为目标（只处理第一个目标，后面的步骤照常点选）
func _auto_drop_target() -> void:
	var pos := _drop_pos
	_drop_pos = Vector2.INF
	if pos == Vector2.INF or Time.get_ticks_msec() - _drop_ms > 3000 or target_ids.is_empty():
		return
	var id := _target_at(pos)
	if id != 0:
		auto_drop_picks += 1
		_pick_target(id)


func _target_at(global_pos: Vector2) -> int:
	for views in [enemy_area_views, my_area_views]:
		for v in views.values():
			if is_instance_valid(v) and target_ids.has(v.card_id) and v.get_global_rect().has_point(global_pos):
				return v.card_id
	for lv in [enemy_leader, my_leader]:
		if target_ids.has(lv.leader_id) and lv.portrait.get_global_rect().grow(6).has_point(global_pos):
			return lv.leader_id
	return 0


func _on_skill_drag(started: bool, global_pos: Vector2) -> void:
	if started:
		if not my_turn or game_over or mode != Mode.IDLE:
			return
		_skill_dragging = true
		_arrow_from = my_leader.portrait_center()
		_show_arrow()
		hint.text = "拖到目标上松手使用技能"
		return
	if not _skill_dragging:
		return
	_skill_dragging = false
	_hide_arrow()
	hint.text = ""
	if global_pos == Vector2.INF:
		return   # 拖回按钮上松手：取消
	_remember_drop(global_pos)
	_on_skill_pressed()


func _load_target_step() -> void:
	target_ids = []
	var lst = target_lists[target_step]
	if lst is Array:
		for o in lst:
			if o is Dictionary and o.get("id") != null and not target_picks.has(int(o["id"])):
				target_ids.append(int(o["id"]))   # 前面步骤选过的目标不能再选（服务端会拒绝重复目标）
	if target_ids.is_empty() and target_step > 0:
		_finish_targets()   # 第二步没有别的可选了，直接按已选的出牌
		return
	if mode == Mode.SKILL_TARGET:
		hint.text = "选择技能目标（右键取消）"
	elif target_step == 0:
		hint.text = "选择效果目标（右键取消）"
	else:
		hint.text = "选择第二个目标"
	_update_highlights()


func _pick_target(id: int) -> void:
	target_picks.append(id)
	if mode == Mode.SKILL_TARGET:
		var cmd := "skill::%d" % id
		_cancel_mode(true)
		Net.send(cmd)
		return
	if target_step + 1 < target_lists.size() and target_lists[target_step + 1] is Array and not (target_lists[target_step + 1] as Array).is_empty():
		target_step += 1
		_load_target_step()
		return
	_finish_targets()


func _finish_targets() -> void:
	var cmd2 := "play::" + target_pref + " " + " ".join(target_picks.map(func(x): return str(x)))
	_cancel_mode(true)
	Net.send(cmd2)


## 退出攻击/选目标状态。keep_pending=true 时刚选完目标，出牌还在等服务端结算，不要把卡放回手牌
func _cancel_mode(keep_pending := false) -> void:
	mode = Mode.IDLE
	attacker_view = null
	_group = []
	target_ids = []
	target_lists = []
	target_picks = []
	hint.text = ""
	_hide_arrow()
	if not keep_pending:
		_restore_pending()
	_set_end_button()
	_update_highlights()


func _show_arrow() -> void:
	arrow.visible = true
	arrow_head.visible = true


func _hide_arrow() -> void:
	arrow.visible = false
	arrow_head.visible = false


func _draw_arrow(from: Vector2, to: Vector2) -> void:
	var pts := PackedVector2Array()
	var mid := (from + to) / 2.0 + Vector2(0, -min(160.0, from.distance_to(to) * 0.35))
	for i in 21:
		var t := i / 20.0
		pts.append(from.lerp(mid, t).lerp(mid.lerp(to, t), t))
	arrow.points = pts
	arrow_head.position = to
	arrow_head.rotation = (to - pts[18]).angle()


func _on_end_pressed() -> void:
	var state: String = end_btn.get_meta("state", "enemy")
	if state == "cancel":
		_cancel_mode()
		return
	if state != "mine" or not my_turn or game_over:
		return
	my_turn = false
	_set_end_button()
	_update_highlights()
	Net.send("end")


func _on_skill_pressed() -> void:
	if not my_turn or game_over:
		return
	_cancel_mode()
	_actions_this_turn += 1
	Net.send("skill")
# endregion


# region 换牌 / 发现 / 结算
func _show_swap(cards: Array) -> void:
	reset()
	visible = true
	for c in swap_row.get_children():
		c.queue_free()
	for i in cards.size():
		var v := CardView.new(cards[i], false)
		v.gui_input.connect(func(e):
			if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT and swap_confirm.visible:
				v.set_marked(not v.marked))
		v.mouse_entered.connect(_show_preview.bind(cards[i]))
		swap_row.add_child(_holder(v, 1.25))
	swap_confirm.visible = true
	swap_wait.visible = false
	swap_overlay.visible = true
	swap_overlay.modulate.a = 0.0
	swap_overlay.create_tween().tween_property(swap_overlay, "modulate:a", 1.0, 0.3)


## 把卡牌放进一个固定大小的容器里再缩放，避免容器改变卡牌尺寸导致点击区域和画面不一致
func _holder(v: CardView, k: float) -> Control:
	var h := Control.new()
	h.custom_minimum_size = v.size * k
	h.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.pivot_offset = Vector2.ZERO
	v.scale = Vector2(k, k)
	h.add_child(v)
	return h


func confirm_swap() -> void:
	var picks := []
	var kids := swap_row.get_children()
	for i in kids.size():
		var v := kids[i].get_child(0) as CardView
		if v and v.marked:
			picks.append(str(i + 1))
	swap_confirm.visible = false
	swap_wait.visible = true
	preview.visible = false
	equip_preview.visible = false
	keyword_panel.visible = false
	history_panel.visible = false
	Net.send("swap::" + " ".join(picks))


func _show_discover(cards: Array) -> void:
	for c in discover_row.get_children():
		c.queue_free()
	for i in cards.size():
		var v := CardView.new(cards[i], false)
		var idx := i + 1
		v.gui_input.connect(func(e):
			if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
				choose_discover(idx))
		v.mouse_entered.connect(_show_preview.bind(cards[i]))
		discover_row.add_child(_holder(v, 1.25))
	discover_overlay.visible = true


func choose_discover(idx: int) -> void:
	if not discover_overlay.visible:
		return
	discover_overlay.visible = false
	Net.send("discover::%d" % idx)


func _show_result(text: String) -> void:
	game_over = true
	my_turn = false
	_cancel_mode()
	_set_end_button()
	var win := text.contains("赢") or text.contains("胜")
	var lines := text.split("\n")
	result_title.text = "胜利" if win else "失败"
	result_title.add_theme_color_override("font_color", UI.GOLD if win else Color(0.75, 0.75, 0.82))
	result_text.text = "\n".join(lines.slice(1)) if lines.size() > 1 else text
	result_overlay.visible = true
	result_overlay.modulate.a = 0.0
	result_title.scale = Vector2(2.2, 2.2)
	var tw := result_overlay.create_tween()
	tw.tween_property(result_overlay, "modulate:a", 1.0, 0.4)
	tw.parallel().tween_property(result_title, "scale", Vector2.ONE, 0.45).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if win:
		for i in 6:
			get_tree().create_timer(0.15 * i).timeout.connect(func():
				_burst(Vector2(randf_range(0.2, 0.8) * _w(), randf_range(0.2, 0.5) * _h()), Color.from_hsv(randf(), 0.6, 1.0), 40))
# endregion


## 手牌里的灵魂绑定卡（soulBindId）和场上绑定对象之间的淡紫色细线，线上有光点缓缓流向绑定对象
class SoulBindLines extends Control:
	var battle
	var _t := 0.0

	func _process(delta: float) -> void:
		_t += delta
		queue_redraw()

	func _center(v: Control, top: bool) -> Vector2:
		var local := Vector2(v.size.x / 2.0, 0.0 if top else v.size.y)
		return get_global_transform().affine_inverse() * (v.get_global_transform() * local)

	func _draw() -> void:
		if battle == null:
			return
		for hid in battle.my_hand_views:
			var hv: Control = battle.my_hand_views[hid]
			if not is_instance_valid(hv) or not hv.visible:
				continue
			var bind = hv.data.get("soulBindId")
			if bind == null or not battle.my_area_views.has(int(bind)):
				continue
			var av: Control = battle.my_area_views[int(bind)]
			if not is_instance_valid(av) or not av.visible:
				continue
			var a := _center(hv, true)
			var b := _center(av, false)
			var ctrl := (a + b) / 2.0 + Vector2((b.x - a.x) * -0.15, -40)
			var pts := PackedVector2Array()
			for i in 25:
				var t := i / 24.0
				pts.append(a.lerp(ctrl, t).lerp(ctrl.lerp(b, t), t))
			draw_polyline(pts, Color(0.72, 0.58, 1.0, 0.10), 6.0, true)   # 柔光
			draw_polyline(pts, Color(0.80, 0.70, 1.0, 0.32), 1.6, true)
			for k in 3:   # 三个光点从手牌流向绑定对象
				var t := fmod(_t * 0.35 + k / 3.0, 1.0)
				var q := a.lerp(ctrl, t).lerp(ctrl.lerp(b, t), t)
				var alpha := sin(t * PI) * 0.6
				draw_circle(q, 4.5, Color(0.80, 0.65, 1.0, alpha * 0.35))
				draw_circle(q, 2.0, Color(0.95, 0.90, 1.0, alpha))
			draw_circle(b, 3.0, Color(0.85, 0.75, 1.0, 0.45))
