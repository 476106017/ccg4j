class_name CollectionScreen
extends SubScreen
## 卡牌收藏：浏览全部卡牌和拥有数量；点击查看大图；分解多余卡牌（数量 > 3 的部分）换奥术之尘。
## 接口：GET /api/user/collection、POST /api/user/disenchant?cardCode=、POST /api/user/disenchant-all

var browser: CardBrowser
var tickets_label: Label
var dust_label: Label
var counts := {}
var tickets := 0
var dust := 0

var _detail: Dictionary
var _detail_card_box: Control
var _detail_info: RichTextLabel
var _detail_btn: Button
var _detail_card: Dictionary = {}


func _init() -> void:
	super("卡牌收藏")
	tickets_label = UI.label("", 20, UI.GOLD, true)
	dust_label = UI.label("", 20, Color(0.7, 0.85, 1.0), true)
	var all_btn := UI.button("分解全部多余卡牌", false, 17)
	all_btn.custom_minimum_size = Vector2(0, 42)
	all_btn.tooltip_text = "每张卡保留 3 张，多出的全部分解为奥术之尘"
	all_btn.pressed.connect(_disenchant_all)
	header.right.add_child(tickets_label)
	header.right.add_child(dust_label)
	header.right.add_child(all_btn)

	browser = CardBrowser.new(true)
	browser.card_pressed.connect(func(card, _b): _open_detail(card))
	body.add_child(browser)
	_build_detail()


func _build_detail() -> void:
	_detail = UI.modal(self, "", 760)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 26)
	_detail.box.add_child(row)
	_detail_card_box = Control.new()
	_detail_card_box.custom_minimum_size = CardView.FULL_SIZE * 1.8
	row.add_child(_detail_card_box)
	var right := VBoxContainer.new()
	right.custom_minimum_size = Vector2(380, 0)
	right.add_theme_constant_override("separation", 12)
	row.add_child(right)
	_detail_info = RichTextLabel.new()
	_detail_info.bbcode_enabled = true
	_detail_info.fit_content = true
	_detail_info.custom_minimum_size = Vector2(380, 300)
	_detail_info.add_theme_font_override("normal_font", UI.font())
	_detail_info.add_theme_font_override("bold_font", UI.font(true))
	_detail_info.add_theme_font_size_override("normal_font_size", 18)
	_detail_info.add_theme_font_size_override("bold_font_size", 18)
	_detail_info.add_theme_color_override("default_color", UI.TEXT)
	right.add_child(_detail_info)
	_detail_btn = UI.button("", true, 18)
	_detail_btn.custom_minimum_size = Vector2(0, 48)
	_detail_btn.pressed.connect(func(): _disenchant(_detail_card))
	right.add_child(_detail_btn)
	var close := UI.button("关闭", false, 18)
	close.custom_minimum_size = Vector2(0, 44)
	close.pressed.connect(func(): _detail.overlay.visible = false)
	right.add_child(close)
	_detail.overlay.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_RIGHT:
			_detail.overlay.visible = false)


func on_show() -> void:
	_detail.overlay.visible = false
	reload()


func reload() -> void:
	begin_loading("正在读取卡牌……")
	var err: String = await Catalog.ensure_loaded()
	if err != "":
		toast(err, true)
		end_loading()
		return
	set_loading(0.5, "正在读取收藏……")
	browser.fill_jobs(Catalog.jobs)
	var r: Dictionary = await Net.api("/api/user/collection")
	set_loading(0.8, "正在排列卡牌……")
	if not r.ok:
		toast("读取收藏失败：" + str(r.message), true)
		browser.counts = {}
		browser.source = Catalog.cards
		end_loading()
		return
	apply_collection(r.data)
	end_loading()


func apply_collection(data: Variant) -> void:
	counts = {}
	if data is Dictionary:
		tickets = int(data.get("tickets", 0) if data.get("tickets") != null else 0)
		dust = int(data.get("arcaneDust", 0) if data.get("arcaneDust") != null else 0)
		if data.get("cards") is Array:
			for c in data["cards"]:
				if c is Dictionary and int(c.get("quantity", 0)) > 0:
					counts[str(c.get("code", ""))] = int(c.get("quantity", 0))
	_update_resources()
	browser.counts = counts
	browser.source = Catalog.cards


