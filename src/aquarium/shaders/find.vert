layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec4 aCol; layout(location = 3) in vec2 aFree;
uniform vec4 uAt; uniform mat3 uTurn;
out vec3 vPos, vNor, vCol; out vec2 vFree; flat out int vSide;
void main() { vPos = uAt.xyz + uTurn * aPos * uAt.w; vNor = uTurn * aNor; vCol = aCol.rgb; vFree = aFree; vSide = int(aCol.a + 0.5); gl_Position = uView * vec4(vPos, 1); }
