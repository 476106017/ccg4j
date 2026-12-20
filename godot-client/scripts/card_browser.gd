class_name CardBrowser
extends VBoxContainer
## 可复用的卡牌浏览器：上方筛选栏 + 分页卡牌网格（滚轮或左右按钮翻页）。
## 收藏、卡组编辑、弥留之国签证卡组都用它。
##
## 用法：browser.source = 卡牌数组（Catalog.to_view 的格式）；browser.counts = code -> 数量；
##       连接 card_pressed(card, button) 处理点击（左键/右键）。

signal card_pressed(card: Dictionary, button: int)
signal card_hovered(card: Dictionary)

var source: Array = []:
	set(v):
		source = v
		_page = 0
		refresh()
var counts: Dictionary = {}           ## code -> 数量（显示在卡牌下方，0 时卡牌变暗）
var show_counts := true
var dim_unowned := true
var card_scale := 0.9         ## 期望的卡牌缩放
## 额外的角标文字（例如卡组编辑里显示“已放入 2”），返回空字符串则不显示
var badge_fn: Callable = Callable()

var _filtered: Array = []
var _page := 0
var _per_page := 1
var _grid: GridContainer
var _grid_box: Control
var _page_label: Label
var _search: LineEdit
var _job: OptionButton
var _type: OptionButton
var _rarity: OptionButton
var _owned: CheckBox
var _cost_buttons: Array = []
var _cost := -1
var _relayout_pending := false
var _eff_scale := 0.9          ## 实际缩放：在 card_scale 基础上微调，让整数行刚好铺满高度


func _init(with_owned_filter := true) -> void:
	size_flags_horizontal = Control.SIZE_EXPAND_FILL
	size_flags_vertical = Control.SIZE_EXPAND_FILL
	add_theme_constant_override("separation", 10)
	_build_filters(with_owned_filter)
	_grid_box = Control.new()
	_grid_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_grid_box.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_grid_box.clip_contents = true
	_grid_box.mouse_filter = Control.MOUSE_FILTER_PASS
	_grid_box.gui_input.connect(_on_grid_input)
	_grid_box.resized.connect(_queue_relayout)
	add_child(_grid_box)
	_grid = GridContainer.new()
	_grid.add_theme_constant_override("h_separation", 14)
	_grid.add_theme_constant_override("v_separation", 12)
	_grid.mouse_filter = Control.MOUSE_FILTER_PASS
	_grid_box.add_child(_grid)

	var pager := HBoxContainer.new()
	pager.alignment = BoxContainer.ALIGNMENT_CENTER
	pager.add_theme_constant_override("separation", 16)
	add_child(pager)
	var prev := UI.button("◀", false, 18)
	prev.custom_minimum_size = Vector2(56, 38)
	prev.pressed.connect(func(): turn_page(-1))
	pager.add_child(prev)
	_page_label = UI.label("", 18, UI.TEXT_DIM)
	_page_label.custom_minimum_size = Vector2(150, 0)
	_page_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	pager.add_child(_page_label)
	var next := UI.button("▶", false, 18)
	next.custom_minimum_size = Vector2(56, 38)
	next.pressed.connect(func(): turn_page(1))
	pager.add_child(next)


