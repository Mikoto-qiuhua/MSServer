/*
 * This file is part of ArcartX.
 * Copyright (c) 2026 17Artist. All rights reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission
 * from the copyright holder.
 */

#version 150

#define PI 3.14159265359
#define TAU 6.28318530718

uniform sampler2D Sampler0;

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMatrix;
    float LineWidth;
};

layout(std140) uniform ArcartXShapeParams {
    // vec4 group (align 16, 16 bytes each)
    vec4 StrokeColor;
    vec4 ShadowColor;
    vec4 RippleColor;
    vec4 NeonColor;
    vec4 GradientColor1;
    vec4 GradientColor2;
    vec4 SliceBorders;
    vec4 TexSliceBorders;
    vec4 TextureUVBounds;
    vec4 LightFlowColor;
    vec4 EnergyColor;
    vec4 RectClipBounds;
    // vec2 group (align 8, 8 bytes each)
    vec2 RectSize;
    vec2 ShadowOffset;
    vec2 RippleOrigin;
    vec2 TextureSize;
    vec2 TargetSize;
    vec2 PieCenter;
    vec2 ScreenPos;
    // float/int group (align 4, 4 bytes each)
    float Radius;
    int ShapeType;
    int UseTexture;
    int EnableStroke;
    float StrokeWidth;
    int EnableShadow;
    float ShadowBlur;
    int EnableRipple;
    float RippleProgress;
    float RippleWidth;
    int EnableNeon;
    float NeonSize;
    float NeonIntensity;
    int NeonAnimated;
    float Time;
    int EnableGradient;
    int GradientType;
    float GradientAngle;
    int EnableNineSlice;
    int EnableLightFlow;
    float LightFlowSpeed;
    float LightFlowWidth;
    float LightFlowAngle;
    int LightFlowMode;
    int EnableEnergy;
    float EnergyIntensity;
    float EnergyFrequency;
    float EnergySpeed;
    int EnergyPattern;
    int EnablePieClip;
    float PieStartAngle;
    float PieEndAngle;
    float PieFeather;
    int EnableRectClip;
    float RectClipFeather;
};

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

float roundedRectSDF(vec2 p, vec2 size, float r) {
    vec2 q = abs(p) - size + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float ellipseSDF(vec2 p, vec2 size) {
    vec2 pNorm = p / size;
    return (length(pNorm) - 1.0) * min(size.x, size.y);
}

float rectSDF(vec2 p, vec2 size) {
    vec2 q = abs(p) - size;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0));
}

float getShapeSDF(vec2 p, vec2 size, float r) {
    if (ShapeType == 1) {
        return ellipseSDF(p, size);
    } else if (ShapeType == 2) {
        return rectSDF(p, size);
    } else {
        return roundedRectSDF(p, size, r);
    }
}

vec4 computeGradient(vec2 uv) {
    float t = 0.0;
    
    if (GradientType == 0) {
        float angle = GradientAngle;
        vec2 dir = vec2(cos(angle), sin(angle));
        t = dot(uv, dir) + 0.5;
    } else if (GradientType == 1) {
        t = length(uv) * 2.0;
    } else if (GradientType == 2) {
        float angle = atan(uv.y, uv.x);
        float startAngle = GradientAngle;

        float relativeAngle = mod(angle - startAngle + PI, TAU);

        t = relativeAngle / TAU;

        t = 1.0 - abs(t * 2.0 - 1.0);
    } else {
        t = (abs(uv.x) + abs(uv.y)) * 2.0;
    }
    
    t = clamp(t, 0.0, 1.0);
    return mix(GradientColor1, GradientColor2, t);
}

