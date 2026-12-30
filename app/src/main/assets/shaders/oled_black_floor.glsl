//!HOOK MAIN
//!BIND HOOKED
//!DESC ExtremePlayer OLED Pure Infinite Black Floor

vec4 hook() {
    vec4 color = HOOKED_texOff(0);
    vec3 rgb = max(color.rgb, vec3(0.0));
    float luma = dot(rgb, vec3(0.2126, 0.7152, 0.0722));

    // Anchor raised letterbox/fog blacks below ~3.5% toward true OLED zero while lifting midtones cleanly
    float toe = smoothstep(0.015, 0.16, luma);
    vec3 anchored = mix(rgb * 0.35, rgb, toe);

    // Gentle S-curve midtone depth
    vec3 curved = mix(anchored, anchored * anchored * (3.0 - 2.0 * anchored), 0.14);

    return vec4(clamp(curved, 0.0, 1.0), color.a);
}
