// 首頁背景：緩慢流動的水晶切面。不支援 WebGL 時，會看到 app.css 的靜態漸層
const canvas = document.getElementById('crystal')
const gl = canvas.getContext('webgl', { antialias: false, powerPreference: 'low-power' })

const VERTEX = 'attribute vec2 p; void main() { gl_Position = vec4(p, 0., 1.); }'
const FRAGMENT = `
precision highp float;
uniform vec2 size;
uniform float time;

vec2 hash(vec2 p) {
  return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

// 一層切面：xy 是這個切面的編號，z 是平面受光的明暗，w 是到稜線的距離
vec4 facets(vec2 p) {
  vec2 cell = floor(p), f = fract(p), id = vec2(0.), toCenter = vec2(0.);
  float near = 9., second = 9.;
  for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
    vec2 g = vec2(float(x), float(y));
    vec2 seed = hash(cell + g);
    vec2 r = g + .5 + .45 * sin(time * .14 + 6.283 * seed) - f;
    float d = dot(r, r);
    if (d < near) { second = near; near = d; id = seed; toCenter = r; }
    else if (d < second) second = d;
  }
  vec2 tilt = vec2(cos(id.x * 6.283), sin(id.x * 6.283));
  return vec4(id, dot(toCenter, tilt), sqrt(second) - sqrt(near));
}

void main() {
  vec2 uv = gl_FragCoord.xy / min(size.x, size.y);
  // 先扭曲座標再切面，切面才會像液體一樣流動
  vec2 p = uv + vec2(time * .018, -time * .012);
  p += .10 * vec2(sin(uv.y * 3.4 + time * .20), cos(uv.x * 2.9 - time * .16));

  vec4 big = facets(p * 2.4);
  // 小切面跟著大切面錯位，像隔著水晶看到背面的折射
  vec4 small = facets(p * 5.2 + big.xy * 1.7 + big.z);

  float phase = dot(uv, vec2(.55, .4)) + big.x * .30 + big.z * .55 + small.x * .16 + time * .04;
  vec3 hue = .5 + .5 * cos(6.283 * (phase + vec3(.0, .38, .16)));
  vec3 color = vec3(.80, .73, .86) + hue * vec3(.19, .20, .13);
  color += .16 * big.z + .10 * small.z + .05 * (small.y - .5);
  color += .30 * smoothstep(.022, .0, big.w) + .10 * smoothstep(.03, .0, small.w);
  // 偶爾有一兩面剛好轉到反光的角度
  color += .28 * pow(max(0., sin(time * .45 + small.y * 40.)), 24.);
  gl_FragColor = vec4(clamp(color, .66, 1.), 1.);
}`

const start = () => {
  const program = gl.createProgram()
  for (const [type, source] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]]) {
    const shader = gl.createShader(type)
    gl.shaderSource(shader, source)
    gl.compileShader(shader)
    gl.attachShader(program, shader)
  }
  gl.linkProgram(program)
  if (!gl.getProgramParameter(program, gl.LINK_STATUS)) {
    console.error('水晶背景無法啟動', gl.getProgramInfoLog(program))
    return
  }
  gl.useProgram(program)
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer())
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW)
  const corner = gl.getAttribLocation(program, 'p')
  gl.enableVertexAttribArray(corner)
  gl.vertexAttribPointer(corner, 2, gl.FLOAT, false, 0, 0)
  const size = gl.getUniformLocation(program, 'size')
  const time = gl.getUniformLocation(program, 'time')

  const draw = ms => {
    gl.uniform2f(size, canvas.width, canvas.height)
    gl.uniform1f(time, ms / 1000 + 20)
    gl.drawArrays(gl.TRIANGLES, 0, 3)
  }
  const still = matchMedia('(prefers-reduced-motion: reduce)')
  const resize = () => {
    canvas.width = innerWidth
    canvas.height = innerHeight
    gl.viewport(0, 0, canvas.width, canvas.height)
    draw(performance.now())
  }
  let last = 0
  const loop = ms => {
    if (still.matches || gl.isContextLost()) return
    requestAnimationFrame(loop)
    // 流動很慢，30fps 就夠順，手機也比較省電
    if (ms - last < 32) return
    last = ms
    draw(ms)
  }
  addEventListener('resize', resize)
  still.addEventListener('change', () => requestAnimationFrame(loop))
  resize()
  requestAnimationFrame(loop)
}

// 顯示卡重置後畫面不會回來，移除畫布就會露出靜態漸層
canvas.addEventListener('webglcontextlost', () => canvas.remove())

if (gl) start()
