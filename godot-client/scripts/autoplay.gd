extends Node
## 自动对战（测试用）。通过和玩家相同的界面入口操作：登录、匹配、换牌、出牌、攻击、选目标、结束回合。
##
## 用法（Godot 命令行，"--" 之后是用户参数）：
##   godot --path godot-client -- --autoplay --server=http://localhost --user=名字 --pass=密码 \
##         --mode=practice --games=2 --shots=/tmp/shots --timeout=900
##   --preset=<预设套牌名> 用服务端预设套牌出战（如 --preset=jojo）
##   --mode 可以是 practice / normal / borderland-ai（弥留之国，需要登录账号，没有签证时自动办理）
##   --tour 对战前先走一遍收藏、抽卡（开 1 包）、卡组（新建并设为对战卡组）、弥留之国界面并截图（需要登录账号）
## 不传 --pass 则以游客身份进入。结束时退出码 0 表示全部对局正常结束。

var main: Node
var battle: BattleScreen
var opts := {}
var games_target := 1
var games_done := 0
var shots_dir := ""
var _tick := 0.0
var _busy_until := 0.0
var _turn_seen := -1
var _tried := {}
var _shots := {}
var _started_at := 0.0
var _warns := 0
var _plays := 0
var _attacks := 0
var _group_attacks := 0
var _result_handled := false
var _tour_done := false
var _starting := false
var _preset_sent := false


func setup(m: Node) -> void:
	main = m
	battle = m.battle
	for arg in OS.get_cmdline_user_args():
		if arg.begins_with("--") and arg.contains("="):
			var kv := arg.substr(2).split("=", true, 1)
			opts[kv[0]] = kv[1]
	games_target = int(opts.get("games", "1"))
	shots_dir = opts.get("shots", "")
	if shots_dir != "":
		DirAccess.make_dir_recursive_absolute(shots_dir)
	_started_at = Time.get_ticks_msec() / 1000.0
	Net.message.connect(_on_message)
	Net.disconnected.connect(_on_disconnected)
	await get_tree().create_timer(0.6).timeout
	_shot("01_login")
	var login: LoginScreen = m.login
	if opts.has("server"):
		login.server_edit.text = opts["server"]
	login.user_edit.text = opts.get("user", "bot%d" % (randi() % 100000))
	if opts.has("pass"):
		login.pass_edit.text = opts["pass"]
		login.do_login(opts.get("register", "") == "1")
	else:
		login.do_guest()


func _log(s: String) -> void:
	print("[bot %6.1fs] %s" % [Time.get_ticks_msec() / 1000.0 - _started_at, s])


func _on_message(channel: String, data: Variant) -> void:
	match channel:
		"warn":
			_warns += 1
			_log("warn: " + str(data))
		"alert":
			_log("alert: " + str(data).replace("\n", " "))
		"yourTurn":
			_log("我的回合（第 %d 个）" % (battle.turn_count + 1))
		"target":
			_log("服务端要求选择目标")


## 连接被服务端断开（例如数据库不可用、用户名冲突）时直接以失败退出，不再等到超时
func _on_disconnected(reason: String) -> void:
	if _result_handled and games_done >= games_target:
		return
	_log("连接断开：" + reason)
	get_tree().quit(3)


func _shot(name: String) -> void:
	if shots_dir == "" or _shots.has(name):
		return
	_shots[name] = true
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.save_png(shots_dir.path_join(name + ".png"))
	_log("截图 " + name)


func _now() -> float:
	return Time.get_ticks_msec() / 1000.0


