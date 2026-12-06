#version 330

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

// ArcartX GPU 蒙皮顶点着色器（1.21.8+ RenderPipeline）。
// BoneMatrices 是逐帧逐实体的 UBO，每个 mat4 = CPU 端预乘好的【实体世界×骨骼局部】累积变换，
// 故着色器极简：gl_Position = ProjMat * ModelViewMat * BoneMatrix[BoneIndex] * Position。
// 光照/overlay 不走顶点属性，从 UBO 尾部 packed 值 texelFetch（整实体一值）。

const int ARCARTX_MAX_BONES = 256;

in vec3 Position;
in vec2 UV0;
in vec3 Normal;
in float BoneIndex;

uniform sampler2D Sampler1;     // overlay
uniform sampler2D Sampler2;     // lightmap

layout(std140) uniform BoneMatrices {
    mat4 arcartxBones[ARCARTX_MAX_BONES];
    ivec4 arcartxEntityPacked;  // .xy = packedLight, .zw = packedOverlay
};

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;

void main() {
    int bi = int(BoneIndex);
    bi = clamp(bi, 0, ARCARTX_MAX_BONES - 1);
    mat4 boneMat = arcartxBones[bi];
    vec4 worldPos = boneMat * vec4(Position, 1.0);
    gl_Position = ProjMat * ModelViewMat * worldPos;

    sphericalVertexDistance = fog_spherical_distance(worldPos.xyz);
    cylindricalVertexDistance = fog_cylindrical_distance(worldPos.xyz);

    // 法线蒙皮进视空间并归一化（消除骨骼/模型非均匀缩放对光照的影响）
    vec3 viewNormal = normalize(mat3(ModelViewMat * boneMat) * Normal);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, viewNormal, vec4(1.0));
    lightMapColor = texelFetch(Sampler2, arcartxEntityPacked.xy / 16, 0);
    overlayColor = texelFetch(Sampler1, arcartxEntityPacked.zw, 0);
    texCoord0 = UV0;
}
