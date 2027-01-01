in vec2 vAt; out vec4 oCol; uniform sampler2D uFrom; uniform vec2 uPoint; uniform float uFirst;
vec3 take(vec2 o) { vec3 c = texture(uFrom, vAt + o * uPoint).rgb; return uFirst > 0.5 ? c / (1.0 + max(c.r, max(c.g, c.b)) * 0.25) : c; }
void main() {
    vec3 c = take(vec2(0)) * 0.25 + (take(vec2(-1, -1)) + take(vec2(1, -1)) + take(vec2(-1, 1)) + take(vec2(1, 1))) * 0.125
           + (take(vec2(-2, 0)) + take(vec2(2, 0)) + take(vec2(0, -2)) + take(vec2(0, 2))) * 0.0625;
    oCol = vec4(c, 1);
}