# region 筛选栏
func _build_filters(with_owned: bool) -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	add_child(row)
	_search = UI.line_edit("搜索名字 / 效果 / 关键词")
	_search.custom_minimum_size = Vector2(230, 40)
	_search.add_theme_font_size_override("font_size", 16)
	_search.text_changed.connect(func(_t): _on_filter_changed())
	row.add_child(_search)
	_job = _option(["全部职业"])
	_job.custom_minimum_size = Vector2(130, 40)
	row.add_child(_job)
	_type = _option(["全部类型", "随从", "法术", "护符", "装备"])
	row.add_child(_type)
	var rnames := ["全部稀有度"]
	for r in Catalog.RARITY_ORDER:
		rnames.append(Catalog.RARITY_NAMES[r])
	_rarity = _option(rnames)
	row.add_child(_rarity)
	if with_owned:
		_owned = CheckBox.new()
		_owned.text = "只看已拥有"
		_owned.focus_mode = Control.FOCUS_NONE
		_owned.add_theme_font_override("font", UI.font())
		_owned.add_theme_font_size_override("font_size", 16)
		_owned.add_theme_color_override("font_color", UI.TEXT)
		_owned.toggled.connect(func(_b): _on_filter_changed())
		row.add_child(_owned)

	var costs := HBoxContainer.new()
	costs.add_theme_constant_override("separation", 4)
	add_child(costs)
	var cl := UI.label("费用", 16, UI.TEXT_DIM)
	cl.custom_minimum_size = Vector2(40, 0)
	costs.add_child(cl)
	for i in range(-1, 8):
		var b := UI.button("全" if i < 0 else ("7+" if i == 7 else str(i)), false, 16)
		b.toggle_mode = true
		b.custom_minimum_size = Vector2(42, 34)
		var cost := i
		b.pressed.connect(func(): _set_cost(cost))
		costs.add_child(b)
		_cost_buttons.append(b)
	_set_cost(-1, false)


func _option(items: Array) -> OptionButton:
	var o := OptionButton.new()
	o.focus_mode = Control.FOCUS_NONE
	o.add_theme_font_override("font", UI.font())
	o.add_theme_font_size_override("font_size", 16)
	o.add_theme_stylebox_override("normal", UI.box(Color(0.10, 0.12, 0.22), 8, Color(0.4, 0.45, 0.62), 1))
	o.add_theme_stylebox_override("hover", UI.box(Color(0.14, 0.17, 0.30), 8, UI.GOLD_DIM, 1))
	o.add_theme_stylebox_override("pressed", UI.box(Color(0.08, 0.10, 0.18), 8, UI.GOLD, 1))
	o.custom_minimum_size = Vector2(110, 40)
	for t in items:
		o.add_item(str(t))
	o.get_popup().add_theme_font_override("font", UI.font())
	o.get_popup().add_theme_font_size_override("font_size", 16)
	o.item_selected.connect(func(_i): _on_filter_changed())
	return o


## 目录加载后填充职业下拉框
func fill_jobs(job_list: Array) -> void:
	var cur := _job.get_item_text(_job.selected) if _job.selected >= 0 else ""
	_job.clear()
	_job.add_item("全部职业")
	for j in job_list:
		_job.add_item(str(j) if str(j) != "" else "（无）")
	for i in _job.item_count:
		if _job.get_item_text(i) == cur:
			_job.select(i)


func _set_cost(c: int, apply := true) -> void:
	_cost = c
	for i in _cost_buttons.size():
		(_cost_buttons[i] as Button).button_pressed = (i - 1) == c
	if apply:
		_on_filter_changed()


func current_filter() -> Dictionary:
	var job := ""
	if _job.selected > 0:
		job = _job.get_item_text(_job.selected)
		if job == "（无）":
			job = ""
	var type := ""
	if _type.selected > 0:
		type = Catalog.TYPE_MAP.get(_type.get_item_text(_type.selected), "")
	var rarity := ""
	if _rarity.selected > 0:
		rarity = Catalog.RARITY_ORDER[_rarity.selected - 1]
	return {"text": _search.text, "job": job, "type": type, "cost": _cost, "rarity": rarity,
		"owned": _owned != null and _owned.button_pressed, "counts": counts}


func _on_filter_changed() -> void:
	_page = 0
	refresh()
# endregion


# region 网格与分页
func _cell_size() -> Vector2:
	return CardView.FULL_SIZE * _eff_scale + Vector2(0, 24 if show_counts else 0)


## 根据可用高度选行数：多出来的空间超过半行时多放一行并把卡缩小一点（最多缩到 card_scale 的 80%）
func _fit_scale(box_h: float, vs: float) -> void:
	_eff_scale = card_scale
	var extra := 24.0 if show_counts else 0.0
	var cell_h := CardView.FULL_SIZE.y * card_scale + extra
	var rows_f := (box_h + vs) / (cell_h + vs)
	var rows := int(rows_f)
	if rows_f - rows > 0.45:
		var s := ((box_h + vs) / (rows + 1) - vs - extra) / CardView.FULL_SIZE.y
		if s >= card_scale * 0.8:
			_eff_scale = s


