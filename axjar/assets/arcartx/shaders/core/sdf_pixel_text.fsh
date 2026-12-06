/*
 * This file is part of ArcartX.
 * Copyright (c) 2026 17Artist. All rights reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission
 * from the copyright holder.
 */

#version 150

uniform sampler2D Sampler0;

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMatrix;
    float LineWidth;
};

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

const float pxRange = 16.0; // SDFTextureAtlas.SDF_SPREAD
const float sharpness = 3.5;

float screenPxRange() {
    vec2 unitRange = vec2(pxRange) / vec2(textureSize(Sampler0, 0));
    vec2 screenTexSize = vec2(1.0) / fwidth(texCoord0);
    return max(0.5 * dot(unitRange, screenTexSize), 1.0);
}

void main() {
    float sd = texture(Sampler0, texCoord0).a;
    float screenPxDistance = screenPxRange() * (sd - 0.5);

    float alpha = clamp(screenPxDistance * sharpness + 0.5, 0.0, 1.0);
    
    vec4 color = vertexColor * ColorModulator;
    color.a *= alpha;
    
    if (color.a < 0.01) {
        discard;
    }
    
    fragColor = color;
}