func _process(delta: float) -> void:
	var limit := float(opts.get("timeout", "900"))
	if _now() - _started_at > limit:
		_log("超时，退出")
		get_tree().quit(2)
		set_process(false)
		return
	_tick += delta
	if _tick < 0.35:
		return
	_tick = 0.0
	if main.login.visible or _starting:
		return
	var mode: String = opts.get("mode", "practice")
	if main.menu.visible:
		if not main.menu.wait_overlay.visible and not main.menu.deck_overlay.visible:
			_shot("02_menu")
			if OS.get_cmdline_user_args().has("--tour") and not _tour_done:
				_tour_done = true
				_starting = true
				await _tour()
				_starting = false
				main.show_menu()
				return
			if opts.has("preset") and not _preset_sent:
				# 用服务端预设套牌出战（只改本次连接的出战套牌，不动账号保存的套牌）
				_preset_sent = true
				_starting = true
				_log("使用预设套牌：" + str(opts["preset"]))
				Net.send("usedeck::" + str(opts["preset"]))
				await get_tree().create_timer(1.0).timeout
				_starting = false
				return
			_log("开始匹配：" + mode)
			if mode.begins_with("borderland"):
				_starting = true
				await _start_borderland()
				_starting = false
			else:
				main.menu.start_match(mode)
		return
	if main.borderland.visible and not battle.visible:
		if not main.borderland._wait.visible:
			_starting = true
			await _start_borderland()
			_starting = false
		return
	if not battle.visible:
		return
	if _now() < _busy_until:
		return
	_step_battle()


## 弥留之国：没有有效签证时先办理，然后搜寻 AI
func _start_borderland() -> void:
	var bl: BorderlandScreen = main.borderland
	if not bl.visible:
		main.show_screen("borderland")
	await bl.reload()
	await get_tree().create_timer(0.8).timeout
	await _shot("20_borderland")
	if bl.visa_status() != "ACTIVE":
		_log("签证状态 %s，办理签证" % bl.visa_status())
		await bl.apply_visa()
		await get_tree().create_timer(0.8).timeout
		await _shot("21_borderland_visa")
	if bl.visa_status() != "ACTIVE":
		_log("无法办理签证，退出")
		get_tree().quit(4)
		return
	_log("弥留之国：搜寻 AI（签证 %d 天，卡组 %d 张）" % [int(bl.visa.get("daysRemaining", 0)), bl._visa_codes().size()])
	bl.start_ai()
	await get_tree().create_timer(2.0).timeout
	await _shot("22_borderland_waiting")


## 界面巡检：收藏 → 抽卡 → 卡组 → 弥留之国
func _tour() -> void:
	_log("界面巡检开始")
	# 收藏
	main.show_screen("collection")
	await get_tree().create_timer(2.5).timeout
	await _shot("10_collection")
	var col: CollectionScreen = main.collection
	_log("收藏：%d 种已拥有，抽奖券 %d，奥术之尘 %d" % [col.counts.size(), col.tickets, col.dust])
	if not Catalog.cards.is_empty():
		col._open_detail(Catalog.cards[min(40, Catalog.cards.size() - 1)])
		await get_tree().create_timer(0.6).timeout
		await _shot("11_collection_detail")
		col._detail.overlay.visible = false
	col.browser._owned.button_pressed = true
	await get_tree().create_timer(0.5).timeout
	await _shot("12_collection_owned")
	col.browser._owned.button_pressed = false
	# 抽卡
	main.show_screen("packs")
	await get_tree().create_timer(2.0).timeout
	await _shot("13_packs")
	var pk: PackScreen = main.packs
	if pk.tickets > 0 and not pk.packs.is_empty():
		var before := pk.tickets
		await pk.open_pack(str(pk.packs[0].get("code", "")))
		await get_tree().create_timer(1.0).timeout
		await _shot("14_pack_backs")
		pk.flip_all()
		await get_tree().create_timer(2.0).timeout
		await _shot("15_pack_revealed")
		_log("开包：抽奖券 %d -> %d，翻开 %d 张" % [before, pk.tickets, pk._cells.size()])
		pk._reveal.visible = false
	else:
		_log("没有抽奖券，跳过开包")
	# 卡组：新建一副，放入 30 张（优先已拥有的卡），保存并设为对战卡组
	main.show_screen("decks")
	await get_tree().create_timer(2.0).timeout
	await _shot("16_decks")
	var dk: DeckScreen = main.decks
	var before_n := dk.decks.size()
	var r: Dictionary = await Net.api("/api/user/deck/create", HTTPClient.METHOD_POST, {"deckName": "自动测试卡组", "deckData": ""})
	if r.ok and r.data is Dictionary:
		await dk.edit_deck(r.data)
		await get_tree().create_timer(1.0).timeout
		var pool: Array = []
		for c in Catalog.cards:
			if int(dk.collection.get(c.code, 0)) > 0:
				pool.append(c.code)
		for c in Catalog.cards:
			if not pool.has(c.code):
				pool.append(c.code)
		var i := 0
		while dk.deck_codes.size() < 30 and i < pool.size() * 3:
			dk.add_card(str(pool[i % pool.size()]))
			i += 1
		await get_tree().create_timer(0.6).timeout
		await _shot("17_deck_edit")
		await dk.save_deck()
		dk.use_codes(dk.deck_codes, "自动测试卡组")
		await get_tree().create_timer(0.8).timeout
		_log("卡组：%d -> 新建并保存 %d 张，已设为对战卡组" % [before_n, dk.deck_codes.size()])
		dk.dirty = false
		await dk.show_list()
		await get_tree().create_timer(0.8).timeout
		await _shot("18_deck_list")
	else:
		_log("新建卡组失败：" + str(r.get("message", "")))
	# 弥留之国
	main.show_screen("borderland")
	await get_tree().create_timer(2.0).timeout
	await _shot("19_borderland")
	_log("弥留之国：签证状态 %s" % main.borderland.visa_status())
	_log("界面巡检结束")


