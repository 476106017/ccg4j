// 卡面插画（程序化生成）：按卡名生成的种子决定纹理形态，职业/类型决定配色。
// 服务端没有卡图，用它让每张卡看起来都不一样；以后有真实卡图时换成 TextureRect 即可。
shader_type canvas_item;

uniform float seed = 0.0;
uniform vec4 color_a : source_color = vec4(0.2, 0.1, 0.1, 1.0);
uniform vec4 color_b : source_color = vec4(0.9, 0.5, 0.2, 1.0);
uniform float shimmer = 0.0;   // 金卡/传说卡的流光强度
uniform float dim = 0.0;       // 变暗（不可用时）

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7)) + seed * 17.13) * 43758.5453); }
float noise(vec2 p) {
	vec2 i = floor(p); vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
	           mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}
float fbm(vec2 p) {
	float v = 0.0; float a = 0.5;
	for (int i = 0; i < 4; i++) { v += a * noise(p); p *= 2.1; a *= 0.5; }
	return v;
}

void fragment() {
	vec2 uv = UV;
	vec2 c = uv - vec2(0.5, 0.55);
	float ang = atan(c.y, c.x);
	float r = length(c);
	float swirl = fbm(vec2(ang * 1.5 + seed, r * 4.0 - TIME * 0.05) * 1.6 + seed * 3.0);
	float clouds = fbm(uv * 3.0 + vec2(seed * 7.0, TIME * 0.03));
	float m = smoothstep(0.2, 0.85, swirl * 0.6 + clouds * 0.6);
	vec3 col = mix(color_a.rgb, color_b.rgb, m);
	// 中心光源
	col += color_b.rgb * 0.55 * exp(-r * r * 14.0);
	// 流光：一条斜向移动的亮带
	float band = smoothstep(0.08, 0.0, abs(fract(uv.x + uv.y * 0.6 - TIME * 0.25) - 0.5));
	col += vec3(1.0, 0.95, 0.8) * band * shimmer * 0.55;
	// 边缘压暗
	col *= 1.0 - smoothstep(0.35, 0.75, r) * 0.55;
	col = mix(col, vec3(dot(col, vec3(0.3, 0.59, 0.11))) * 0.45, dim);
	COLOR = vec4(col, 1.0);
}
