// 主战者头像：旋转符文光环 + 内部星云，颜色区分敌我
shader_type canvas_item;

uniform vec4 base : source_color = vec4(0.15, 0.25, 0.55, 1.0);
uniform vec4 rim : source_color = vec4(0.95, 0.78, 0.4, 1.0);
uniform float seed = 1.0;
uniform float hurt = 0.0;   // 受伤闪红

float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233)) + seed) * 43758.5453); }
float noise(vec2 p) {
	vec2 i = floor(p); vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
	           mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

void fragment() {
	vec2 c = UV - 0.5;
	float r = length(c) * 2.0;
	float a = atan(c.y, c.x);
	float inside = 1.0 - smoothstep(0.86, 0.88, r);
	float n = noise(vec2(a * 2.0 + TIME * 0.2, r * 5.0 - TIME * 0.4)) * 0.6 + noise(c * 9.0 + TIME * 0.1) * 0.4;
	vec3 col = base.rgb * (0.55 + n * 0.9) + base.rgb * 1.2 * exp(-r * r * 3.0);
	// 符文环
	float ring = smoothstep(0.035, 0.0, abs(r - 0.93));
	float runes = step(0.5, fract(a * 6.0 / 3.14159 + TIME * 0.15)) * smoothstep(0.05, 0.0, abs(r - 0.93));
	col = mix(col, rim.rgb, ring * 0.9);
	col += rim.rgb * runes * 0.5;
	col = mix(col, vec3(1.0, 0.15, 0.1), hurt * 0.6);
	float alpha = max(inside, ring + runes * 0.6) * (1.0 - smoothstep(0.97, 1.0, r));
	COLOR = vec4(col, alpha * COLOR.a);
}