vec2 nineSliceUV(vec2 uv) {
    vec2 clampedUV = clamp(uv, 0.0, 1.0);

    float targetLeft = SliceBorders.x;
    float targetRight = SliceBorders.y;
    float targetTop = SliceBorders.z;
    float targetBottom = SliceBorders.w;

    float texLeft = TexSliceBorders.x;
    float texRight = TexSliceBorders.y;
    float texTop = TexSliceBorders.z;
    float texBottom = TexSliceBorders.w;

    vec2 pixelPos = clampedUV * TargetSize;

    float targetCenterWidth = TargetSize.x - targetLeft - targetRight;
    float targetCenterHeight = TargetSize.y - targetTop - targetBottom;

    float texCenterWidth = TextureSize.x - texLeft - texRight;
    float texCenterHeight = TextureSize.y - texTop - texBottom;
    
    vec2 texUV;


    if (pixelPos.x < targetLeft) {
        float t = pixelPos.x / max(targetLeft, 0.001);
        texUV.x = t * texLeft;
    } else if (pixelPos.x > TargetSize.x - targetRight) {
        float distFromRight = TargetSize.x - pixelPos.x;
        float t = distFromRight / max(targetRight, 0.001);
        texUV.x = TextureSize.x - t * texRight;
    } else {
        float t = (pixelPos.x - targetLeft) / max(targetCenterWidth, 0.001);
        texUV.x = texLeft + t * texCenterWidth;
    }


    if (pixelPos.y < targetTop) {
        float t = pixelPos.y / max(targetTop, 0.001);
        texUV.y = t * texTop;
    } else if (pixelPos.y > TargetSize.y - targetBottom) {
        float distFromBottom = TargetSize.y - pixelPos.y;
        float t = distFromBottom / max(targetBottom, 0.001);
        texUV.y = TextureSize.y - t * texBottom;
    } else {
        float t = (pixelPos.y - targetTop) / max(targetCenterHeight, 0.001);
        texUV.y = texTop + t * texCenterHeight;
    }
    
    return texUV / TextureSize;
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p, int octaves) {
    float value = 0.0;
    float amplitude = 0.5;
    float frequency = 1.0;

    if (octaves >= 1) { value += amplitude * noise(p * frequency); amplitude *= 0.5; frequency *= 2.0; }
    if (octaves >= 2) { value += amplitude * noise(p * frequency); amplitude *= 0.5; frequency *= 2.0; }
    if (octaves >= 3) { value += amplitude * noise(p * frequency); amplitude *= 0.5; frequency *= 2.0; }
    if (octaves >= 4) { value += amplitude * noise(p * frequency); amplitude *= 0.5; frequency *= 2.0; }
    if (octaves >= 5) { value += amplitude * noise(p * frequency); amplitude *= 0.5; frequency *= 2.0; }
    if (octaves >= 6) { value += amplitude * noise(p * frequency); }
    
    return value;
}


float computeLightFlow(vec2 uv) {
    float flow = 0.0;
    float t = Time * LightFlowSpeed;
    
    if (LightFlowMode == 0) {
        float angle = LightFlowAngle;
        vec2 dir = vec2(cos(angle), sin(angle));
        float pos = dot(uv, dir) + 0.5;
        pos = fract(pos - t);
        flow = smoothstep(0.0, LightFlowWidth, pos) * smoothstep(LightFlowWidth * 2.0, LightFlowWidth, pos);
    } 
    else if (LightFlowMode == 1) {
        float angle = atan(uv.y, uv.x);
        float pos = (angle + PI) / TAU;
        pos = fract(pos - t);
        flow = smoothstep(0.0, LightFlowWidth, pos) * smoothstep(LightFlowWidth * 2.0, LightFlowWidth, pos);
    }
    else if (LightFlowMode == 2) {
        float pos1 = fract((uv.x + uv.y) * 0.5 + 0.5 - t);
        float pos2 = fract((uv.x - uv.y) * 0.5 + 0.5 + t * 0.7);
        float flow1 = smoothstep(0.0, LightFlowWidth, pos1) * smoothstep(LightFlowWidth * 2.0, LightFlowWidth, pos1);
        float flow2 = smoothstep(0.0, LightFlowWidth, pos2) * smoothstep(LightFlowWidth * 2.0, LightFlowWidth, pos2);
        flow = max(flow1, flow2) * 0.8;
    }
    
    return flow;
}

