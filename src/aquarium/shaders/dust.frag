in vec2 vAt; in vec3 vCol; out vec4 oCol;
void main() { float d = dot(vAt, vAt); oCol = vec4(vCol * max(1.0 - d, 0.0) * 1.6, 0); }
