
#version 150

in vec2 texCoord0;

uniform float Time;
uniform float ModuleWidth;
uniform float Aspect;
uniform vec4 Color;

out vec4 fragColor;

// --------------------------------------------------
// HASH
// --------------------------------------------------

float hash21(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

// --------------------------------------------------
// VALUE NOISE
// --------------------------------------------------

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);

    f = f * f * (3.0 - 2.0 * f);

    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));

    float x1 = mix(a, b, f.x);
    float x2 = mix(c, d, f.x);

    return mix(x1, x2, f.y);
}

// --------------------------------------------------
// FRACTAL BROWNIAN MOTION
// --------------------------------------------------

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;

    for (int i = 0; i < 5; i++) {
        value += valueNoise(p) * amplitude;

        p *= 2.0;
        amplitude *= 0.5;
    }

    return value;
}

// --------------------------------------------------
// STAR LAYER
// --------------------------------------------------

float starLayer(vec2 p, float scale, float density, float minSize, float maxSize, float seed) {
    vec2 gridPos = p * scale;
    vec2 cell = floor(gridPos);
    vec2 local = fract(gridPos) - 0.5;

    // Decide whether this cell contains a star.
    float present = step(density, hash21(cell + vec2(seed)));

    // Random position inside the cell.
    vec2 starPos = (vec2(
    hash21(cell + vec2(seed + 13.0, seed + 7.0)),
    hash21(cell + vec2(seed + 29.0, seed + 19.0))
    ) - 0.5) * 0.5;

    // Random star size.
    float sizeRandom = hash21(cell + vec2(seed + 37.0, seed + 43.0));
    float radius = mix(minSize, maxSize, sizeRandom);

    // Distance from the star center.
    float d = length(local - starPos);

    // Bright core.
    float core = 1.0 - smoothstep(radius * 0.65, radius, d);

    // Soft glow.
    float glowRadius = min(radius * 2.5, 0.10);
    float glow = exp(-(d * d) / (glowRadius * glowRadius * 2.0));

    // Independent twinkle speed and phase.
    float phase = hash21(cell + vec2(seed + 47.0, seed + 11.0)) * 6.2831853;
    float speed = mix(1.0, 3.0, hash21(cell + vec2(seed + 59.0)));

    float twinkle = 0.4 + 0.6 * (0.5 + 0.5 * sin(Time * speed + phase));

    return clamp((core + glow * 0.22) * present * twinkle, 0.0, 1.0);
}

// --------------------------------------------------
// MAIN
// --------------------------------------------------

void main() {
    vec2 uv = texCoord0;

    // Normalize incoming UV coordinates.
    vec2 normalizedUV = vec2(
    uv.x * 64.0 / Aspect,
    uv.y * 64.0 * Aspect
    );

    // Aspect-corrected coordinate system.
    vec2 pos = vec2(
    (normalizedUV.x - 0.5) * Aspect,
    normalizedUV.y - 0.5
    );

    // --------------------------------------------------
    // NEBULA
    // --------------------------------------------------

    vec2 nebulaP = pos * 3.0;
    float t = Time * 0.08;

    // Two independent distortion fields.
    vec2 q = vec2(
    fbm(nebulaP + vec2(t, -t * 0.25)),
    fbm(nebulaP + vec2(5.2, 1.3) + vec2(-t * 0.7, t * 0.4))
    );

    // Domain warping.
    vec2 warpedPos = nebulaP + (q - 0.5) * 2.0;

    // Final nebula noise.
    float nebulaNoise = fbm(warpedPos + vec2(-t * 0.12, t * 0.08));

    float nebula = smoothstep(0.38, 0.66, nebulaNoise);

    // Additional detail.
    float detail = fbm(warpedPos * 1.7 + vec2(2.4, -3.1));

    // Nebula color palette.
    vec3 purple = vec3(0.20, 0.025, 0.48);
    vec3 blue = vec3(0.025, 0.12, 0.55);
    vec3 cyan = vec3(0.015, 0.42, 0.65);

    float colorVariation = clamp(q.x * 0.7 + q.y * 0.3, 0.0, 1.0);

    vec3 nebulaColor = mix(purple, blue, colorVariation);
    nebulaColor = mix(
        nebulaColor,
        cyan,
        smoothstep(0.58, 0.78, detail) * 0.55
    );

    nebulaColor *= Color.rgb;

    float nebulaAlpha = nebula * (0.28 + 0.22 * detail) * Color.a;

    // --------------------------------------------------
    // STARS
    // --------------------------------------------------

    // Large stars drift in one direction.
    vec2 largeStarMotion = vec2(Time * 0.018, Time * 0.006);

    // Small stars drift in another direction.
    vec2 smallStarMotion = vec2(-Time * 0.012, Time * 0.009);

    float largeStars = starLayer(
        pos - largeStarMotion,
        10.0 * (ModuleWidth), 0.72, 0.06, 0.13, 11.0
    );

    float smallStars = starLayer(
        pos - smallStarMotion,
        18.0 * (ModuleWidth), 0.82, 0.025, 0.055, 73.0
    );

    float stars = clamp(largeStars + smallStars * 0.65, 0.0, 1.0);

    float starAlpha = stars * 0.7 * Color.a;

    // --------------------------------------------------
    // COMPOSITING
    // --------------------------------------------------

    // Stars over the nebula.
    float alpha = starAlpha + nebulaAlpha * (1.0 - starAlpha);

    vec3 combinedColor =
    vec3(1.0) * starAlpha +
    nebulaColor * nebulaAlpha * (1.0 - starAlpha);

    vec3 finalColor = combinedColor / max(alpha, 0.0001);

    fragColor = vec4(finalColor, alpha);
}