float computePieClip(vec2 uv) {
    vec2 center = PieCenter;
    vec2 dir = uv - center;
    
    float angle = atan(dir.y, dir.x);
    
    float startAngle = PieStartAngle;
    float endAngle = PieEndAngle;

    float normalizedAngle = angle;

    float clipAlpha = 0.0;
    
    if (startAngle <= endAngle) {
        if (normalizedAngle >= startAngle && normalizedAngle <= endAngle) {
            clipAlpha = 1.0;

            if (PieFeather > 0.0) {
                float distToStart = normalizedAngle - startAngle;
                float distToEnd = endAngle - normalizedAngle;
                float edgeDist = min(distToStart, distToEnd);
                clipAlpha = smoothstep(0.0, PieFeather, edgeDist);
            }
        }
    } else {
        if (normalizedAngle >= startAngle || normalizedAngle <= endAngle) {
            clipAlpha = 1.0;

            if (PieFeather > 0.0) {
                float distToStart = normalizedAngle >= startAngle ? 
                    (normalizedAngle - startAngle) : 
                    (normalizedAngle + TAU - startAngle);
                float distToEnd = normalizedAngle <= endAngle ? 
                    (endAngle - normalizedAngle) : 
                    (endAngle + TAU - normalizedAngle);
                float edgeDist = min(distToStart, distToEnd);
                clipAlpha = smoothstep(0.0, PieFeather, edgeDist);
            }
        }
    }
    
    return clipAlpha;
}

float computeRectClip(vec2 uv) {
    vec2 screenPixel = ScreenPos + uv * RectSize;

    float clipLeft = RectClipBounds.x;
    float clipTop = RectClipBounds.y;
    float clipRight = RectClipBounds.x + RectClipBounds.z;
    float clipBottom = RectClipBounds.y + RectClipBounds.w;

    float distLeft = screenPixel.x - clipLeft;
    float distRight = clipRight - screenPixel.x;
    float distTop = screenPixel.y - clipTop;
    float distBottom = clipBottom - screenPixel.y;

    float minDist = min(min(distLeft, distRight), min(distTop, distBottom));

    float clipAlpha;
    if (RectClipFeather > 0.0) {
        clipAlpha = smoothstep(0.0, RectClipFeather, minDist);
    } else {
        clipAlpha = minDist >= 0.0 ? 1.0 : 0.0;
    }
    
    return clipAlpha;
}

float computeEnergy(vec2 uv, vec2 pixelPos, float dist) {
    float energy = 0.0;
    float t = Time * EnergySpeed;
    
    if (EnergyPattern == 0) {
        float pulse = sin(length(uv) * EnergyFrequency - t * 3.0);
        pulse = pulse * 0.5 + 0.5;
        pulse = pow(pulse, 2.0);

        float edge = 1.0 - smoothstep(0.0, 5.0, abs(dist));
        energy = pulse * (0.3 + edge * 0.7);
    }
    else if (EnergyPattern == 1) {
        float wave1 = sin(uv.x * EnergyFrequency * 10.0 + t * 2.0);
        float wave2 = sin(uv.y * EnergyFrequency * 8.0 - t * 1.5);
        float wave3 = sin((uv.x + uv.y) * EnergyFrequency * 6.0 + t);
        
        energy = (wave1 + wave2 + wave3) / 6.0 + 0.5;
        energy = pow(energy, 1.5);
    }
    else if (EnergyPattern == 2) {
        float arc = 0.0;
        for (int i = 0; i < 3; i++) {
            float offset = float(i) * 1.234;
            float n = fbm(vec2(uv.x * 3.0 + offset, t + offset), 4);
            float arcPos = (n - 0.5) * 0.5;
            float arcDist = abs(uv.y - arcPos);
            arc += exp(-arcDist * 20.0) * (0.5 + 0.5 * sin(t * 10.0 + float(i)));
        }
        energy = arc;

        energy *= 0.7 + 0.3 * noise(vec2(t * 20.0, 0.0));
    }
    else if (EnergyPattern == 3) {
        float plasma = 0.0;
        plasma += sin(uv.x * EnergyFrequency * 5.0 + t);
        plasma += sin(uv.y * EnergyFrequency * 5.0 + t * 1.1);
        plasma += sin((uv.x + uv.y) * EnergyFrequency * 5.0 + t * 1.2);
        plasma += sin(length(uv) * EnergyFrequency * 10.0 - t * 2.0);
        
        plasma = plasma / 8.0 + 0.5;
        energy = plasma;

        energy += fbm(uv * 5.0 + t * 0.3, 3) * 0.2;
    }
    
    return clamp(energy * EnergyIntensity, 0.0, 1.0);
}

