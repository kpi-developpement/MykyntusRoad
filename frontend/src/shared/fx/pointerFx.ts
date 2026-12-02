/**
 * Hover engine of the whole application: ONE passive pointermove listener for every card.
 *
 * An element marked `data-fx` gets a light that follows the cursor (inside the card and along its edge).
 * Its light layers (`[data-fx-layer] > [data-fx-glow]`, see <FxLayers>) are painted once, then only MOVED
 * with `transform`: the GPU composites them, the card is never restyled nor repainted while the mouse moves
 * (writing CSS variables on the card would restyle every element inside it at each frame).
 *
 * Mouse only (touch screens get the plain hover styles), disabled with "reduce motion".
 */

let installed = false;

export function installPointerFx(): void {
  if (installed || typeof window === "undefined") return;
  installed = true;
  if (window.matchMedia("(hover: none)").matches || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

  let host: HTMLElement | null = null;
  let rect: DOMRect | null = null;
  let glows: HTMLElement[] = [];
  let x = 0;
  let y = 0;
  let frame = 0;

  const paint = () => {
    frame = 0;
    const t = `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0)`;
    for (const g of glows) g.style.transform = t;
  };

  const onMove = (e: PointerEvent) => {
    if (e.pointerType !== "mouse") return;
    const target = e.target as Element | null;
    const next = (target && typeof target.closest === "function" ? target.closest("[data-fx]") : null) as HTMLElement | null;
    if (next !== host) {
      host = next;
      rect = null;
      glows = host ? Array.from(host.querySelectorAll<HTMLElement>(":scope > [data-fx-layer] > [data-fx-glow]")) : [];
    }
    if (!host || glows.length === 0) return;
    // the box is read once per card (and again after a scroll), never at each move
    if (!rect) rect = host.getBoundingClientRect();
    x = e.clientX - rect.left;
    y = e.clientY - rect.top;
    if (!frame) frame = requestAnimationFrame(paint);
  };

  window.addEventListener("pointermove", onMove, { passive: true });
  window.addEventListener(
    "scroll",
    () => {
      rect = null;
    },
    { passive: true, capture: true },
  );
  window.addEventListener("resize", () => {
    rect = null;
  });
}