func _step_battle() -> void:
	if battle.result_overlay.visible:
		if _result_handled:
			return
		_result_handled = true
		games_done += 1
		_log("对局结束：%s（已完成 %d/%d，出牌 %d 次，攻击 %d 次，群攻 %d 次，拖拽直接指向 %d 次，警告 %d 条）" % [
			battle.result_title.text, games_done, games_target, _plays, _attacks, _group_attacks, battle.auto_drop_picks, _warns])
		await get_tree().create_timer(1.2).timeout
		await _shot("09_result_%d" % games_done)
		if games_done >= games_target:
			_log("全部完成")
			get_tree().quit(0)
			return
		_result_handled = false
		_turn_seen = -1
		battle.play_again.emit()
		return
	if battle.swap_overlay.visible:
		if battle.swap_confirm.visible:
			_busy_until = _now() + 5.0
			await get_tree().create_timer(0.8).timeout
			var first := battle.swap_row.get_child(0)
			if first and randf() < 0.6:
				(first.get_child(0) as CardView).set_marked(true)
			_shot("03_swap")
			battle.confirm_swap()
			_log("换牌完成")
			_busy_until = _now() + 1.0
		return
	if battle.choice_overlay.visible:
		_busy_until = _now() + 5.0
		await _shot("07_choice")
		var opts := []
		for b in battle._choice_box.get_children():
			if b is Button and not (b as Button).disabled:
				opts.append(battle._choice_box.get_children().find(b) + 1)
		if opts.is_empty():
			battle.cancel_choice()
		else:
			var pick: int = opts.pick_random()
			_log("抉择 选项 %d" % pick)
			battle.choose_choice(pick)
		_busy_until = _now() + 1.0
		return
	if battle.discover_overlay.visible:
		_busy_until = _now() + 5.0
		await _shot("06_discover")
		battle.choose_discover(1)
		_busy_until = _now() + 1.0
		return
	if battle.mode == BattleScreen.Mode.TARGET or battle.mode == BattleScreen.Mode.SKILL_TARGET:
		_busy_until = _now() + 5.0
		await _shot("05_target")
		if battle.mode == BattleScreen.Mode.IDLE:
			return
		if battle.target_ids.is_empty():
			battle._cancel_mode()
		else:
			var id: int = battle.target_ids[randi() % battle.target_ids.size()]
			_log("选择目标 %d" % id)
			battle._pick_target(id)
		_busy_until = _now() + 1.2
		return
	if not battle.started or battle.game_over:
		return
	if battle.board.is_empty():
		return
	_shot("04_board_start")
	if not battle.my_turn:
		return
	if battle.turn_count != _turn_seen:
		_turn_seen = battle.turn_count
		_tried.clear()
		_busy_until = _now() + 1.6   # 等回合横幅和抽牌动画
		if battle.turn_count == 4:
			_shot("07_midgame")
		if battle.turn_count == 7:
			_shot("08_lategame")
		return
	if battle._pending_play != null:
		return
	var me: Dictionary = battle.board.get("me", {})
	var pp := int(me.get("ppNum", 0))
	# 1. 出牌（每张卡每回合最多尝试一次）
	for v in battle._hand_order():
		var cost := int(v.data.get("cost", 0) if v.data.get("cost") != null else 0)
		var key := "h%d" % v.card_id
		if cost <= pp and not _tried.has(key) and v.data.get("canPlay", true) != false:
			_tried[key] = true
			_log("出牌 %s（%d费）" % [v.data.get("name", "?"), cost])
			_plays += 1
			# 一半的出牌模拟“拖到某个目标上松手”，测试直接指向
			if randf() < 0.5:
				var cands: Array = battle.enemy_area_views.values() + [battle.enemy_leader.portrait]
				var c: Control = cands[randi() % cands.size()]
				battle._remember_drop(c.get_global_rect().get_center())
			battle.play_hand(v)
			_busy_until = _now() + 1.3
			return
	# 2a. 框选群攻：有 2 个以上能攻击的随从时，大多数时候用框选一起打同一个目标（测试群攻流程）
	if not battle._group_queue.is_empty() or battle._group_waiting:
		return   # 群攻还在依次进行
	var ready_views: Array = []
	if not battle.has_pacifist():
		for v in battle.my_area_views.values():
			if not _tried.has("a%d" % v.card_id) and battle._can_attack(v):
				ready_views.append(v)
	if ready_views.size() >= 2 and randf() < 0.7:
		var r := Rect2(ready_views[0].position, ready_views[0].size)
		for v in ready_views:
			r = r.merge(Rect2(v.position, v.size))
			_tried["a%d" % v.card_id] = true
		battle._box_begin(r.position - Vector2(6, 6))
		battle._box_update(r.end + Vector2(6, 6))
		battle._box_end(r.end + Vector2(6, 6))
		if battle.target_ids.is_empty():
			battle._cancel_mode()
			return
		var gt: Control = battle.enemy_leader
		var gid: int = battle.target_ids[randi() % battle.target_ids.size()]
		if gid != battle.enemy_leader.leader_id:
			gt = battle.enemy_area_views.get(gid)
		_log("群攻 %d 个随从 -> %s" % [battle._group.size(), (gt as CardView).data.get("name", "?") if gt is CardView else "主战者"])
		_attacks += battle._group.size()
		_group_attacks += 1
		battle._try_attack_target(gt)
		_busy_until = _now() + 1.0
		return
	# 2. 攻击（反战之战生效时不攻击，否则直接判负）
	for v in ([] if battle.has_pacifist() else battle.my_area_views.values()):
		var key2 := "a%d" % v.card_id
		if _tried.has(key2):
			continue
		if v.data.get("canAttack") == true or v.data.get("canDash") == true:
			_tried[key2] = true
			battle._begin_attack(v)
			var targets: Array = battle.target_ids.duplicate()
			if targets.is_empty():
				battle._cancel_mode()
				continue
			# 目标列表已经按守护规则过滤（有守护时只剩守护随从）；守护优先，其次随机打脸或打随从
			var target: Control = battle.enemy_leader
			var guard_target: CardView = null
			for e in battle.enemy_area_views.values():
				if targets.has(e.card_id) and battle._has_kw(e.data, "守护"):
					guard_target = e
					break
			if guard_target != null:
				target = guard_target
			elif not targets.has(battle.enemy_leader.leader_id) or randf() < 0.4:
				for e in battle.enemy_area_views.values():
					if targets.has(e.card_id):
						target = e
						break
			_log("攻击 %s -> %s" % [v.data.get("name", "?"), (target as CardView).data.get("name", "?") if target is CardView else "主战者"])
			_attacks += 1
			battle._try_attack_target(target)
			_busy_until = _now() + 1.3
			return
	# 3. 主战者技能
	var leader = me.get("leader")
	if leader is Dictionary and leader.get("canUseSkill") == true and not _tried.has("skill") \
			and pp >= int(leader.get("skillCost", 0) if leader.get("skillCost") != null else 0):
		_tried["skill"] = true
		_log("使用技能")
		battle._on_skill_pressed()
		_busy_until = _now() + 1.3
		return
	# 4. 结束回合
	if not _tried.has("end"):
		_tried["end"] = true
		_log("结束回合")
		battle._on_end_pressed()
		_busy_until = _now() + 1.0
