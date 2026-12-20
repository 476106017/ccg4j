class_name BorderlandScreen
extends SubScreen
## 弥留之国：办理签证（10 天、随机 40 张卡组）→ 用签证卡组战斗。
##   - 搜寻 AI：先进入暴露期（默认 10 秒），期间可能被搜寻玩家的猎杀者入侵；赢了签证 +1 天并从 AI 卡组里得 1 张卡，
##     输了签证失效、卡组清空并进入惩罚期；
##   - 猎杀玩家：入侵一名正在搜寻 AI 的玩家，胜者拿走败者的全部卡牌和剩余天数；
##   - 带出卡牌：把签证卡组里的 1 张卡永久放入收藏，签证随即失效；
##   - 丢弃卡牌：从签证卡组里去掉 1 张。
## 接口：GET /api/borderland/visa/status（404 = 没有签证）、POST visa/apply、POST deck/discard、POST export、
##       GET /api/borderland/battle-logs/recent；WebSocket：joinRoom::borderland-ai / borderland-pvp、cancelAISearch。

signal match_started

var visa: Dictionary = {}
var status_title: Label
var status_text: RichTextLabel
var apply_btn: Button
var ai_btn: Button
var hunt_btn: Button
var browser: CardBrowser
var deck_empty_label: Label
var log_list: VBoxContainer

var _wait: ColorRect
var _wait_count: Label
var _wait_title: Label
var _wait_warn: Control
var _wait_bar: ProgressBar
var _wait_total := 10.0
var _wait_left := 0.0
var _hunt_wait := false

var _detail: Dictionary
var _detail_box: Control
var _detail_title: Label
var _detail_card: Dictionary = {}


func _init() -> void:
	super("弥留之国")
	var refresh := UI.button("刷新", false, 17)
	refresh.custom_minimum_size = Vector2(90, 42)
	refresh.pressed.connect(reload)
	header.right.add_child(refresh)

	var row := HBoxContainer.new()
	row.size_flags_vertical = Control.SIZE_EXPAND_FILL
	row.add_theme_constant_override("separation", 18)
	body.add_child(row)
	row.add_child(_build_status_panel())

	var mid := VBoxContainer.new()
	mid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	mid.add_theme_constant_override("separation", 6)
	row.add_child(mid)
	mid.add_child(UI.label("签证卡组", 22, UI.GOLD, true))
	deck_empty_label = UI.label("", 18, UI.TEXT_DIM)
	mid.add_child(deck_empty_label)
	browser = CardBrowser.new(false)
	browser.card_scale = 0.78
	browser.dim_unowned = false
	browser.card_pressed.connect(func(card, _b): _open_detail(card))
	mid.add_child(browser)

	row.add_child(_build_log_panel())
	_build_wait_overlay()
	_build_detail()


func _build_status_panel() -> Control:
	var p := UI.panel(Color(0.08, 0.05, 0.08, 0.9), 14, 16)
	p.custom_minimum_size = Vector2(340, 0)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	p.add_child(v)
	status_title = UI.label("", 28, UI.GOLD, true)
	v.add_child(status_title)
	status_text = RichTextLabel.new()
	status_text.bbcode_enabled = true
	status_text.fit_content = true
	status_text.custom_minimum_size = Vector2(300, 0)
	status_text.add_theme_font_override("normal_font", UI.font())
	status_text.add_theme_font_override("bold_font", UI.font(true))
	status_text.add_theme_font_size_override("normal_font_size", 17)
	status_text.add_theme_font_size_override("bold_font_size", 17)
	status_text.add_theme_color_override("default_color", UI.TEXT)
	v.add_child(status_text)
	apply_btn = UI.button("办理签证", true, 22)
	apply_btn.custom_minimum_size = Vector2(0, 56)
	apply_btn.pressed.connect(apply_visa)
	v.add_child(apply_btn)
	ai_btn = UI.button("搜寻 AI 对战", true, 22)
	ai_btn.custom_minimum_size = Vector2(0, 56)
	ai_btn.pressed.connect(start_ai)
	v.add_child(ai_btn)
	hunt_btn = UI.button("猎杀玩家", false, 20)
	hunt_btn.custom_minimum_size = Vector2(0, 50)
	hunt_btn.pressed.connect(start_hunt)
	v.add_child(hunt_btn)
	var sp := Control.new()
	sp.size_flags_vertical = Control.SIZE_EXPAND_FILL
	v.add_child(sp)
	var rules := UI.label("规则\n· 签证 10 天，附带随机 40 张卡组\n· 搜寻 AI 前有暴露期，可能被其他玩家入侵\n· 击败 AI：签证 +1 天，获得对手 1 张卡\n· 战败：签证失效、卡组清空、进入惩罚期\n· 猎杀成功：拿走对方全部卡牌和天数\n· 带出 1 张卡到收藏后签证失效", 15, UI.TEXT_DIM)
	rules.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	v.add_child(rules)
	return p


