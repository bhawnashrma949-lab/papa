//!HOOK LUMA
//!BIND HOOKED
//!DESC ExtremePlayer 4K Super-Crisp Adaptive Luma Micro-Detail

vec4 hook() {
    float c = HOOKED_texOff(0).x;
    float n = HOOKED_texOff(vec2(0.0, -1.0)).x;
    float s = HOOKED_texOff(vec2(0.0,  1.0)).x;
    float e = HOOKED_texOff(vec2( 1.0, 0.0)).x;
    float w = HOOKED_texOff(vec2(-1.0, 0.0)).x;

    float minN = min(min(n, s), min(e, w));
    float maxN = max(max(n, s), max(e, w));
    float avg = (n + s + e + w) * 0.25;

    // CAS-inspired ringing-free adaptive sharpening weight
    float amp = clamp(min(minN, 1.0 - maxN) / max(maxN, 0.001), 0.0, 1.0);
    float amount = 0.55 * sqrt(amp);

    float sharpened = c + (c - avg) * amount;
    sharpened = clamp(sharpened, min(c, minN) - 0.02, max(c, maxN) + 0.02);

    return vec4(clamp(sharpened, 0.0, 1.0), 0.0, 0.0, 1.0);
}
