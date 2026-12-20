// 对战背景：缓慢流动的星云 + 中央桌面光晕 + 暗角
shader_type canvas_item;

uniform vec4 color_a : source_color = vec4(0.05, 0.07, 0.16, 1.0);
uniform vec4 color_b : source_color = vec4(0.22, 0.09, 0.30, 1.0);
uniform vec4 color_c : source_color = vec4(0.05, 0.25, 0.35, 1.0);
uniform vec4 glow_color : source_color = vec4(0.95, 0.72, 0.35, 1.0);
uniform float speed = 0.02;
uniform float table_glow = 0.18;
uniform float aspect = 1.7778;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float noise(vec2 p) {
	vec2 i = floor(p); vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
	           mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}
float fbm(vec2 p) {
	float v = 0.0; float a = 0.5;
	for (int i = 0; i < 5; i++) { v += a * noise(p); p = p * 2.03 + vec2(1.7, 9.2); a *= 0.5; }
	return v;
}

void fragment() {
	vec2 uv = UV;
	vec2 p = vec2(uv.x * aspect, uv.y) * 2.2;
	float t = TIME * speed;
	vec2 q = vec2(fbm(p + vec2(t, -t)), fbm(p + vec2(-t * 0.7, t * 1.3) + 4.0));
	float n = fbm(p + 2.0 * q + vec2(t * 2.0, 0.0));
	vec3 col = mix(color_a.rgb, color_b.rgb, smoothstep(0.25, 0.85, n));
	col = mix(col, color_c.rgb, smoothstep(0.55, 1.0, q.y) * 0.6);
	// 稀疏星点
	vec2 sp = uv * vec2(aspect, 1.0) * 140.0;
	float star = step(0.9965, hash(floor(sp))) * (0.5 + 0.5 * sin(TIME * 2.0 + hash(floor(sp)) * 40.0));
	col += vec3(star) * 0.6;
	// 中央桌面光晕（两排战场所在的区域）
	vec2 c = (uv - vec2(0.52, 0.5)) * vec2(aspect * 0.55, 1.25);
	col += glow_color.rgb * table_glow * exp(-dot(c, c) * 3.0);
	// 暗角
	vec2 v = uv - 0.5;
	col *= 1.0 - dot(v, v) * 1.1;
	COLOR = vec4(col, 1.0);
}
