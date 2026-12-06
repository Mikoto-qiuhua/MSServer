/*
 * This file is part of ArcartX.
 * Copyright (c) 2026 17Artist. All rights reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission
 * from the copyright holder.
 */

#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMatrix;
    float LineWidth;
};

layout(std140) uniform Projection {
    mat4 ProjMat;
};

out vec2 texCoord;
out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord = UV0;
    vertexColor = Color;
}
