// Bubbles (kind 0) and crumbs of food (1).
in vec2 vAt; in vec3 vPos; flat in vec4 vTint; out vec4 oCol;
void main() {
    float d = dot(vAt, vAt); if (d > 1.0) discard; vec3 t = exp(-uFade.rgb * length(uEye.xyz - vPos));
    if (vTint.a < 0.5) {
        // a ball of air: a mirror at its rim, clear in the middle, the bright sky on top and its echo below
        vec3 n = vec3(vAt, sqrt(1.0 - d)), w = uRight.xyz * n.x + uUp.xyz * n.y - uAhead.xyz * n.z, v = normalize(uEye.xyz - vPos); float f = pow(1.0 - n.z, 2.0); vec3 c = waterCol(reflect(-v, w)) * (0.25 + 1.5 * f);
        c += (sunAt(vPos) * 0.7 + uHigh.rgb) * (smoothstep(0.30, 0.10, length(vAt - vec2(0.28, 0.45))) + 0.45 * smoothstep(0.25, 0.1, length(vAt - vec2(-0.3, -0.55)))) * net(vPos) + lamps(vPos, w) * 0.4; float a = 0.10 + 0.75 * f; oCol = vec4(c * t * max(a, 0.5) , a * 0.7);
    } else { vec3 n = vec3(vAt, sqrt(1.0 - d)); oCol = vec4(throughWater(vTint.rgb * lightOn(vPos, normalize(uRight.xyz * n.x + uUp.xyz * n.y - uAhead.xyz * n.z), 1.0, 1.0), vPos), 1); }
}
