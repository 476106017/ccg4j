class_name DeckScreen
extends SubScreen
## 我的卡组：卡组列表（新建 / 改名 / 删除 / 设为对战卡组）和卡组编辑。
## 接口：GET /api/user/deck/list、POST /api/user/deck/create、PUT/DELETE /api/user/deck/{id}
## 卡组在数据库里存的是逗号分隔的卡牌 code；对战用的卡组通过 WebSocket 指令 setdeck::卡名#卡名#… 设置。

var list_view: VBoxContainer
var deck_grid: GridContainer
var edit_view: HBoxContainer
var browser: CardBrowser
var deck_title: Label
var count_label: Label
var curve: Control
var deck_rows: VBoxContainer
var save_btn: Button

var decks: Array = []
var collection := {}         ## code -> 拥有数量
var editing: Dictionary = {} ## 正在编辑的卡组（DeckResponse）
var deck_codes: Array = []   ## 正在编辑的卡组内容（code 列表）
var dirty := false


func _init() -> void:
	super("我的卡组")
	list_view = VBoxContainer.new()
	list_view.size_flags_vertical = Control.SIZE_EXPAND_FILL
	list_view.add_theme_constant_override("separation", 12)
	body.add_child(list_view)
	var tip := UI.label("卡组 %d~%d 张，同名卡最多 %d 张。“设为对战卡组”后，练习和天梯都用这副卡组。" % [Catalog.DECK_MIN, Catalog.DECK_MAX, Catalog.COPY_MAX], 17, UI.TEXT_DIM)
	list_view.add_child(tip)
	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	list_view.add_child(scroll)
	deck_grid = GridContainer.new()
	deck_grid.columns = 4
	deck_grid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_grid.add_theme_constant_override("h_separation", 18)
	deck_grid.add_theme_constant_override("v_separation", 18)
	scroll.add_child(deck_grid)
	_build_edit_view()


func _build_edit_view() -> void:
	edit_view = HBoxContainer.new()
	edit_view.size_flags_vertical = Control.SIZE_EXPAND_FILL
	edit_view.add_theme_constant_override("separation", 18)
	edit_view.visible = false
	body.add_child(edit_view)

	browser = CardBrowser.new(true)
	browser.card_scale = 0.82
	browser.badge_fn = func(card: Dictionary) -> String:
		var n := deck_codes.count(card.code)
		return str(n) if n > 0 else ""
	browser.card_pressed.connect(func(card, button):
		if button == MOUSE_BUTTON_RIGHT:
			remove_card(str(card.code))
		else:
			add_card(str(card.code)))
	edit_view.add_child(browser)

	var side := UI.panel(Color(0.05, 0.06, 0.12, 0.92), 14, 14)
	side.custom_minimum_size = Vector2(340, 0)
	edit_view.add_child(side)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 10)
	side.add_child(v)
	deck_title = UI.label("", 24, UI.GOLD, true)
	deck_title.clip_text = true
	v.add_child(deck_title)
	count_label = UI.label("", 18, UI.TEXT)
	v.add_child(count_label)
	curve = Control.new()
	curve.custom_minimum_size = Vector2(300, 86)
	curve.draw.connect(_draw_curve)
	v.add_child(curve)
	var help := UI.label("左键添加，右键（或点右侧列表）移除", 14, UI.TEXT_DIM)
	v.add_child(help)
	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	v.add_child(scroll)
	deck_rows = VBoxContainer.new()
	deck_rows.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	deck_rows.add_theme_constant_override("separation", 3)
	scroll.add_child(deck_rows)
	save_btn = UI.button("保存", true, 20)
	save_btn.custom_minimum_size = Vector2(0, 48)
	save_btn.pressed.connect(save_deck)
	v.add_child(save_btn)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	v.add_child(row)
	var use := UI.button("设为对战卡组", false, 17)
	use.custom_minimum_size = Vector2(0, 44)
	use.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	use.pressed.connect(func():
		if dirty:
			await save_deck()
		use_codes(deck_codes, str(editing.get("deckName", ""))))
	row.add_child(use)
	var clear := UI.button("清空", false, 17)
	clear.custom_minimum_size = Vector2(80, 44)
	clear.pressed.connect(func():
		if deck_codes.is_empty():
			return
		if await UI.confirm(self, "清空当前卡组的所有卡牌？（保存后才会生效）", "清空", true):
			deck_codes.clear()
			_mark_dirty())
	row.add_child(clear)