func _build_log_panel() -> Control:
	var p := UI.panel(Color(0.05, 0.06, 0.12, 0.9), 14, 14)
	p.custom_minimum_size = Vector2(300, 0)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 8)
	p.add_child(v)
	v.add_child(UI.label("最近战况", 22, UI.GOLD, true))
	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	v.add_child(scroll)
	log_list = VBoxContainer.new()
	log_list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	log_list.add_theme_constant_override("separation", 6)
	scroll.add_child(log_list)
	return p


func _build_wait_overlay() -> void:
	_wait = ColorRect.new()
	_wait.color = Color(0.02, 0.0, 0.01, 0.9)
	_wait.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_wait.mouse_filter = Control.MOUSE_FILTER_STOP
	_wait.visible = false
	add_child(_wait)
	var center := CenterContainer.new()
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_wait.add_child(center)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 20)
	v.custom_minimum_size = Vector2(520, 0)
	center.add_child(v)
	_wait_title = UI.label("搜寻 AI 中……", 34, UI.GOLD, true)
	_wait_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(_wait_title)
	_wait_count = UI.label("10", 72, UI.GOLD, true)
	_wait_count.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(_wait_count)
	_wait_bar = ProgressBar.new()
	_wait_bar.show_percentage = false
	_wait_bar.custom_minimum_size = Vector2(0, 16)
	_wait_bar.add_theme_stylebox_override("background", UI.box(Color(1, 1, 1, 0.15), 8))
	_wait_bar.add_theme_stylebox_override("fill", UI.box(Color(0.6, 0.45, 0.95), 8))
	v.add_child(_wait_bar)
	var warn := UI.panel(Color(0.35, 0.04, 0.04, 0.6), 10, 14)
	_wait_warn = warn
	var wl := UI.label("暴露期：正在搜寻玩家的猎杀者可以入侵你！", 18, Color(1, 0.55, 0.5), true)
	wl.name = "Warn"
	wl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	warn.add_child(wl)
	v.add_child(warn)
	var cancel := UI.button("取消搜寻", false, 20)
	cancel.custom_minimum_size = Vector2(200, 50)
	cancel.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	cancel.pressed.connect(func():
		if not _hunt_wait:
			Net.send("cancelAISearch")
		_wait.visible = false)
	v.add_child(cancel)


func _build_detail() -> void:
	_detail = UI.modal(self, "", 560)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 22)
	_detail.box.add_child(row)
	_detail_box = Control.new()
	_detail_box.custom_minimum_size = CardView.FULL_SIZE * 1.5
	row.add_child(_detail_box)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	v.custom_minimum_size = Vector2(260, 0)
	row.add_child(v)
	_detail_title = UI.label("", 22, UI.GOLD, true)
	_detail_title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	v.add_child(_detail_title)
	var export := UI.button("带出到收藏", true, 18)
	export.custom_minimum_size = Vector2(0, 48)
	export.tooltip_text = "永久获得这张卡，签证随即失效"
	export.pressed.connect(func(): export_card(_detail_card))
	v.add_child(export)
	var discard := UI.button("丢弃一张", false, 18)
	discard.custom_minimum_size = Vector2(0, 46)
	discard.pressed.connect(func(): discard_card(_detail_card))
	v.add_child(discard)
	var close := UI.button("关闭", false, 18)
	close.custom_minimum_size = Vector2(0, 44)
	close.pressed.connect(func(): _detail.overlay.visible = false)
	v.add_child(close)


func _process(delta: float) -> void:
	if _wait.visible and not _hunt_wait and _wait_left > 0:
		_wait_left = max(0.0, _wait_left - delta)
		_wait_count.text = str(int(ceil(_wait_left)))
		_wait_bar.value = 100.0 * (1.0 - _wait_left / max(_wait_total, 0.1))
		if _wait_left <= 0:
			_wait_count.text = "0"
			_wait_title.text = "正在进入战斗……"


