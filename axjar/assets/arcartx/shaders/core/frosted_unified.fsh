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
    vec4 _TintColor;
    vec2 RectSize;
    vec2 ShadowOffset;
    vec2 RippleOrigin;
    vec2 TextureSize;
    vec2 _ScreenSize;
    vec2 PieCenter;
    vec2 _RectPos;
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
    float _BlurAmount;
};

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;


float roundedRectSDF(vec2 p, vec2 size, float r) {
    vec2 q = abs(p) - size + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float ellipseSDF(vec2 p, vec2 size) {
    vec2 np = p / size;
    return (length(np) - 1.0) * min(size.x, size.y);
}

float rectSDF(vec2 p, vec2 size) {
    vec2 d = abs(p) - size;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
}

float computeSDF(vec2 p, vec2 size, float radius) {
    if (ShapeType == 1) {
        return ellipseSDF(p, size);
    } else if (ShapeType == 2) {
        return rectSDF(p, size);
    }
    return roundedRectSDF(p, size, radius);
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
    if (octaves >= 4) { value += amplitude * noise(p * frequency); }
    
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


float computeEnergy(vec2 uv, vec2 pixelPos, float dist) {
    float energy = 0.0;
    float t = Time * EnergySpeed;
    
    if (EnergyPattern == 0) {
        float wave = sin(length(uv) * 10.0 * EnergyFrequency - t * 5.0);
        energy = smoothstep(0.3, 0.7, wave * 0.5 + 0.5);
        energy *= 1.0 - smoothstep(0.0, 0.5, length(uv));
    }
    else if (EnergyPattern == 1) {
        float wave1 = sin(uv.x * 8.0 * EnergyFrequency + t * 3.0);
        float wave2 = sin(uv.y * 6.0 * EnergyFrequency - t * 2.0);
        energy = smoothstep(0.2, 0.8, (wave1 * wave2) * 0.5 + 0.5);
    }
    else if (EnergyPattern == 2) {
        float n = fbm(uv * 5.0 * EnergyFrequency + vec2(t, t * 0.7), 3);
        energy = smoothstep(0.3, 0.7, n);
        float edge = 1.0 - smoothstep(-3.0, 0.0, dist);
        energy *= edge;
    }
    else if (EnergyPattern == 3) {
        float n = fbm(uv * 3.0 * EnergyFrequency + vec2(t * 0.5, -t * 0.3), 4);
        float pulse = sin(t * 2.0) * 0.3 + 0.7;
        energy = smoothstep(0.2, 0.6, n) * pulse;
    }
    
    return energy * EnergyIntensity;
}


vec4 computeGradient(vec2 uv) {
    float t = 0.0;
    
    if (GradientType == 0) {
        float angle = GradientAngle;
        vec2 dir = vec2(cos(angle), sin(angle));
        t = dot(uv + 0.5, dir) * 0.5 + 0.5;
    } else if (GradientType == 1) {
        t = length(uv) * 1.414;
    } else if (GradientType == 2) {
        float angle = atan(uv.y, uv.x);
        float startAngle = GradientAngle;

        float relativeAngle = mod(angle - startAngle + PI, TAU);

        t = relativeAngle / TAU;

        t = 1.0 - abs(t * 2.0 - 1.0);
    }
    
    t = clamp(t, 0.0, 1.0);
    return mix(GradientColor1, GradientColor2, t);
}

void main() {
    vec2 uv = texCoord - 0.5;
    vec2 pixelPos = uv * RectSize;
    float dist = computeSDF(pixelPos, RectSize * 0.5, Radius);
    float aa = fwidth(dist) * 1.5;
    
    vec4 finalColor = vec4(0.0);

    if (EnableShadow != 0) {
        vec2 shadowPixelPos = pixelPos - ShadowOffset;
        float shadowDist = computeSDF(shadowPixelPos, RectSize * 0.5, Radius);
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
    
    float shapeAlpha = 1.0 - smoothstep(-aa, aa, dist);
    
    if (shapeAlpha < 0.01) {
        fragColor = finalColor * ColorModulator;
        return;
    }

    vec2 screenUV = gl_FragCoord.xy / _ScreenSize;
    
    vec4 blurColor = vec4(0.0);
    float totalWeight = 0.0;
    vec2 texelSize = 1.0 / _ScreenSize;

    float blurRadius = _BlurAmount * 0.5;

    blurColor = texture(Sampler0, screenUV);
    totalWeight = 1.0;
    

    const float goldenAngle = 2.39996323;  // PI * (3 - sqrt(5))
    float maxLayers = clamp(_BlurAmount * 0.5, 3.0, 6.0);
    

    for (int layer = 1; layer <= 6; layer++) {
        float fl = float(layer);

        float layerActive = step(fl, maxLayers);
        
        float layerRadius = fl / maxLayers * blurRadius;
        float layerWeight = exp(-(fl - 1.0) * 0.3) * layerActive;
        

        for (int j = 0; j < 6; j++) {
            float angle = float(j) * 1.0472 + fl * goldenAngle * 0.5;  // 1.0472 = PI/3
            vec2 offset = vec2(cos(angle), sin(angle)) * layerRadius * texelSize;
            vec2 sampleUV = clamp(screenUV + offset, 0.001, 0.999);
            
            blurColor += texture(Sampler0, sampleUV) * layerWeight;
            totalWeight += layerWeight;
        }
    }
    

    float axialRadius = blurRadius * 0.7;
    for (int i = 1; i <= 4; i++) {
        float fi = float(i);
        float offset1D = fi * axialRadius * 0.25;
        float weight = exp(-fi * fi * 0.1);
        

        blurColor += texture(Sampler0, clamp(screenUV + vec2(offset1D * texelSize.x, 0.0), 0.001, 0.999)) * weight;
        blurColor += texture(Sampler0, clamp(screenUV - vec2(offset1D * texelSize.x, 0.0), 0.001, 0.999)) * weight;

        blurColor += texture(Sampler0, clamp(screenUV + vec2(0.0, offset1D * texelSize.y), 0.001, 0.999)) * weight;
        blurColor += texture(Sampler0, clamp(screenUV - vec2(0.0, offset1D * texelSize.y), 0.001, 0.999)) * weight;

        vec2 diagOffset = vec2(offset1D * 0.707) * texelSize;
        blurColor += texture(Sampler0, clamp(screenUV + diagOffset, 0.001, 0.999)) * weight * 0.5;
        blurColor += texture(Sampler0, clamp(screenUV - diagOffset, 0.001, 0.999)) * weight * 0.5;
        blurColor += texture(Sampler0, clamp(screenUV + vec2(diagOffset.x, -diagOffset.y), 0.001, 0.999)) * weight * 0.5;
        blurColor += texture(Sampler0, clamp(screenUV + vec2(-diagOffset.x, diagOffset.y), 0.001, 0.999)) * weight * 0.5;
        
        totalWeight += weight * 6.0;  // 4 轴向 + 4 对角线 * 0.5
    }
    
    blurColor /= totalWeight;
    
    vec4 baseColor = vec4(mix(blurColor.rgb, _TintColor.rgb, _TintColor.a * 0.5), 1.0);
    

    if (EnableGradient != 0) {
        vec4 gradColor = computeGradient(uv);
        baseColor.rgb = mix(baseColor.rgb, gradColor.rgb, gradColor.a * 0.6);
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
        float innerAlpha = 1.0 - smoothstep(-aa, aa, innerDist);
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
    
    finalColor.a *= vertexColor.a;
    fragColor = finalColor * ColorModulator;
}
