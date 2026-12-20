class_name Art
extends RefCounted
## 卡面/主战者/技能/卡背图标（game-icons.net，CC BY 3.0，见 art/icons/CREDITS.txt）。
## art/icons/map.json：cards（卡名→图标）、leaders（主战者名→图标）、skills（技能名→图标）、back（卡背）。

const DIR := "res://art/icons/"
static var _map := {}
static var _cache := {}


static func _ensure() -> void:
	if not _map.is_empty():
		return
	var f := FileAccess.open(DIR + "map.json", FileAccess.READ)
	if f == null:
		_map = {"cards": {}, "leaders": {}, "skills": {}, "back": ""}
		return
	var parsed = JSON.parse_string(f.get_as_text())
	_map = parsed if parsed is Dictionary else {"cards": {}, "leaders": {}, "skills": {}, "back": ""}


static func _tex(icon: String) -> Texture2D:
	if icon == "":
		return null
	if _cache.has(icon):
		return _cache[icon]
	var path := DIR + icon + ".svg"
	var t: Texture2D = load(path) if ResourceLoader.exists(path) else null
	_cache[icon] = t
	return t


static func _lookup(group: String, key: String) -> Texture2D:
	_ensure()
	var g = _map.get(group)
	if not (g is Dictionary):
		return null
	return _tex(str(g.get(key, "")))


## 先按卡名找；衍生物或新卡没配图时按种族、再按类型给默认图标，保证每张卡都有图
static func card(name: String, data: Dictionary = {}) -> Texture2D:
	var t := _lookup("cards", name.strip_edges())
	if t != null:
		return t
	var races = data.get("race")
	if races is Array:
		for r in races:
			t = _lookup("races", str(r))
			if t != null:
				return t
	return _lookup("types", str(data.get("TYPE", "")))


static func leader(name: String) -> Texture2D:
	return _lookup("leaders", name)


static func skill(name: String) -> Texture2D:
	return _lookup("skills", name)


static func back() -> Texture2D:
	_ensure()
	return _tex(str(_map.get("back", "")))