func on_show() -> void:
	_wait.visible = false
	_detail.overlay.visible = false
	reload()


func reload() -> void:
	begin_loading("正在读取卡牌……")
	var err: String = await Catalog.ensure_loaded()
	if err != "":
		toast(err, true)
	set_loading(0.4, "正在读取签证……")
	var r: Dictionary = await Net.api("/api/borderland/visa/status")
	if r.ok and r.data is Dictionary:
		visa = r.data
	elif r.code == 404:
		visa = {}
	else:
		toast("读取签证失败：" + str(r.message), true)
		visa = {}
	set_loading(0.7, "正在读取战况……")
	_apply_visa()
	await _load_logs()
	end_loading()


func visa_status() -> String:
	return str(visa.get("status", "")) if not visa.is_empty() else "NONE"


func _apply_visa() -> void:
	var st := visa_status()
	var days := int(visa.get("daysRemaining", 0) if visa.get("daysRemaining") != null else 0)
	var codes := _visa_codes()
	match st:
		"ACTIVE":
			status_title.text = "签证有效"
			status_title.add_theme_color_override("font_color", UI.GREEN)
			status_text.text = "剩余天数：[b][color=#f5c766]%d[/color][/b] 天\n卡组：[b]%d[/b] 张" % [days, codes.size()]
		"PUNISHED":
			status_title.text = "惩罚期"
			status_title.add_theme_color_override("font_color", UI.RED)
			status_text.text = "战败后进入惩罚期，期间无法办理签证。\n结束时间：[b]%s[/b]" % _fmt_time(visa.get("punishmentEndTime"))
		"EXPIRED":
			status_title.text = "签证已失效"
			status_title.add_theme_color_override("font_color", UI.TEXT_DIM)
			status_text.text = "可以重新办理签证，获得新的 10 天签证和随机 40 张卡组。"
		_:
			status_title.text = "没有签证"
			status_title.add_theme_color_override("font_color", UI.TEXT_DIM)
			status_text.text = "办理签证后即可进入弥留之国：\n10 天签证 + 随机 40 张卡组。"
	var active := st == "ACTIVE"
	apply_btn.visible = not active
	apply_btn.disabled = st == "PUNISHED"
	ai_btn.disabled = not active or codes.is_empty()
	hunt_btn.disabled = not active or codes.is_empty()
	# 签证卡组：同名卡合并显示数量
	var cnt := {}
	var uniq := []
	for code in codes:
		if not cnt.has(code):
			uniq.append(Catalog.by_code.get(code, Catalog.to_view({"code": code, "name": code})))
		cnt[code] = int(cnt.get(code, 0)) + 1
	browser.counts = cnt
	browser.source = uniq
	browser.visible = not uniq.is_empty()
	deck_empty_label.visible = uniq.is_empty()
	deck_empty_label.text = "（没有卡牌）" if active else "（办理签证后显示签证卡组）"


func _visa_codes() -> Array:
	var out := []
	var raw = visa.get("deckData")
	if raw == null:
		return out
	for c in str(raw).split(","):
		var code := c.strip_edges()
		if code != "":
			out.append(code)
	return out


func _fmt_time(v: Variant) -> String:
	if v == null:
		return "-"
	var s := str(v).replace("T", " ")
	var dot := s.find(".")
	if dot > 0:
		s = s.left(dot)
	return s.left(19)


func _load_logs() -> void:
	var r: Dictionary = await Net.api("/api/borderland/battle-logs/recent?limit=20")
	for c in log_list.get_children():
		c.queue_free()
	if not r.ok or not (r.data is Array) or (r.data as Array).is_empty():
		log_list.add_child(UI.label("暂无战况", 16, UI.TEXT_DIM))
		return
	for e in r.data:
		if not (e is Dictionary):
			continue
		var p1 := str(e.get("player1Name", "?"))
		var p2 := str(e.get("player2Name", "?"))
		var winner := str(e.get("winnerName", "")) if e.get("winnerName") != null else ""
		var loser := p2 if winner == p1 else p1
		var text := ""
		var color := UI.TEXT
		match str(e.get("eventType", "")):
			"match":
				text = "⚔ %s 对战 %s" % [p1, p2]
			"victory":
				text = "🏆 %s 击败 %s" % [winner, loser]
				color = UI.GOLD
			"defeat":
				text = "💀 %s 败给 %s" % [loser, winner]
				color = Color(1, 0.6, 0.55)
			_:
				text = "%s / %s" % [p1, p2]
		var sec = e.get("punishmentSeconds")
		if sec != null and int(sec) > 0:
			text += "（惩罚 %s）" % (("%d 小时" % (int(sec) / 3600)) if int(sec) >= 3600 else ("%d 分钟" % max(1, int(sec) / 60)))
		var l := UI.label(text, 15, color)
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.custom_minimum_size = Vector2(260, 0)
		log_list.add_child(l)
		var t := UI.label(_fmt_time(e.get("timestamp")), 12, UI.TEXT_DIM)
		log_list.add_child(t)


