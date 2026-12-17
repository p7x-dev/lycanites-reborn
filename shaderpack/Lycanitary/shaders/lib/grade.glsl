uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform ivec2 eyeBrightness;
uniform float viewWidth;
uniform float viewHeight;
uniform float frameTimeCounter;
varying vec2 lyca_uv;

float lycaLinearDepth(float depth) {
    const float nearPlane = 0.05;
    const float farPlane = 1000.0;
    float z = depth * 2.0 - 1.0;
    return (2.0 * nearPlane * farPlane) /
        (farPlane + nearPlane - z * (farPlane - nearPlane));
}

vec3 lycaBloom(vec2 uv) {
    vec2 pixel = 1.0 / vec2(max(viewWidth, 1.0), max(viewHeight, 1.0));
    vec3 glow = vec3(0.0);
    vec2 stepSize = pixel * 1.5;
    glow += max(texture2D(colortex0, uv + vec2(stepSize.x, 0.0)).rgb - 0.82, 0.0);
    glow += max(texture2D(colortex0, uv - vec2(stepSize.x, 0.0)).rgb - 0.82, 0.0);
    glow += max(texture2D(colortex0, uv + vec2(0.0, stepSize.y)).rgb - 0.82, 0.0);
    glow += max(texture2D(colortex0, uv - vec2(0.0, stepSize.y)).rgb - 0.82, 0.0);
    return glow * 0.25;
}

void main() {
    vec3 color = texture2D(colortex0, lyca_uv).rgb;

    float eyeLight = float(max(eyeBrightness.x, eyeBrightness.y)) / 240.0;
    float cave = 1.0 - smoothstep(0.04, 0.44, eyeLight);
    float depth = texture2D(depthtex0, lyca_uv).r;
    float distanceFog = smoothstep(55.0, 210.0, lycaLinearDepth(depth));

    color *= 1.0 - cave * CAVE_DARKNESS;
    color = mix(color, color * vec3(0.74, 0.84, 1.05), cave * 0.18);

#ifdef LYCA_END
    float luminance = dot(color, vec3(0.2126, 0.7152, 0.0722));
    vec3 cold = mix(color, vec3(luminance) * vec3(0.72, 0.78, 1.08), 0.32);
    color = mix(cold, vec3(0.12, 0.16, 0.24), distanceFog * 0.30);
    color *= 1.0 - END_DARKNESS;
#endif

#ifdef LYCA_NETHER
    color = mix(color, color * vec3(1.10, 0.83, 0.66), NETHER_DUSK);
#endif

#ifdef LYCA_KRAKEN
    float pulse = 0.5 + 0.5 * sin(frameTimeCounter * 1.35);
    color = mix(color, color * vec3(1.16, 0.68, 0.64), KRAKEN_DREAD * 0.55);
    color *= 1.0 - KRAKEN_DREAD * (0.08 + 0.06 * pulse);
#endif

    color += lycaBloom(lyca_uv) * SOFT_BLOOM;
    color = max(color, vec3(0.0));
    gl_FragColor = vec4(color, 1.0);
}
