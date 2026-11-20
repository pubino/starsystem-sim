const canvas = document.querySelector("canvas");
const context = canvas?.getContext("2d", { alpha: false });
const iteration = document.querySelector("#iteration");
const time = document.querySelector("#time");
const count = document.querySelector("#dust-count");
const dust = /** @type {HTMLInputElement} */ (document.querySelector("#dust"));
const trails = /** @type {HTMLInputElement} */ (document.querySelector("#trails"));
const numbers = new Intl.NumberFormat("en", { maximumFractionDigits: 7 });
let halfWidth = 11;
let clear = true;
/** @type {ImageData | undefined} */
let buffer;
/** @type {import("./protocol").Frame | undefined} */
let current;
/** @type {Uint8ClampedArray<ArrayBuffer> | undefined} */
let palette;

export function resetView() {
  palette = undefined;
  clear = true;
}

/** @param {number} bodies */
function makePalette(bodies) {
  const colors = new Uint8ClampedArray(bodies * 3);
  colors.set([255, 216, 97, 101, 184, 255, 134, 234, 227]);
  for (let i = 3; i < bodies; i++) {
    const hue = 6 * (i - 3) / bodies;
    const cross = 255 * (1 - Math.abs(hue % 2 - 1));
    const channels = [[255, cross, 0], [cross, 255, 0], [0, 255, cross],
      [0, cross, 255], [cross, 0, 255], [255, 0, cross]];
    colors.set(channels[Math.floor(hue)], i * 3);
  }
  return colors;
}

/** @param {import("./protocol").Frame} frame */
export function draw(frame) {
  current = frame;
  if (frame[0] === 0) resetView();
  if (iteration) iteration.textContent = numbers.format(frame[0]);
  if (time) time.textContent = numbers.format(frame[1]);
  if (count) count.textContent = numbers.format(frame[3]);
  render();
}

function render() {
  if (!current || !canvas || !context) return;
  const [, , angle, , packed, hidden] = current;
  const points = new Float64Array(packed.buffer, packed.byteOffset, packed.byteLength / 8);
  const size = canvas.width;
  const half = size / 2;
  const scale = half / halfWidth;
  const c = Math.cos(angle);
  const s = Math.sin(angle);
  buffer ??= context.createImageData(size, size);
  palette ??= makePalette(hidden.length);
  const pixels = buffer.data;
  if (clear || !trails.checked) pixels.fill(0);
  clear = false;
  const bodies = dust.checked ? hidden.length : 3;
  for (let i = bodies - 1; i >= 0; i--) {
    if (hidden[i]) continue;
    const x = points[i * 2];
    const y = points[i * 2 + 1];
    const px = Math.round(half + (c * x + s * y) * scale);
    const py = Math.round(half - (-s * x + c * y) * scale);
    if (px < 0 || px >= size || py < 0 || py >= size) continue;
    const offset = (px + py * size) * 4;
    pixels[offset] = palette[i * 3];
    pixels[offset + 1] = palette[i * 3 + 1];
    pixels[offset + 2] = palette[i * 3 + 2];
    pixels[offset + 3] = 255;
  }
  context.putImageData(buffer, 0, 0);
  for (let i = 0; i < 3; i++) {
    if (hidden[i]) continue;
    const x = points[2 * i];
    const y = points[2 * i + 1];
    const px = half + (c * x + s * y) * scale;
    const py = half - (-s * x + c * y) * scale;
    context.fillStyle = `rgb(${palette[i * 3]} ${palette[i * 3 + 1]} ${palette[i * 3 + 2]})`;
    context.beginPath();
    context.arc(px, py, i === 0 ? 5 : 3.5, 0, 2 * Math.PI);
    context.fill();
  }
}

function redraw() {
  clear = true;
  render();
}

dust.addEventListener("change", redraw);
trails.addEventListener("change", redraw);
document.querySelector("#zoom-in")?.addEventListener("click", () => {
  halfWidth = Math.max(0.05, halfWidth / 2);
  redraw();
});
document.querySelector("#zoom-out")?.addEventListener("click", () => {
  halfWidth = Math.min(1e8, halfWidth * 2);
  redraw();
});
