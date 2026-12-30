//!HOOK MAIN
//!BIND HOOKED
//!DESC ExtremePlayer HDR Wide-Gamut Perceptual Vibrance (Skin-Tone Safe)

vec4 hook() {
    vec4 color = HOOKED_texOff(0);
    vec3 rgb = clamp(color.rgb, 0.0, 1.0);

    float maxC = max(rgb.r, max(rgb.g, rgb.b));
    float minC = min(rgb.r, min(rgb.g, rgb.b));
    float sat = maxC - minC;
    float luma = dot(rgb, vec3(0.2126, 0.7152, 0.0722));

    // Skin-tone protection mask (warm red>green>blue low-moderate saturation band)
    float isSkin = smoothstep(0.02, 0.14, rgb.r - rgb.g) *
                   smoothstep(0.0, 0.10, rgb.g - rgb.b) *
                   (1.0 - smoothstep(0.35, 0.65, sat));

    // Boost less-saturated colors into perceived P3/BT.2020 richness without clipping neon
    float vibranceAmount = mix(0.28, 0.06, isSkin) * (1.0 - sat * 0.65);
    vec3 outRgb = mix(vec3(luma), rgb, 1.0 + vibranceAmount);

    return vec4(clamp(outRgb, 0.0, 1.0), color.a);
}
