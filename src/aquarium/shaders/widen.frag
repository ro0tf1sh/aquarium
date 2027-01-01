in vec2 vAt; out vec4 oCol; uniform sampler2D uFrom; uniform vec2 uPoint; uniform float uGain;
vec3 take(vec2 o) { return texture(uFrom, vAt + o * uPoint).rgb; }
void main() { oCol = vec4((take(vec2(0)) * 4.0 + (take(vec2(-1, 0)) + take(vec2(1, 0)) + take(vec2(0, -1)) + take(vec2(0, 1))) * 2.0 + take(vec2(-1, -1)) + take(vec2(1, -1)) + take(vec2(-1, 1)) + take(vec2(1, 1))) / 16.0 * uGain, 1); }
