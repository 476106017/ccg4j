extends Node
## 网络层（自动加载为全局单例 Net）
##
## 和服务端的通信分两部分：
##   1. HTTP：登录 / 注册（/api/auth/login|register），拿到 Spring Session 的会话 Cookie；
##      以及拉取静态资源 keyword.json（关键词说明）。
##   2. WebSocket：/api/{用户名}。握手时把会话 Cookie 放进请求头，服务端就能认出登录账号。
##      之后所有对局指令都是纯文本（如 "play::1 10023"），服务端推送的都是
##      {"channel": "...", "data": ...} 形式的 JSON。
##
## 浏览器会自动带 Cookie，Godot 不会，所以这里手动保存并在握手时带上。

signal connected
signal disconnected(reason: String)
## 服务端推送的一条消息
signal message(channel: String, data: Variant)

const SETTINGS_PATH := "user://settings.cfg"

var server_url := "http://localhost"
var username := ""
var session_cookie := ""      ## 形如 "SESSIONID=xxxx"（可能有多个，用“; ”分隔），游客为空
var is_guest := true
var keywords := {}            ## 关键词 -> 说明，来自服务端 keyword.json
var verbose := false          ## 命令行 --verbose-net 时打印收发内容

var _ws := WebSocketPeer.new()
var _last_state := WebSocketPeer.STATE_CLOSED
var _want_open := false


func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	_load_settings()
	for arg in OS.get_cmdline_user_args():
		if arg == "--verbose-net":
			verbose = true
		elif arg.begins_with("--server="):
			server_url = arg.substr(9)


# region 设置持久化
func _load_settings() -> void:
	var cfg := ConfigFile.new()
	if cfg.load(SETTINGS_PATH) == OK:
		server_url = cfg.get_value("net", "server", server_url)
		username = cfg.get_value("net", "username", username)


func save_settings() -> void:
	var cfg := ConfigFile.new()
	cfg.load(SETTINGS_PATH)
	cfg.set_value("net", "server", server_url)
	# 游客名不记：下次打开登录框仍显示上次登录的账号
	if not is_guest:
		cfg.set_value("net", "username", username)
	cfg.save(SETTINGS_PATH)
# endregion


# region HTTP
## 规范化服务器地址：补全协议、去掉末尾的斜杠
func normalized_server() -> String:
	var s := server_url.strip_edges()
	if not (s.begins_with("http://") or s.begins_with("https://")):
		s = "http://" + s
	while s.ends_with("/"):
		s = s.left(s.length() - 1)
	return s


## 发一个 HTTP 请求并等待结果。返回 {ok, code, body, headers}
func http_request(path: String, method := HTTPClient.METHOD_GET, body := "") -> Dictionary:
	var http := HTTPRequest.new()
	http.timeout = 15.0
	add_child(http)
	var headers := PackedStringArray(["Content-Type: application/json", "Accept: application/json"])
	if session_cookie != "":
		headers.append("Cookie: " + session_cookie)
	var err := http.request(normalized_server() + path, headers, method, body)
	if err != OK:
		http.queue_free()
		return {"ok": false, "code": 0, "body": "", "headers": PackedStringArray(), "error": "请求发送失败（%d）" % err}
	var res: Array = await http.request_completed
	http.queue_free()
	var result: int = res[0]
	var code: int = res[1]
	var resp_headers: PackedStringArray = res[2]
	var text: String = (res[3] as PackedByteArray).get_string_from_utf8()
	if result != HTTPRequest.RESULT_SUCCESS:
		return {"ok": false, "code": code, "body": text, "headers": resp_headers,
			"error": "无法连接服务器（%s）" % _result_name(result)}
	return {"ok": code >= 200 and code < 300, "code": code, "body": text, "headers": resp_headers}


## 调用 REST 接口并解析 JSON。返回 {ok, code, data, message}
## message 是给玩家看的错误说明（失败时才有意义）。401 时说明需要重新登录。
func api(path: String, method := HTTPClient.METHOD_GET, body: Variant = null) -> Dictionary:
	var text: String = "" if body == null else (str(body) if body is String else JSON.stringify(body))
	var r := await http_request(path, method, text)
	var data = JSON.parse_string(r.body) if r.body != "" else null
	var msg := ""
	if not r.ok:
		msg = str(r.get("error", ""))
		if msg == "":
			if r.code == 401:
				msg = "请先登录（会话可能已过期）"
			elif data is Dictionary:
				for key in ["message", "error"]:
					if data.has(key) and str(data[key]) != "":
						msg = str(data[key])
						break
			if msg == "" or msg == "Bad Request" or msg == "Internal Server Error":
				msg = "请求失败（HTTP %d）" % r.code
	return {"ok": r.ok, "code": r.code, "data": data, "message": msg}


func _result_name(result: int) -> String:
	match result:
		HTTPRequest.RESULT_CANT_CONNECT: return "连接被拒绝"
		HTTPRequest.RESULT_CANT_RESOLVE: return "无法解析域名"
		HTTPRequest.RESULT_TIMEOUT: return "超时"
		HTTPRequest.RESULT_TLS_HANDSHAKE_ERROR: return "TLS 握手失败"
	return "错误码 %d" % result


