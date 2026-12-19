class_name Catalog
extends RefCounted
## 卡牌目录：从 /api/cards/all 拉取全部卡牌并缓存，提供筛选和字段转换。
##
## REST 接口的字段和对战推送的不一样（cardType=“随从”、attack、health），
## 而 CardView 按对战推送的字段显示（TYPE=FOLLOW、atk、hp），这里统一转换。

const TYPE_MAP := {"随从": "FOLLOW", "法术": "SPELL", "护符": "AMULET", "装备": "EQUIP"}
const RARITY_ORDER := ["BRONZE", "SILVER", "GOLD", "RAINBOW", "LEGENDARY"]
const RARITY_NAMES := {"BRONZE": "铜", "SILVER": "银", "GOLD": "金", "RAINBOW": "虹", "LEGENDARY": "传说"}
## 分解获得的奥术之尘（与服务端 UserCollectionController.getDustValue 一致）
const DISENCHANT_DUST := {"BRONZE": 50, "SILVER": 200, "GOLD": 800, "RAINBOW": 1600, "LEGENDARY": 2400}
const DECK_MAX := 40
const DECK_MIN := 10
const COPY_MAX := 3

static var cards: Array = []          ## 转换后的卡牌（CardView 可直接显示），按费用、名字排序
static var by_code: Dictionary = {}
static var by_name: Dictionary = {}
static var jobs: Array = []           ## 出现过的职业，按卡牌数量降序
static var _loading := false


static func loaded() -> bool:
	return not cards.is_empty()


## 拉取卡牌目录（已缓存时直接返回）。返回错误说明，成功为空字符串
static func ensure_loaded() -> String:
	if loaded():
		return ""
	while _loading:
		await Net.get_tree().process_frame
	if loaded():
		return ""
	_loading = true
	var r: Dictionary = await Net.api("/api/cards/all")
	_loading = false
	if not r.ok or not (r.data is Array):
		return "读取卡牌目录失败：" + str(r.message)
	set_cards(r.data)
	return ""


static func set_cards(raw: Array) -> void:
	cards.clear()
	by_code.clear()
	by_name.clear()
	var job_count := {}
	for c in raw:
		if not (c is Dictionary):
			continue
		var v := to_view(c)
		cards.append(v)
		by_code[v.code] = v
		by_name[v.name] = v
		job_count[v.job] = int(job_count.get(v.job, 0)) + 1
	cards.sort_custom(func(a, b):
		if a.cost != b.cost:
			return a.cost < b.cost
		return str(a.name) < str(b.name))
	jobs = job_count.keys()
	jobs.sort_custom(func(a, b): return job_count[a] > job_count[b])


static func _int(v: Variant, def := 0) -> int:
	return def if v == null else int(v)


## REST 卡牌（目录或收藏）-> CardView 使用的字段
static func to_view(c: Dictionary) -> Dictionary:
	var type_cn := str(c.get("cardType", c.get("type", "")))
	var type: String = TYPE_MAP.get(type_cn, type_cn if type_cn in TYPE_MAP.values() else "FOLLOW")
	var atk = c.get("attack", c.get("atk"))
	var hp = c.get("health", c.get("hp"))
	var cd = c.get("countdown")
	var rarity = c.get("rarity")
	var v := {
		"code": str(c.get("code", "")),
		"name": str(c.get("name", "?")),
		"TYPE": type,
		"typeName": type_cn,
		"cost": _int(c.get("cost")),
		"job": str(c.get("job", "")) if c.get("job") != null else "",
		"race": c.get("race") if c.get("race") is Array else [],
		"keywords": c.get("keywords") if c.get("keywords") is Array else [],
		"mark": str(c.get("mark", "")) if c.get("mark") != null else "",
		"rarity": str(rarity) if rarity != null else "BRONZE",
		"atk": _int(atk),
		"hp": _int(hp),
		"maxHp": _int(hp),
		"addAtk": _int(c.get("addAtk")),
		# 装备用 countdown（耐久），护符用 countDown（倒数）；没有倒数时 CardView 显示 ∞
		"countdown": _int(cd, -1),
		"countDown": _int(cd, 0),
	}
	return v


## 按条件筛选。filters: {text, job, type, cost(-1 全部, 7 表示 7+), rarity, owned(bool), counts(code->数量)}
static func filter(list: Array, f: Dictionary) -> Array:
	var text := str(f.get("text", "")).strip_edges().to_lower()
	var job := str(f.get("job", ""))
	var type := str(f.get("type", ""))
	var cost := int(f.get("cost", -1))
	var rarity := str(f.get("rarity", ""))
	var owned := bool(f.get("owned", false))
	var counts: Dictionary = f.get("counts", {})
	var out := []
	for c in list:
		if job != "" and c.job != job:
			continue
		if type != "" and c.TYPE != type:
			continue
		if cost >= 0 and (c.cost != cost if cost < 7 else c.cost < 7):
			continue
		if rarity != "" and c.rarity != rarity:
			continue
		if owned and int(counts.get(c.code, 0)) <= 0:
			continue
		if text != "":
			var hay := (str(c.name) + " " + str(c.mark) + " " + " ".join(c.keywords) + " " + " ".join(c.race)).to_lower()
			if not hay.contains(text):
				continue
		out.append(c)
	return out
