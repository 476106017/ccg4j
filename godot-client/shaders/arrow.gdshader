// 指向箭头：沿线流动的能量条纹
shader_type canvas_item;

uniform vec4 tint : source_color = vec4(1.0, 0.45, 0.25, 1.0);

void fragment() {
	float flow = fract(UV.x * 6.0 - TIME * 2.5);
	float stripe = smoothstep(0.0, 0.25, flow) * smoothstep(1.0, 0.55, flow);
	float edge = 1.0 - abs(UV.y - 0.5) * 2.0;
	vec3 col = mix(tint.rgb, vec3(1.0, 0.95, 0.8), stripe * 0.6);
	COLOR = vec4(col, (0.45 + 0.55 * stripe) * smoothstep(0.0, 0.5, edge) * COLOR.a);
}
