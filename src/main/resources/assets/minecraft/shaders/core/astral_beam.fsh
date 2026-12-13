
#version 150

in vec2 texCoord0;

uniform float Time;

out vec4 fragColor;

const float PI = 3.14159265359;
const float TAU = 6.28318530718;

// --------------------------------------------------
// Noise
// --------------------------------------------------

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise21(vec2 p) {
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
// Electric filaments
// --------------------------------------------------

float filament(
    float around,
    float along,
    float time,
    float turns,
    float frequency,
    float speed
) {

    float phase =
    around * TAU * turns
    - along * TAU * frequency
    - time * speed;

    phase += sin(
        along * 9.0
        - time * 5.0
        + around * 12.0
    ) * 0.6;

    return pow(
        max(cos(phase), 0.0),
        42.0
    );
}

// --------------------------------------------------
// Main
// --------------------------------------------------

void main() {

    float u = texCoord0.x;
    float packedV = texCoord0.y;

    float layer = floor(packedV / 8.0);

    float tintId = floor(
        mod(packedV, 8.0) / 4.0
    );

    float around = fract(packedV);
    float along = u / 8.0;

    vec3 cyan = vec3(0.015, 0.65, 1.0);
    vec3 magenta = vec3(1.0, 0.035, 0.65);

    vec3 beamColor = mix(cyan, magenta, tintId);

    vec3 whiteHot = vec3(0.85, 0.97, 1.0);
    vec3 gold = vec3(1.0, 0.48, 0.16);

    // --------------------------------------------------
    // Fast energy flow
    // --------------------------------------------------

    float flowPhase =
    along * TAU * 18.0
    - Time * 55.0
    + sin(around * TAU * 4.0 - Time * 20.0) * 1.5;

    float flow = 0.5 + 0.5 * sin(flowPhase);

    float secondaryFlow = 0.5 + 0.5 * sin(
        along * TAU * 11.0
        - Time * 38.0
        + around * TAU * 5.0
    );

    // --------------------------------------------------
    // Turbulence
    // --------------------------------------------------

    float turbulence = noise21(
        vec2(
        along * 23.0 - Time * 13.0,
        around * 18.0 + Time * 7.0
        )
    );

    float turbulence2 = noise21(
        vec2(
        along * 41.0 - Time * 21.0,
        around * 32.0 - Time * 11.0
        )
    );

    // --------------------------------------------------
    // Surface filaments
    // --------------------------------------------------

    float filamentA = filament(
        around, along, Time,
        4.0, 1.8, 29.0
    );

    float filamentB = filament(
        around, along, Time,
        3.0, -2.1, -25.0
    );

    float filamentC = filament(
        around, along, Time,
        7.0, 3.4, 38.0
    );

    float electricEnergy =
    filamentA * 0.8
    + filamentB * 0.65
    + filamentC * 0.45;

    // --------------------------------------------------
    // Sparks
    // --------------------------------------------------

    vec2 sparkGrid = vec2(
    along * 48.0,
    around * 26.0
    );

    vec2 sparkCell = floor(sparkGrid);
    vec2 sparkLocal = fract(sparkGrid);

    float seed = hash21(sparkCell);

    vec2 sparkPosition = vec2(
    hash21(sparkCell + 3.1),
    hash21(sparkCell + 8.7)
    );

    float sparkDistance = length(
        (sparkLocal - sparkPosition)
        * vec2(0.65, 1.3)
    );

    float sparkShape = 1.0 - smoothstep(
        0.015,
        0.10,
        sparkDistance
    );

    float sparkPulse = pow(
        max(
            0.0,
            sin(Time * 31.0 + seed * TAU)
        ),
        10.0
    );

    float sparks =
    sparkShape
    * sparkPulse
    * step(0.94, seed);

    // --------------------------------------------------
    // End falloff
    // --------------------------------------------------

    float endFade = smoothstep(
        0.0,
        0.012,
        min(along, 1.0 - along)
    );

    vec3 color;
    float alpha;

    // --------------------------------------------------
    // Layer 1: Outer aura
    // --------------------------------------------------

    if (layer < 0.5) {

        float pulse =
        0.75
        + 0.25 * sin(Time * 9.0 - along * 12.0);

        color = beamColor * pulse;

        color += gold * electricEnergy * 0.25;

        alpha = 0.025;

    }

    // --------------------------------------------------
    // Layer 2: Plasma shell
    // --------------------------------------------------

    else if (layer < 1.5) {

        float brightness =
        0.75
        + flow * 0.4
        + secondaryFlow * 0.2
        + turbulence * 0.3;

        color = beamColor * brightness;

        color += whiteHot * electricEnergy * 1.4;

        color += gold * max(filamentB, filamentC) * 0.8;

        color += whiteHot * sparks * 2.0;

        float streaks = pow(
            max(
                0.0,
                sin(along * TAU * 18.0 - Time * 38.0)
            ),
            12.0
        );

        color += whiteHot * streaks * 0.25;

        alpha = 0.42;

    }

    // --------------------------------------------------
    // Layer 3: Central core
    // --------------------------------------------------

    else if (layer < 2.5) {

        float corePulse =
        0.93
        + 0.07 * sin(Time * 19.0 - along * 22.0);

        color = whiteHot * (
        0.95
        + flow * 0.12
        );

        color += beamColor * 0.16;

        color *= corePulse;

        alpha = 1.0;

    }

    // --------------------------------------------------
    // Layer 4: Helical strands
    // --------------------------------------------------

    else {

        float strandFlow = 0.5 + 0.5 * sin(
            along * TAU * 8.0
            - Time * 40.0
            + around * TAU * 3.0
        );

        float strandFlicker = noise21(
            vec2(
            along * 60.0 - Time * 25.0,
            around * 20.0 + Time * 14.0
            )
        );

        color = mix(
            gold,
            whiteHot,
            strandFlow * 0.75 + strandFlicker * 0.25
        );

        color += beamColor * 0.55;

        alpha = 1.0;
    }

    // --------------------------------------------------
    // Final output
    // --------------------------------------------------

    color *= endFade;
    alpha *= endFade;

    fragColor = vec4(color, alpha);
}