func on_show() -> void:
	show_list()


func _on_back() -> void:
	if edit_view.visible:
		_leave_edit()
	else:
		back.emit()


# region 卡组列表
func show_list() -> void:
	edit_view.visible = false
	list_view.visible = true
	header.title.text = "我的卡组"
	begin_loading("正在读取卡牌……")
	var err: String = await Catalog.ensure_loaded()
	if err != "":
		toast(err, true)
	set_loading(0.5, "正在读取卡组……")
	var r: Dictionary = await Net.api("/api/user/deck/list")
	if not r.ok:
		toast("读取卡组失败：" + str(r.message), true)
		end_loading()
		return
	decks = r.data if r.data is Array else []
	_build_deck_tiles()
	end_loading()


func _build_deck_tiles() -> void:
	for c in deck_grid.get_children():
		c.queue_free()
	var new_tile := UI.button("＋\n新建卡组", false, 24)
	new_tile.custom_minimum_size = Vector2(300, 190)
	new_tile.pressed.connect(create_deck)
	deck_grid.add_child(new_tile)
	for d in decks:
		if d is Dictionary:
			deck_grid.add_child(_deck_tile(d))


func _deck_tile(d: Dictionary) -> Control:
	var tile := UI.panel(Color(0.07, 0.08, 0.16, 0.92), 14, 14)
	tile.custom_minimum_size = Vector2(300, 190)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 6)
	tile.add_child(v)
	var name_l := UI.label(str(d.get("deckName", "未命名")), 22, UI.GOLD, true)
	name_l.clip_text = true
	v.add_child(name_l)
	var n := int(d.get("cardCount", 0) if d.get("cardCount") != null else 0)
	var ok := n >= Catalog.DECK_MIN and n <= Catalog.DECK_MAX
	v.add_child(UI.label("%d 张%s" % [n, "" if ok else "（需要 %d~%d 张）" % [Catalog.DECK_MIN, Catalog.DECK_MAX]], 17, UI.TEXT if ok else Color(1, 0.6, 0.5)))
	v.add_child(UI.label("合成价值 %d 尘" % int(d.get("totalDust", 0) if d.get("totalDust") != null else 0), 15, UI.TEXT_DIM))
	var sp := Control.new()
	sp.size_flags_vertical = Control.SIZE_EXPAND_FILL
	v.add_child(sp)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 6)
	v.add_child(row)
	var edit := UI.button("编辑", true, 16)
	edit.custom_minimum_size = Vector2(70, 38)
	edit.pressed.connect(func(): edit_deck(d))
	row.add_child(edit)
	var use := UI.button("对战使用", false, 16)
	use.custom_minimum_size = Vector2(90, 38)
	use.disabled = not ok
	use.pressed.connect(func(): use_codes(_codes_of(d), str(d.get("deckName", ""))))
	row.add_child(use)
	var rename := UI.button("改名", false, 16)
	rename.custom_minimum_size = Vector2(56, 38)
	rename.pressed.connect(func(): rename_deck(d))
	row.add_child(rename)
	var del := UI.button("删", false, 16)
	del.custom_minimum_size = Vector2(44, 38)
	del.pressed.connect(func(): delete_deck(d))
	row.add_child(del)
	return tile


func _codes_of(d: Dictionary) -> Array:
	var out := []
	var raw := str(d.get("deckData", "")) if d.get("deckData") != null else ""
	for c in raw.split(","):
		var code := c.strip_edges()
		if code != "":
			out.append(code)
	return out


