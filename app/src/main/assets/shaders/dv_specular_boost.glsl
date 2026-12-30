//!HOOK MAIN
//!BIND HOOKED
//!DESC ExtremePlayer SDR-to-Dolby-Vision Specular Highlight & Local Contrast Expansion

vec4 hook() {
    vec4 color = HOOKED_texOff(0);
    vec3 rgb = max(color.rgb, vec3(0.0));

    // Perceptual luminance (Rec.709/BT.2020 balanced)
    float luma = dot(rgb, vec3(0.2126, 0.7152, 0.0722));

    // Local neighborhood mean for gentle micro-contrast expansion
    vec2 stepPx = HOOKED_pt * 2.0;
    vec3 n1 = HOOKED_tex(HOOKED_pos + vec2(stepPx.x, 0.0)).rgb;
    vec3 n2 = HOOKED_tex(HOOKED_pos - vec2(stepPx.x, 0.0)).rgb;
    vec3 n3 = HOOKED_tex(HOOKED_pos + vec2(0.0, stepPx.y)).rgb;
    vec3 n4 = HOOKED_tex(HOOKED_pos - vec2(0.0, stepPx.y)).rgb;
    float localLuma = dot((n1 + n2 + n3 + n4) * 0.25, vec3(0.2126, 0.7152, 0.0722));

    // Specular highlight boost above 0.55 luma with smooth shoulder roll-off
    float hiMask = smoothstep(0.45, 0.96, luma);
    float boost = 1.0 + hiMask * 0.26;

    // Gentle deep OLED shadow anchor below 0.14 luma without crushing details
    float shMask = 1.0 - smoothstep(0.0, 0.18, luma);
    float shadowAnchor = mix(1.0, 0.84, shMask);

    // Local clarity detail delta
    float detail = (luma - localLuma) * 0.32;

    vec3 outRgb = rgb * boost * shadowAnchor + vec3(detail * 0.75);

    // Subtle filmic saturation preservation on expanded highlights
    float newLuma = dot(outRgb, vec3(0.2126, 0.7152, 0.0722));
    outRgb = mix(vec3(newLuma), outRgb, 1.0 + hiMask * 0.12);

    return vec4(clamp(outRgb, 0.0, 1.0), color.a);
}