void main() {
    vec2 uv = texCoord - 0.5;

    vec2 pixelPos = uv * RectSize;
    
    float dist = getShapeSDF(pixelPos, RectSize * 0.5, Radius);
    float aa = fwidth(dist) * 0.75;
    
    vec4 finalColor = vec4(0.0);

    if (EnableShadow != 0) {
        vec2 shadowPixelPos = pixelPos - ShadowOffset;
        float shadowDist = getShapeSDF(shadowPixelPos, RectSize * 0.5, Radius);
        float shadowAlpha = 1.0 - smoothstep(0.0, ShadowBlur, shadowDist);
        vec4 shadow = ShadowColor;
        shadow.a *= shadowAlpha;
        finalColor = shadow;
    }

    if (EnableNeon != 0) {
        float glowAlpha = 0.0;
        float intensity = NeonIntensity;
        
        if (NeonAnimated != 0) {
            intensity *= 0.7 + 0.3 * sin(Time * 3.0);
        }
        
        for (float i = 1.0; i <= 3.0; i++) {
            float layerSize = NeonSize * (i / 3.0);
            float layerAlpha = exp(-dist * dist / (layerSize * layerSize * 0.5));
            glowAlpha += layerAlpha * (1.0 / i);
        }
        glowAlpha = clamp(glowAlpha * intensity, 0.0, 1.0);
        
        vec4 glow = NeonColor;
        glow.a *= glowAlpha;

        finalColor.rgb = finalColor.rgb * (1.0 - glow.a) + glow.rgb * glow.a;
        finalColor.a = finalColor.a * (1.0 - glow.a) + glow.a;
    }

    float shapeAlpha = (ShapeType == 2) ? (dist < 0.0 ? 1.0 : 0.0) : 1.0 - smoothstep(-aa, aa, dist);
    
    vec4 baseColor;

    if (UseTexture != 0) {
        vec2 sampleUV = texCoord;
        if (EnableNineSlice != 0) {
            sampleUV = nineSliceUV(texCoord);
        }
        vec2 uvMin = TextureUVBounds.xy;
        vec2 uvMax = TextureUVBounds.zw;
        sampleUV = uvMin + sampleUV * (uvMax - uvMin);
        
        baseColor = texture(Sampler0, sampleUV) * vertexColor;
    } else {
        baseColor = vertexColor;
    }

    if (EnableGradient != 0) {
        vec4 gradColor = computeGradient(uv);
        baseColor.rgb = mix(baseColor.rgb, gradColor.rgb, gradColor.a);
    }

    if (EnableLightFlow != 0) {
        float flow = computeLightFlow(uv);
        vec4 flowColor = LightFlowColor;
        flowColor.a *= flow;

        baseColor.rgb += flowColor.rgb * flowColor.a;
        baseColor.rgb = min(baseColor.rgb, vec3(1.0));
    }

    if (EnableEnergy != 0) {
        float energy = computeEnergy(uv, pixelPos, dist);
        vec4 energyCol = EnergyColor;
        energyCol.a *= energy;

        baseColor.rgb += energyCol.rgb * energyCol.a * 1.5;
        baseColor.rgb = min(baseColor.rgb, vec3(1.2));

        float edgeGlow = 1.0 - smoothstep(0.0, 3.0, abs(dist));
        baseColor.rgb += energyCol.rgb * edgeGlow * energy * 0.5;
    }

    if (EnableRipple != 0 && RippleProgress > 0.0 && RippleProgress < 1.0) {
        vec2 rippleCenter = RippleOrigin * RectSize;
        vec2 pixelFromCenter = pixelPos - (rippleCenter - RectSize * 0.5);
        float rippleDist = length(pixelFromCenter);

        float maxRadius = max(RectSize.x, RectSize.y) * 0.8;
        float normalizedDist = rippleDist / maxRadius;

        float wavePos = RippleProgress * 1.2;

        float mainWave = smoothstep(RippleWidth * 1.5, 0.0, abs(normalizedDist - wavePos));

        float innerGlow = smoothstep(wavePos, 0.0, normalizedDist) * (1.0 - RippleProgress);

        float outerRing = smoothstep(RippleWidth * 0.5, 0.0, abs(normalizedDist - wavePos * 0.95));
        outerRing *= smoothstep(0.0, 0.3, RippleProgress);

        float secondWavePos = max(0.0, RippleProgress - 0.15) * 1.3;
        float secondWave = smoothstep(RippleWidth * 0.8, 0.0, abs(normalizedDist - secondWavePos));
        secondWave *= smoothstep(0.15, 0.25, RippleProgress) * 0.5;

        float fadeIn = smoothstep(0.0, 0.08, RippleProgress);
        float fadeOut = 1.0 - smoothstep(0.6, 1.0, RippleProgress);

        float rippleEffect = (mainWave + innerGlow * 0.3 + outerRing * 0.4 + secondWave) * fadeIn * fadeOut;
        rippleEffect = clamp(rippleEffect, 0.0, 1.0);

        vec3 rippleRGB = RippleColor.rgb;
        baseColor.rgb = mix(baseColor.rgb, rippleRGB, rippleEffect * RippleColor.a);
        baseColor.rgb += rippleRGB * innerGlow * 0.15 * fadeOut * RippleColor.a;
    }

    if (EnableStroke != 0 && StrokeWidth > 0.0) {
        float innerDist = dist + StrokeWidth;
        float innerAlpha = (ShapeType == 2) ? (innerDist < 0.0 ? 1.0 : 0.0) : 1.0 - smoothstep(-aa, aa, innerDist);
        float strokeAlpha = shapeAlpha - innerAlpha;
        
        vec4 fillColor = baseColor;
        fillColor.a *= innerAlpha;
        
        vec4 strokeFinal = StrokeColor;
        strokeFinal.a *= strokeAlpha;

        if (EnableLightFlow != 0) {
            float flow = computeLightFlow(uv);
            strokeFinal.rgb += LightFlowColor.rgb * flow * 0.5;
        }
        
        baseColor.rgb = fillColor.rgb * fillColor.a + strokeFinal.rgb * strokeFinal.a * (1.0 - fillColor.a);
        baseColor.a = fillColor.a + strokeFinal.a * (1.0 - fillColor.a);
        
        if (baseColor.a > 0.0) {
            baseColor.rgb /= baseColor.a;
        }
    } else {
        baseColor.a *= shapeAlpha;
    }

    finalColor.rgb = finalColor.rgb * (1.0 - baseColor.a) + baseColor.rgb * baseColor.a;
    finalColor.a = finalColor.a * (1.0 - baseColor.a) + baseColor.a;

    float clipAlpha = 1.0;

    if (EnablePieClip != 0) {
        clipAlpha *= computePieClip(uv + 0.5);
    }

    if (EnableRectClip != 0) {
        clipAlpha *= computeRectClip(texCoord);
    }
    
    finalColor.a *= clipAlpha;
    
    fragColor = finalColor * ColorModulator;
}