func create_deck() -> void:
	var name = await UI.prompt(self, "新建卡组", "我的卡组 %d" % (decks.size() + 1), "卡组名字")
	if name == null:
		return
	var r: Dictionary = await Net.api("/api/user/deck/create", HTTPClient.METHOD_POST, {"deckName": name, "deckData": ""})
	if not r.ok:
		toast("新建失败：" + str(r.message), true)
		return
	if r.data is Dictionary:
		edit_deck(r.data)


func rename_deck(d: Dictionary) -> void:
	var name = await UI.prompt(self, "卡组改名", str(d.get("deckName", "")), "新名字")
	if name == null:
		return
	var r: Dictionary = await Net.api("/api/user/deck/%d" % int(d.get("id", 0)), HTTPClient.METHOD_PUT, {"deckName": name})
	if not r.ok:
		toast("改名失败：" + str(r.message), true)
		return
	if edit_view.visible and r.data is Dictionary:
		editing["deckName"] = name
		_refresh_side()
	else:
		show_list()


func delete_deck(d: Dictionary) -> void:
	if not await UI.confirm(self, "删除卡组【%s】？此操作不可恢复。" % str(d.get("deckName", "")), "删除", true):
		return
	var r: Dictionary = await Net.api("/api/user/deck/%d" % int(d.get("id", 0)), HTTPClient.METHOD_DELETE)
	if not r.ok:
		toast("删除失败：" + str(r.message), true)
		return
	toast("已删除卡组")
	show_list()


## 把一副卡组设为对战卡组（服务端按卡名识别）
func use_codes(codes: Array, deck_name: String) -> void:
	if codes.size() < Catalog.DECK_MIN or codes.size() > Catalog.DECK_MAX:
		toast("卡组需要 %d~%d 张卡牌（当前 %d 张）" % [Catalog.DECK_MIN, Catalog.DECK_MAX, codes.size()], true)
		return
	var names := []
	for code in codes:
		if Catalog.by_code.has(code):
			names.append(str(Catalog.by_code[code].name))
	if names.size() < Catalog.DECK_MIN:
		toast("卡组里的卡牌无法识别，请重新编辑", true)
		return
	Net.send("setdeck::" + "#".join(names) + "#")
	toast("已将【%s】设为对战卡组（%d 张）" % [deck_name, names.size()])
# endregion


# region 编辑
func edit_deck(d: Dictionary) -> void:
	editing = d.duplicate()
	deck_codes = _codes_of(d)
	dirty = false
	list_view.visible = false
	edit_view.visible = true
	header.title.text = "编辑卡组"
	var err: String = await Catalog.ensure_loaded()
	if err != "":
		toast(err, true)
	browser.fill_jobs(Catalog.jobs)
	var r: Dictionary = await Net.api("/api/user/collection")
	collection = {}
	if r.ok and r.data is Dictionary and r.data.get("cards") is Array:
		for c in r.data["cards"]:
			if c is Dictionary and int(c.get("quantity", 0)) > 0:
				collection[str(c.get("code", ""))] = int(c.get("quantity", 0))
	browser.counts = collection
	browser.source = Catalog.cards
	_refresh_side()


func _leave_edit() -> void:
	if dirty and not await UI.confirm(self, "卡组有未保存的修改，确定离开？", "不保存离开", true):
		return
	dirty = false
	show_list()


func add_card(code: String) -> void:
	if deck_codes.size() >= Catalog.DECK_MAX:
		toast("卡组最多 %d 张" % Catalog.DECK_MAX, true)
		return
	if deck_codes.count(code) >= Catalog.COPY_MAX:
		toast("同名卡最多放 %d 张" % Catalog.COPY_MAX, true)
		return
	deck_codes.append(code)
	_mark_dirty()


func remove_card(code: String) -> void:
	var i := deck_codes.find(code)
	if i < 0:
		return
	deck_codes.remove_at(i)
	_mark_dirty()


func _mark_dirty() -> void:
	dirty = true
	_refresh_side()
	browser.refresh()


