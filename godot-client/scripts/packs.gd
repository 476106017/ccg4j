class_name PackScreen
extends SubScreen
## 抽卡：选择卡包，消耗 1 张抽奖券开 10 张卡，逐张翻开。
## 接口：GET /api/user/packs、POST /api/user/open-pack {packCode}

var tickets_label: Label
var pack_grid: GridContainer
var tickets := 0
var packs: Array = []
var last_pack := ""

var _reveal: ColorRect
var _reveal_grid: GridContainer
var _reveal_title: Label
var _reveal_buttons: HBoxContainer
var _flip_all_btn: Button
var _again_btn: Button
var _cells: Array = []       ## [{back, face, card, flipped}]


func _init() -> void:
	super("抽卡")
	tickets_label = UI.label("", 22, UI.GOLD, true)
	header.right.add_child(tickets_label)
	var tip := UI.label("每包 10 张卡，至少 1 张银卡以上。多余的卡可以在“卡牌收藏”里分解成奥术之尘。", 17, UI.TEXT_DIM)
	body.add_child(tip)
	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	body.add_child(scroll)
	pack_grid = GridContainer.new()
	pack_grid.columns = 3
	pack_grid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	pack_grid.add_theme_constant_override("h_separation", 20)
	pack_grid.add_theme_constant_override("v_separation", 20)
	scroll.add_child(pack_grid)
	_build_reveal()


func _build_reveal() -> void:
	_reveal = ColorRect.new()
	_reveal.color = Color(0.01, 0.01, 0.04, 0.9)
	_reveal.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_reveal.mouse_filter = Control.MOUSE_FILTER_STOP
	_reveal.visible = false
	add_child(_reveal)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_reveal.add_child(center)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 22)
	center.add_child(v)
	_reveal_title = UI.label("", 34, UI.GOLD, true)
	_reveal_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(_reveal_title)
	_reveal_grid = GridContainer.new()
	_reveal_grid.columns = 5
	_reveal_grid.add_theme_constant_override("h_separation", 22)
	_reveal_grid.add_theme_constant_override("v_separation", 18)
	v.add_child(_reveal_grid)
	var hint := UI.label("点击卡背翻开", 17, UI.TEXT_DIM)
	hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(hint)
	_reveal_buttons = HBoxContainer.new()
	_reveal_buttons.alignment = BoxContainer.ALIGNMENT_CENTER
	_reveal_buttons.add_theme_constant_override("separation", 22)
	v.add_child(_reveal_buttons)
	_flip_all_btn = UI.button("全部翻开", true, 20)
	_flip_all_btn.custom_minimum_size = Vector2(180, 50)
	_flip_all_btn.pressed.connect(flip_all)
	_reveal_buttons.add_child(_flip_all_btn)
	_again_btn = UI.button("再开一包", true, 20)
	_again_btn.custom_minimum_size = Vector2(180, 50)
	_again_btn.pressed.connect(func(): open_pack(last_pack))
	_reveal_buttons.add_child(_again_btn)
	var done := UI.button("完成", false, 20)
	done.custom_minimum_size = Vector2(160, 50)
	done.pressed.connect(func():
		flip_all()
		_reveal.visible = false)
	_reveal_buttons.add_child(done)


func on_show() -> void:
	_reveal.visible = false
	reload()


func reload() -> void:
	begin_loading("正在读取卡包……")
	var r: Dictionary = await Net.api("/api/user/packs")
	if not r.ok:
		toast("读取卡包失败：" + str(r.message), true)
		end_loading()
		return
	var d: Dictionary = r.data if r.data is Dictionary else {}
	tickets = int(d.get("tickets", 0) if d.get("tickets") != null else 0)
	packs = d.get("packs") if d.get("packs") is Array else []
	_update_tickets()
	_build_pack_tiles()
	end_loading()


func _update_tickets() -> void:
	tickets_label.text = "抽奖券 %d" % tickets


func _build_pack_tiles() -> void:
	for c in pack_grid.get_children():
		c.queue_free()
	var i := 0
	for p in packs:
		if not (p is Dictionary):
			continue
		pack_grid.add_child(_pack_tile(p, i))
		i += 1


func _pack_tile(p: Dictionary, index: int) -> Control:
	var tile := UI.panel(Color(0.07, 0.08, 0.16, 0.9), 16, 18)
	tile.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	tile.custom_minimum_size = Vector2(440, 210)
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 18)
	tile.add_child(h)
	# 卡包封面：用卡背 + 按卡包代码变化的色调
	var cover_box := Control.new()
	cover_box.custom_minimum_size = Vector2(120, 168)
	h.add_child(cover_box)
	var cover := CardView.new({}, false, true)
	cover.pivot_offset = Vector2.ZERO
	cover.scale = Vector2(0.8, 0.8)
	cover.mouse_filter = Control.MOUSE_FILTER_IGNORE
	cover.modulate = Color.from_hsv(fmod(0.12 * index + 0.62, 1.0), 0.35, 1.0)
	cover_box.add_child(cover)
	var v := VBoxContainer.new()
	v.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	v.add_theme_constant_override("separation", 8)
	h.add_child(v)
	v.add_child(UI.label(str(p.get("name", "卡包")), 24, UI.GOLD, true))
	var desc := UI.label(str(p.get("description", "")), 16, UI.TEXT_DIM)
	desc.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	desc.size_flags_vertical = Control.SIZE_EXPAND_FILL
	v.add_child(desc)
	var code := str(p.get("code", ""))
	var open := UI.button("开启（1 张券）", true, 18)
	open.custom_minimum_size = Vector2(0, 46)
	open.pressed.connect(func(): open_pack(code))
	v.add_child(open)
	return tile