func apply_visa() -> void:
	if busy:
		return
	busy = true
	var r: Dictionary = await Net.api("/api/borderland/visa/apply", HTTPClient.METHOD_POST, "")
	busy = false
	if not r.ok:
		toast("办理签证失败：" + str(r.message), true)
		return
	toast("签证办理成功！获得 10 天签证和 40 张随机卡牌")
	if r.data is Dictionary:
		visa = r.data
	_apply_visa()


func start_ai() -> void:
	if visa_status() != "ACTIVE":
		return
	_hunt_wait = false
	_wait_title.text = "搜寻 AI 中……"
	_wait_count.text = "…"
	_wait_bar.value = 0
	_wait_left = 0
	_wait_warn.visible = true
	_wait.visible = true
	match_started.emit()
	Net.send("joinRoom::borderland-ai")


func start_hunt() -> void:
	if visa_status() != "ACTIVE":
		return
	if not await UI.confirm(self, "猎杀一名正在搜寻 AI 的玩家？\n胜者拿走败者的全部卡牌和剩余天数，败者进入惩罚期。", "开始猎杀", true):
		return
	_hunt_wait = true
	_wait_title.text = "正在寻找猎物……"
	_wait_count.text = ""
	_wait_bar.value = 0
	_wait_warn.visible = false
	_wait.visible = true
	match_started.emit()
	Net.send("joinRoom::borderland-pvp")


func on_message(channel: String, data: Variant) -> void:
	match channel:
		"borderland-ai-waiting":
			_wait_total = float(str(data)) if str(data).is_valid_float() else 10.0
			_wait_left = _wait_total
		"borderland-ai-cancelled":
			_wait.visible = false
		"warn":
			# 搜寻被拒绝（没有签证、没有猎物等）
			_wait.visible = false


func _open_detail(card: Dictionary) -> void:
	_detail_card = card
	for c in _detail_box.get_children():
		c.queue_free()
	var view := CardView.new(card, false, false)
	view.pivot_offset = Vector2.ZERO
	view.scale = Vector2(1.5, 1.5)
	_detail_box.add_child(view)
	_detail_title.text = "%s\n签证卡组中 %d 张" % [str(card.name), int(browser.counts.get(card.code, 0))]
	_detail.overlay.visible = true


func discard_card(card: Dictionary) -> void:
	if busy or card.is_empty():
		return
	if not await UI.confirm(self, "从签证卡组中丢弃 1 张【%s】？" % str(card.name), "丢弃", true):
		return
	busy = true
	var r: Dictionary = await Net.api("/api/borderland/deck/discard", HTTPClient.METHOD_POST, {"cardCode": card.code})
	busy = false
	if not r.ok:
		toast("丢弃失败：" + str(r.message), true)
		return
	if r.data is Dictionary:
		visa = r.data
	_detail.overlay.visible = false
	_apply_visa()
	toast("已丢弃【%s】" % str(card.name))


func export_card(card: Dictionary) -> void:
	if busy or card.is_empty():
		return
	if not await UI.confirm(self, "把【%s】永久带出到收藏？\n带出后当前签证立即失效，签证卡组里的其他卡牌都会失去。" % str(card.name), "带出", true):
		return
	busy = true
	var r: Dictionary = await Net.api("/api/borderland/export", HTTPClient.METHOD_POST, {"cardCode": card.code})
	busy = false
	if not r.ok:
		toast("带出失败：" + str(r.message), true)
		return
	_detail.overlay.visible = false
	toast("已将【%s】带出到收藏，签证已失效" % str(card.name))
	reload()
