//!HOOK MAIN
//!BIND HOOKED
//!DESC ExtremePlayer Night Eye-Comfort Warm D55 HDR Balance

vec4 hook() {
    vec4 color = HOOKED_texOff(0);
    vec3 rgb = max(color.rgb, vec3(0.0));
    float luma = dot(rgb, vec3(0.2126, 0.7152, 0.0722));

    // Gentle shadow lift so night scenes stay legible at low brightness
    float lift = (1.0 - smoothstep(0.0, 0.35, luma)) * 0.035;
    rgb += vec3(lift);

    // Subtle warm D55 shift reducing eye-straining high-energy blue
    vec3 warmBalance = vec3(1.04, 0.99, 0.87);
    rgb *= warmBalance;

    // Soft highlight knee to prevent eye glare in dark rooms
    rgb = rgb / (1.0 + rgb * 0.12) * 1.12;

    return vec4(clamp(rgb, 0.0, 1.0), color.a);
}