func open_pack(code: String) -> void:
	if busy or code == "":
		return
	if tickets <= 0:
		toast("抽奖券不足", true)
		return
	busy = true
	last_pack = code
	var r: Dictionary = await Net.api("/api/user/open-pack", HTTPClient.METHOD_POST, {"packCode": code})
	busy = false
	if not r.ok:
		toast("开包失败：" + str(r.message), true)
		return
	var d: Dictionary = r.data if r.data is Dictionary else {}
	tickets = int(d.get("remainingTickets", tickets - 1))
	_update_tickets()
	var cards: Array = d.get("cards") if d.get("cards") is Array else []
	var pack_name := code
	for p in packs:
		if p is Dictionary and str(p.get("code", "")) == code:
			pack_name = str(p.get("name", code))
	_show_reveal(pack_name, cards)


func _show_reveal(pack_name: String, cards: Array) -> void:
	for c in _reveal_grid.get_children():
		c.queue_free()
	_cells.clear()
	_reveal_title.text = pack_name
	# 本包每张卡抽到几张：开包后的数量不超过本包抽到的数量，说明是新卡
	var drawn := {}
	for c in cards:
		if c is Dictionary:
			drawn[str(c.get("code", ""))] = int(drawn.get(str(c.get("code", "")), 0)) + 1
	var i := 0
	for raw in cards:
		if not (raw is Dictionary):
			continue
		var card := Catalog.to_view(raw)
		var is_new := int(raw.get("quantity", 0)) <= int(drawn.get(card.code, 0))
		var cell := Control.new()
		cell.custom_minimum_size = CardView.FULL_SIZE
		_reveal_grid.add_child(cell)
		var face := CardView.new(card, false, false)
		face.visible = false
		cell.add_child(face)
		var back := CardView.new({}, false, true)
		cell.add_child(back)
		var entry := {"back": back, "face": face, "card": card, "flipped": false, "new": is_new, "cell": cell}
		_cells.append(entry)
		back.gui_input.connect(func(e):
			if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
				_flip(entry))
		# 发牌动画
		back.modulate.a = 0.0
		back.position = Vector2(0, -40)
		var tw := back.create_tween()
		tw.tween_interval(0.05 * i)
		tw.tween_property(back, "modulate:a", 1.0, 0.18)
		tw.parallel().tween_property(back, "position", Vector2.ZERO, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		i += 1
	_reveal.visible = true
	_update_reveal_buttons()


func _flip(entry: Dictionary) -> void:
	if entry.flipped:
		return
	entry.flipped = true
	var back: CardView = entry.back
	var face: CardView = entry.face
	var tw := back.create_tween()
	tw.tween_property(back, "scale:x", 0.0, 0.12)
	tw.tween_callback(func():
		back.visible = false
		face.visible = true
		face.scale = Vector2(0.0, 1.0))
	tw.tween_property(face, "scale:x", 1.0, 0.14)
	var rarity := str(entry.card.rarity)
	if rarity in ["GOLD", "RAINBOW", "LEGENDARY"]:
		tw.tween_callback(func():
			face.set_highlight("selected")
			_pop_label(entry.cell, Catalog.RARITY_NAMES.get(rarity, rarity) + "!", UI.RARITY_COLORS.get(rarity, UI.GOLD)))
	if entry.new:
		tw.tween_callback(func(): _new_tag(entry.cell))
	_update_reveal_buttons()


func flip_all() -> void:
	var delay := 0.0
	for e in _cells:
		if not e.flipped:
			var entry: Dictionary = e
			get_tree().create_timer(delay).timeout.connect(func(): _flip(entry))
			delay += 0.08
	# 按钮状态在最后一张翻完后更新
	get_tree().create_timer(delay + 0.05).timeout.connect(_update_reveal_buttons)


func all_flipped() -> bool:
	for e in _cells:
		if not e.flipped:
			return false
	return true


func _update_reveal_buttons() -> void:
	var done := all_flipped()
	_flip_all_btn.visible = not done
	_again_btn.visible = done
	_again_btn.disabled = tickets <= 0
	_again_btn.text = "再开一包（剩 %d 券）" % tickets


func _pop_label(cell: Control, text: String, color: Color) -> void:
	var l := UI.label(text, 26, color, true)
	l.add_theme_constant_override("outline_size", 8)
	l.position = Vector2(0, CardView.FULL_SIZE.y * 0.35)
	l.size = Vector2(CardView.FULL_SIZE.x, 40)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.pivot_offset = l.size / 2.0
	cell.add_child(l)
	l.scale = Vector2(2, 2)
	var tw := l.create_tween()
	tw.tween_property(l, "scale", Vector2.ONE, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_interval(0.8)
	tw.tween_property(l, "modulate:a", 0.0, 0.4)
	tw.tween_callback(l.queue_free)


func _new_tag(cell: Control) -> void:
	var b := UI.badge(Color(0.85, 0.2, 0.25), 44, "NEW", 13)
	b.position = Vector2(CardView.FULL_SIZE.x - 30, -12)
	cell.add_child(b)
