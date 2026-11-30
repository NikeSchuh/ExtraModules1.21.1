
#version 150

in vec2 texCoord0;

uniform float Time;
uniform float Aspect;
uniform vec4 ShieldColor;

out vec4 fragColor;

// --------------------------------------------------
// Hash-based value noise
// --------------------------------------------------

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);

    f = f * f * (3.0 - 2.0 * f);

    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));

    return mix(
        mix(a, b, f.x),
        mix(c, d, f.x),
        f.y
    );
}

// --------------------------------------------------
// Fractal Brownian Motion
// --------------------------------------------------

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;

    const mat2 rotation = mat2(
    0.80, 0.60,
    -0.60, 0.80
    );

    for (int i = 0; i < 5; i++) {
        value += amplitude * noise(p);

        p = rotation * p * 2.03;
        amplitude *= 0.5;
    }

    return value;
}

// --------------------------------------------------
// Domain warping
// --------------------------------------------------

float plasmaField(vec2 p) {

    float t = Time;

    // First distortion layer
    vec2 warp1 = vec2(
    fbm(p + vec2(t * 0.12, -t * 0.08)),
    fbm(p + vec2(8.3, 2.7) + vec2(-t * 0.09, t * 0.13))
    );

    vec2 q = p + (warp1 - 0.5) * 2.8;

    // Second distortion layer
    vec2 warp2 = vec2(
    fbm(q * 1.6 + vec2(3.2, -t * 0.11)),
    fbm(q * 1.6 + vec2(-5.7, t * 0.14))
    );

    vec2 r = q + (warp2 - 0.5) * 1.6;

    // Final turbulent field
    float f = fbm(
        r * 1.8 + vec2(t * 0.08, -t * 0.06)
    );

    return f;
}

// --------------------------------------------------
// Main
// --------------------------------------------------

void main() {

    vec2 uv = texCoord0;

    // ----------------------------------------------
    // Aspect-corrected coordinates
    // ----------------------------------------------

    vec2 p = vec2(
    uv.x * Aspect,
    uv.y
    );

    p *= 0.15;

    // ----------------------------------------------
    // Main plasma field
    // ----------------------------------------------

    float field = plasmaField(p);

    // Additional detail layer
    float detail = plasmaField(
        p * 2.4 + vec2(12.5, -7.3)
    );

    // Fine detail
    float fine = plasmaField(
        p * 4.5 + vec2(-8.2, 17.4)
    );

    // ----------------------------------------------
    // Energy ridges
    // ----------------------------------------------

    float ridge = 1.0 - abs(field * 2.0 - 1.0);

    float detailRidge =
    1.0 - abs(detail * 2.0 - 1.0);

    float fineRidge =
    1.0 - abs(fine * 2.0 - 1.0);

    float veins = pow(ridge, 5.0);
    float details = pow(detailRidge, 7.0);
    float fineVeins = pow(fineRidge, 11.0);

    // ----------------------------------------------
    // Mist and density
    // ----------------------------------------------

    float clouds = smoothstep(
        0.12,
        0.75,
        field
    );

    float turbulence = smoothstep(
        0.2,
        0.8,
        detail
    );

    float density = mix(
        clouds,
        turbulence,
        0.4
    );

    // ----------------------------------------------
    // Surface lighting
    // ----------------------------------------------

    // Use the field as a pseudo-height map.
    // Screen derivatives give us an approximate normal.
    vec3 normal = normalize(vec3(
                            -dFdx(field) * 12.0,
                            -dFdy(field) * 12.0,
                            0.8
                            ));

    vec3 lightDirection = normalize(
        vec3(-0.35, 0.45, 0.82)
    );

    float diffuse = max(
        dot(normal, lightDirection),
        0.0
    );

    float specular = pow(
        max(dot(normal, normalize(vec3(-0.2, 0.3, 1.0))), 0.0),
        8.0
    );

    // ----------------------------------------------
    // Color composition
    // ----------------------------------------------

    float brightness =
    0.18
    + density * 0.55
    + veins * 0.65
    + details * 0.30
    + fineVeins * 0.20;

    brightness *= 0.75 + diffuse * 0.45;
    brightness += specular * 0.12;

    // Preserve the selected uniform color.
    vec3 color = ShieldColor.rgb * brightness;

    color = clamp(color, 0.0, 1.0);

    // ----------------------------------------------
    // Opacity
    // ----------------------------------------------

    // Permanent base tint, even in dark regions.
    float alpha =
    0.38
    + density * 0.24
    + veins * 0.18
    + details * 0.10
    + fineVeins * 0.08;

    alpha = clamp(alpha, 0.35, 0.95);
    alpha *= ShieldColor.a;

    fragColor = vec4(color, alpha);
}
