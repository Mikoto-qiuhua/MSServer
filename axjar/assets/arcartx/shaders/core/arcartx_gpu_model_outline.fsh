#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// ArcartX GPU 蒙皮发光描边片段着色器（1.21.8+）。复用主顶点着色器的蒙皮，
// 这里只按 diffuse alpha 裁剪轮廓、输出纯 ColorModulator(队伍色)，渲进 entityOutlineTarget，
// 由原版实体轮廓后处理描边缘(透墙)。

uniform sampler2D Sampler0;

in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0);
    if (color.a < 0.1) discard;
    fragColor = vec4(ColorModulator.rgb, 1.0);
}
