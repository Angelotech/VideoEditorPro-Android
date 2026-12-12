#version 300 es
precision highp float;

in vec2 vTexCoord;
out vec4 fragColor;

uniform sampler2D uTextureFrom;
uniform sampler2D uTextureTo;
uniform float uProgress;
uniform int uTransitionType;

const float PI = 3.14159265359;

float rand(vec2 co) {
    return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec2 uv = vTexCoord;
    vec4 colorA = texture(uTextureFrom, uv);
    vec4 colorB = texture(uTextureTo, uv);
    float p = clamp(uProgress, 0.0, 1.0);

    if (uTransitionType == 0) {
        fragColor = mix(colorA, colorB, p);
    }
    else if (uTransitionType == 1) {
        vec4 black = vec4(0.0, 0.0, 0.0, 1.0);
        if (p < 0.5) {
            fragColor = mix(colorA, black, p * 2.0);
        } else {
            fragColor = mix(black, colorB, (p - 0.5) * 2.0);
        }
    }
    else if (uTransitionType == 2) {
        vec4 white = vec4(1.0, 1.0, 1.0, 1.0);
        if (p < 0.5) {
            fragColor = mix(colorA, white, p * 2.0);
        } else {
            fragColor = mix(white, colorB, (p - 0.5) * 2.0);
        }
    }
    else if (uTransitionType == 3) {
        fragColor = clamp(colorA * (1.0 - p) + colorB * p + (colorA * colorB * sin(p * PI)), 0.0, 1.0);
    }
    else if (uTransitionType == 4) {
        float lum = dot(colorB.rgb, vec3(0.299, 0.587, 0.114));
        float mask = smoothstep(1.0 - p - 0.1, 1.0 - p + 0.1, lum);
        fragColor = mix(colorA, colorB, mask);
    }
    else if (uTransitionType == 5) {
        vec2 uvA = uv + vec2(p, 0.0);
        vec2 uvB = uv + vec2(p - 1.0, 0.0);
        fragColor = (uvA.x <= 1.0) ? texture(uTextureFrom, uvA) : texture(uTextureTo, uvB);
    }
    else if (uTransitionType == 6) {
        if (uv.x > (1.0 - p)) {
            fragColor = texture(uTextureTo, uv - vec2(1.0 - p, 0.0));
        } else {
            fragColor = colorA;
        }
    }
    else if (uTransitionType == 7) {
        float dist = abs(uv.x - 0.5);
        fragColor = (dist < p * 0.5) ? colorB : colorA;
    }
    else if (uTransitionType == 8) {
        float edge = smoothstep(p - 0.05, p + 0.05, uv.x);
        fragColor = mix(colorB, colorA, edge);
    }
    else if (uTransitionType == 9) {
        float dist = distance(uv, vec2(0.5));
        float radius = p * 0.75;
        float mask = smoothstep(radius - 0.02, radius + 0.02, dist);
        fragColor = mix(colorB, colorA, mask);
    }
    else if (uTransitionType == 10) {
        float zoomA = 1.0 - (p * 0.4);
        float zoomB = 1.4 - (p * 0.4);
        vec2 uvA = (uv - 0.5) * zoomA + 0.5;
        vec2 uvB = (uv - 0.5) * zoomB + 0.5;
        fragColor = mix(texture(uTextureFrom, uvA), texture(uTextureTo, uvB), p);
    }
    else if (uTransitionType == 11) {
        float strength = sin(p * PI) * 0.04;
        vec4 blurA = vec4(0.0);
        vec4 blurB = vec4(0.0);
        for (int i = -4; i <= 4; i++) {
            float offset = float(i) * strength;
            blurA += texture(uTextureFrom, clamp(uv + vec2(offset, 0.0), 0.0, 1.0));
            blurB += texture(uTextureTo, clamp(uv + vec2(offset, 0.0), 0.0, 1.0));
        }
        fragColor = mix(blurA / 9.0, blurB / 9.0, p);
    }
    else if (uTransitionType == 12) {
        float intensity = sin(p * PI);
        float slice = floor(uv.y * 20.0);
        float shift = (rand(vec2(slice, p)) - 0.5) * 0.15 * intensity;
        vec2 glitchUv = vec2(fract(uv.x + shift), uv.y);
        vec4 base = mix(texture(uTextureFrom, glitchUv), texture(uTextureTo, glitchUv), p);
        float r = mix(texture(uTextureFrom, glitchUv + vec2(0.02 * intensity, 0.0)).r,
                      texture(uTextureTo, glitchUv + vec2(0.02 * intensity, 0.0)).r, p);
        fragColor = vec4(r, base.g, base.b, 1.0);
    }
    else if (uTransitionType == 13) {
        float flash = exp(-pow((p - 0.5) * 5.0, 2.0)) * 1.5;
        vec4 mixed = mix(colorA, colorB, smoothstep(0.35, 0.65, p));
        fragColor = clamp(mixed + vec4(flash), 0.0, 1.0);
    }
    else if (uTransitionType == 14) {
        float angle = sin(p * PI) * PI;
        vec2 centered = uv - 0.5;
        float s = sin(angle);
        float c = cos(angle);
        vec2 rotated = vec2(centered.x * c - centered.y * s, centered.x * s + centered.y * c) + 0.5;
        vec2 safeUv = clamp(rotated, 0.0, 1.0);
        fragColor = mix(texture(uTextureFrom, safeUv), texture(uTextureTo, safeUv), p);
    }
    else {
        fragColor = mix(colorA, colorB, p);
    }
}