## 登录或注册。成功后保存会话 Cookie。返回 {ok, message}
func login(user: String, password: String, register := false) -> Dictionary:
	session_cookie = ""
	var path := "/api/auth/register" if register else "/api/auth/login"
	var body := JSON.stringify({"username": user, "password": password})
	var r := await http_request(path, HTTPClient.METHOD_POST, body)
	if not r.ok:
		var msg: String = r.get("error", "")
		if msg == "":
			msg = _error_message(r.body, r.code, register)
		return {"ok": false, "message": msg}
	# 保存服务端设置的全部 Cookie（会话 Cookie 名由服务端配置决定，例如 SESSIONID、SESSION、JSESSIONID）
	var cookies := []
	for h in r.headers:
		var hs := str(h)
		if hs.to_lower().begins_with("set-cookie:"):
			var pair := hs.substr(11).strip_edges().split(";")[0].strip_edges()
			if pair.contains("=") and not pair.ends_with("="):
				cookies.append(pair)
	session_cookie = "; ".join(cookies)
	var data = JSON.parse_string(r.body)
	username = user
	if data is Dictionary and data.has("username"):
		username = str(data["username"])
	is_guest = false
	save_settings()
	return {"ok": true, "message": "登录成功"}


func _error_message(body: String, code: int, register: bool) -> String:
	var data = JSON.parse_string(body)
	if data is Dictionary:
		for key in ["message", "error"]:
			if data.has(key) and str(data[key]) != "" and str(data[key]) != "Unauthorized":
				return str(data[key])
	if code == 401:
		return "用户名或密码错误"
	if code == 409 or (register and code == 400):
		return "注册失败（用户名可能已被占用）"
	return "请求失败（HTTP %d）" % code


## 游客模式：不登录，直接用一个名字连 WebSocket（已注册的名字会被服务端拒绝）
func use_guest(name: String) -> void:
	session_cookie = ""
	is_guest = true
	username = name
	save_settings()


## 拉取关键词说明，用于卡牌悬停提示（失败不影响对战）
func fetch_keywords() -> void:
	var r := await http_request("/keyword.json")
	if not r.ok:
		return
	var data = JSON.parse_string(r.body)
	if data is Dictionary and data.get("keywords") is Array:
		for item in data["keywords"]:
			if item is Dictionary:
				keywords[str(item.get("key", ""))] = str(item.get("desc", ""))
# endregion


# region WebSocket
func connect_ws() -> int:
	close_ws()
	_ws = WebSocketPeer.new()
	# 对局信息（battleInfo）是整张棋盘的 JSON，可能超过默认 64KB 缓冲区
	_ws.inbound_buffer_size = 8 * 1024 * 1024
	_ws.outbound_buffer_size = 256 * 1024
	_ws.max_queued_packets = 4096
	if session_cookie != "":
		_ws.handshake_headers = PackedStringArray(["Cookie: " + session_cookie])
	var base := normalized_server()
	var ws_url := ("wss://" + base.substr(8)) if base.begins_with("https://") else ("ws://" + base.substr(7))
	ws_url += "/api/" + username.uri_encode()
	var err := _ws.connect_to_url(ws_url)
	_want_open = err == OK
	_last_state = WebSocketPeer.STATE_CONNECTING if err == OK else WebSocketPeer.STATE_CLOSED
	if verbose:
		print("[net] connect ", ws_url, " err=", err)
	return err


func close_ws() -> void:
	_want_open = false
	if _ws.get_ready_state() == WebSocketPeer.STATE_OPEN or _ws.get_ready_state() == WebSocketPeer.STATE_CONNECTING:
		_ws.close()
	_last_state = WebSocketPeer.STATE_CLOSED


func is_open() -> bool:
	return _ws.get_ready_state() == WebSocketPeer.STATE_OPEN


## 发送一条文本指令，例如 send("play::1")
func send(cmd: String) -> void:
	if not is_open():
		if verbose:
			print("[net] drop (not open): ", cmd)
		return
	if verbose:
		print("[net] >> ", cmd)
	_ws.send_text(cmd)


func _process(_delta: float) -> void:
	if _last_state == WebSocketPeer.STATE_CLOSED and not _want_open:
		return
	_ws.poll()
	var state := _ws.get_ready_state()
	if state != _last_state:
		if state == WebSocketPeer.STATE_OPEN:
			connected.emit()
		elif state == WebSocketPeer.STATE_CLOSED:
			var reason := _ws.get_close_reason()
			if reason == "":
				reason = "连接已断开（代码 %d）" % _ws.get_close_code()
			_want_open = false
			disconnected.emit(reason)
		_last_state = state
	while _ws.get_available_packet_count() > 0:
		var text := _ws.get_packet().get_string_from_utf8()
		var parsed = JSON.parse_string(text)
		if parsed is Dictionary and parsed.has("channel"):
			if verbose:
				print("[net] << ", parsed["channel"], " ", text.left(160))
			message.emit(str(parsed["channel"]), parsed.get("data"))
		elif verbose:
			print("[net] << (非 JSON) ", text.left(160))
# endregion
