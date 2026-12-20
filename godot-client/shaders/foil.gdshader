// 卡框流光覆盖层（叠加在整张卡上，金卡/传说卡使用）
shader_type canvas_item;
render_mode blend_add;

uniform float strength = 0.35;
uniform float rainbow = 0.0;

vec3 hue(float h) {
	return clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
}

void fragment() {
	float x = UV.x + UV.y * 0.5 - TIME * 0.18;
	float band = smoothstep(0.12, 0.0, abs(fract(x) - 0.5));
	vec3 col = mix(vec3(1.0, 0.9, 0.6), hue(fract(UV.y * 0.8 + TIME * 0.1)), rainbow);
	COLOR = vec4(col * band * strength, 1.0);
}