func _update_resources() -> void:
	tickets_label.text = "抽奖券 %d" % tickets
	dust_label.text = "奥术之尘 %d" % dust


func _open_detail(card: Dictionary) -> void:
	_detail_card = card
	for c in _detail_card_box.get_children():
		c.queue_free()
	var view := CardView.new(card, false, false)
	view.pivot_offset = Vector2.ZERO
	view.scale = Vector2(1.8, 1.8)
	_detail_card_box.add_child(view)
	var n := int(counts.get(card.code, 0))
	var rarity: String = str(card.rarity)
	var text := "[b][font_size=26]%s[/font_size][/b]\n" % str(card.name)
	text += "[color=#a8adc0]%s · %s · %s稀有度 · %d 费[/color]\n\n" % [
		str(card.typeName), str(card.job) if str(card.job) != "" else "无职业",
		Catalog.RARITY_NAMES.get(rarity, rarity), int(card.cost)]
	if str(card.TYPE) == "FOLLOW":
		text += "攻击 [color=#f9c23a]%d[/color]  生命 [color=#e53e3e]%d[/color]\n" % [int(card.atk), int(card.hp)]
	var mark := str(card.mark).strip_edges().replace("[", "［").replace("]", "］")
	if mark != "":
		text += mark + "\n"
	var kw := UI.keyword_help(card)
	if kw != "":
		text += "\n" + kw
	text += "\n拥有：[b][color=#f5c766]%d[/color][/b] 张" % n
	_detail_info.text = text
	var extra := n - 3
	_detail_btn.visible = extra > 0
	if extra > 0:
		_detail_btn.text = "分解多余 %d 张（+%d 奥术之尘）" % [extra, extra * int(Catalog.DISENCHANT_DUST.get(rarity, 50))]
	_detail.overlay.visible = true


func _disenchant(card: Dictionary) -> void:
	if busy or card.is_empty():
		return
	busy = true
	var r: Dictionary = await Net.api("/api/user/disenchant?cardCode=" + str(card.code).uri_encode(), HTTPClient.METHOD_POST, "")
	busy = false
	if not r.ok:
		toast("分解失败：" + str(r.message), true)
		return
	var d: Dictionary = r.data if r.data is Dictionary else {}
	dust = int(d.get("totalDust", dust))
	counts[card.code] = 3
	toast("分解了 %d 张【%s】，获得 %d 奥术之尘" % [int(d.get("disenchantCount", 0)), str(card.name), int(d.get("dustGained", 0))])
	_update_resources()
	browser.counts = counts
	browser.refresh()
	_open_detail(card)


func _disenchant_all() -> void:
	if busy:
		return
	var extra := 0
	var gain := 0
	for code in counts:
		var n: int = counts[code]
		if n > 3 and Catalog.by_code.has(code):
			extra += n - 3
			gain += (n - 3) * int(Catalog.DISENCHANT_DUST.get(str(Catalog.by_code[code].rarity), 50))
	if extra == 0:
		toast("没有多余的卡牌可分解（每张卡保留 3 张）", true)
		return
	if not await UI.confirm(self, "分解全部多余卡牌？\n共 %d 张，可获得约 %d 奥术之尘。\n每张卡保留 3 张。" % [extra, gain], "分解", true):
		return
	busy = true
	var r: Dictionary = await Net.api("/api/user/disenchant-all", HTTPClient.METHOD_POST, "")
	busy = false
	if not r.ok:
		toast("分解失败：" + str(r.message), true)
		return
	var d: Dictionary = r.data if r.data is Dictionary else {}
	toast("分解了 %d 张卡牌，获得 %d 奥术之尘" % [int(d.get("totalCardsDisenchanted", 0)), int(d.get("totalDustGained", 0))])
	reload()