func _queue_relayout() -> void:
	if _relayout_pending:
		return
	_relayout_pending = true
	(func():
		_relayout_pending = false
		refresh()).call_deferred()


func refresh() -> void:
	if _grid == null:
		return
	_filtered = Catalog.filter(source, current_filter())
	var hs := 14.0
	var vs := 12.0
	var box := _grid_box.size
	_fit_scale(box.y, vs)
	var cell := _cell_size()
	var cols: int = max(1, int((box.x + hs) / (cell.x + hs)))
	var rows: int = max(1, int((box.y + vs) / (cell.y + vs)))
	_per_page = cols * rows
	_grid.columns = cols
	var pages: int = max(1, int(ceil(float(_filtered.size()) / _per_page)))
	_page = clampi(_page, 0, pages - 1)
	for c in _grid.get_children():
		_grid.remove_child(c)
		c.queue_free()
	var start := _page * _per_page
	for i in range(start, min(start + _per_page, _filtered.size())):
		_grid.add_child(_make_cell(_filtered[i]))
	# 网格居中
	var used_w := cols * cell.x + (cols - 1) * hs
	_grid.position = Vector2(max(0.0, (box.x - used_w) / 2.0), 0)
	_page_label.text = "%d / %d 页 · %d 张" % [_page + 1, pages, _filtered.size()]


func turn_page(d: int) -> void:
	var pages: int = max(1, int(ceil(float(_filtered.size()) / max(_per_page, 1))))
	var p := clampi(_page + d, 0, pages - 1)
	if p != _page:
		_page = p
		refresh()


func _on_grid_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.pressed:
		if event.button_index == MOUSE_BUTTON_WHEEL_DOWN:
			turn_page(1)
			accept_event()
		elif event.button_index == MOUSE_BUTTON_WHEEL_UP:
			turn_page(-1)
			accept_event()


func _make_cell(card: Dictionary) -> Control:
	var cell := Control.new()
	cell.custom_minimum_size = _cell_size()
	cell.mouse_filter = Control.MOUSE_FILTER_PASS
	var view := CardView.new(card, false, false)
	view.scale = Vector2(_eff_scale, _eff_scale)
	view.pivot_offset = Vector2.ZERO
	view.position = Vector2.ZERO
	cell.add_child(view)
	var n := int(counts.get(card.code, 0))
	if show_counts:
		var l := UI.label("×%d" % n if n > 0 else "未拥有", 15, UI.GOLD if n > 0 else UI.TEXT_DIM, n > 0)
		l.position = Vector2(0, CardView.FULL_SIZE.y * _eff_scale + 2)
		l.size = Vector2(CardView.FULL_SIZE.x * _eff_scale, 20)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cell.add_child(l)
		if dim_unowned and n <= 0:
			view.modulate = Color(0.55, 0.55, 0.62)
	if badge_fn.is_valid():
		var text: String = badge_fn.call(card)
		if text != "":
			var b := UI.badge(Color(0.15, 0.45, 0.85), 26, text, 14)
			b.position = Vector2(CardView.FULL_SIZE.x * _eff_scale - 14, -10)
			cell.add_child(b)
	view.gui_input.connect(func(e: InputEvent):
		if e is InputEventMouseButton and e.pressed and (e.button_index == MOUSE_BUTTON_LEFT or e.button_index == MOUSE_BUTTON_RIGHT):
			card_pressed.emit(card, e.button_index)
		elif e is InputEventMouseButton and e.pressed and not view.wheel_over_desc(e):
			# 鼠标停在可滚动的描述上时滚轮滚描述（CardView 自己处理），其他位置滚轮翻页
			_on_grid_input(e))
	view.mouse_entered.connect(func():
		view.modulate = Color(1.15, 1.15, 1.15) if not (dim_unowned and show_counts and n <= 0) else Color(0.75, 0.75, 0.8)
		card_hovered.emit(card))
	view.mouse_exited.connect(func():
		view.modulate = Color(0.55, 0.55, 0.62) if (dim_unowned and show_counts and n <= 0) else Color.WHITE)
	return cell
# endregion