func _refresh_side() -> void:
	deck_title.text = str(editing.get("deckName", "未命名")) + ("  *" if dirty else "")
	var n := deck_codes.size()
	count_label.text = "%d / %d 张" % [n, Catalog.DECK_MAX]
	count_label.add_theme_color_override("font_color", UI.GREEN if n >= Catalog.DECK_MIN else Color(1, 0.65, 0.5))
	save_btn.disabled = not dirty
	save_btn.text = "保存" if dirty else "已保存"
	for c in deck_rows.get_children():
		c.queue_free()
	# 按费用、名字排序，同名合并
	var uniq: Array = []
	for code in deck_codes:
		if not uniq.has(code):
			uniq.append(code)
	uniq.sort_custom(func(a, b):
		var ca: Dictionary = Catalog.by_code.get(a, {"cost": 99, "name": a})
		var cb: Dictionary = Catalog.by_code.get(b, {"cost": 99, "name": b})
		if int(ca.cost) != int(cb.cost):
			return int(ca.cost) < int(cb.cost)
		return str(ca.name) < str(cb.name))
	for code in uniq:
		var card: Dictionary = Catalog.by_code.get(code, {"cost": 0, "name": "未知卡牌 " + str(code), "rarity": "BRONZE"})
		deck_rows.add_child(_deck_row(code, card, deck_codes.count(code)))
	curve.queue_redraw()


func _deck_row(code: String, card: Dictionary, n: int) -> Control:
	var b := Button.new()
	b.focus_mode = Control.FOCUS_NONE
	b.custom_minimum_size = Vector2(0, 32)
	b.alignment = HORIZONTAL_ALIGNMENT_LEFT
	b.add_theme_font_override("font", UI.font())
	b.add_theme_font_size_override("font_size", 16)
	var rc: Color = UI.RARITY_COLORS.get(str(card.get("rarity", "BRONZE")), UI.RARITY_COLORS["BRONZE"])
	b.add_theme_stylebox_override("normal", UI.box(Color(0.10, 0.11, 0.20), 6, rc.darkened(0.3), 1))
	b.add_theme_stylebox_override("hover", UI.box(Color(0.30, 0.10, 0.10), 6, Color(1, 0.5, 0.45), 1))
	b.add_theme_color_override("font_color", UI.TEXT)
	var owned := int(collection.get(code, 0))
	var lack := "" if owned >= n else "  (缺%d)" % (n - owned)
	b.text = " %2d   %s  ×%d%s" % [int(card.get("cost", 0)), str(card.get("name", "?")), n, lack]
	b.tooltip_text = "点击移除一张"
	b.pressed.connect(func(): remove_card(code))
	return b


func _draw_curve() -> void:
	var buckets := [0, 0, 0, 0, 0, 0, 0, 0]
	for code in deck_codes:
		if Catalog.by_code.has(code):
			buckets[clampi(int(Catalog.by_code[code].cost), 0, 7)] += 1
	var top: int = max(1, buckets.max())
	var w := curve.size.x / 8.0
	var h := curve.size.y - 20
	for i in 8:
		var bh := h * float(buckets[i]) / top
		curve.draw_rect(Rect2(i * w + 4, h - bh, w - 8, bh), Color(0.35, 0.6, 1.0, 0.85))
		curve.draw_string(UI.font(), Vector2(i * w + w / 2.0 - 6, curve.size.y - 3), "7+" if i == 7 else str(i),
			HORIZONTAL_ALIGNMENT_LEFT, -1, 13, UI.TEXT_DIM)
		if buckets[i] > 0:
			curve.draw_string(UI.font(), Vector2(i * w + w / 2.0 - 5, h - bh - 3), str(buckets[i]),
				HORIZONTAL_ALIGNMENT_LEFT, -1, 12, UI.TEXT)


func save_deck() -> void:
	if busy or editing.is_empty():
		return
	busy = true
	var r: Dictionary = await Net.api("/api/user/deck/%d" % int(editing.get("id", 0)), HTTPClient.METHOD_PUT,
		{"deckData": ",".join(deck_codes)})
	busy = false
	if not r.ok:
		toast("保存失败：" + str(r.message), true)
		return
	dirty = false
	_refresh_side()
	toast("卡组已保存（%d 张）" % deck_codes.size())
# endregion
