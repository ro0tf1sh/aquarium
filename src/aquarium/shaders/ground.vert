layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec4 aCol; layout(location = 3) in vec2 aFree;
out vec3 vPos, vNor; out vec3 vLit;
void main() { vPos = aPos; vNor = aNor; vLit = vec3(aCol.a, aFree); gl_Position = uView * vec4(aPos, 1); }
