"use client";

import { useEffect, useRef } from "react";

/**
 * 3D tilt following the cursor. Writes the card's `transform` itself at most once per frame: no CSS
 * variable (a variable on the card would restyle everything inside it), no React re-render.
 * The glare is a <FxLayers tone="glare"> moved by the shared hover engine (give the card `data-fx`).
 * Disabled on touch screens and with "reduce motion". Use with the `.tilt` class.
 */
export function useTilt<T extends HTMLElement>(max = 7) {
  const ref = useRef<T>(null);

  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches || window.matchMedia("(hover: none)").matches) return;

    let frame = 0;
    let px = 0.5;
    let py = 0.5;
    let rect: DOMRect | null = null;
    let active = false;

    const paint = () => {
      frame = 0;
      el.style.transform = active
        ? `perspective(900px) rotateX(${((0.5 - py) * max).toFixed(2)}deg) rotateY(${((px - 0.5) * max).toFixed(2)}deg)`
        : "";
    };
    const enter = () => {
      rect = el.getBoundingClientRect();
      active = true;
      el.dataset.tilting = "true";
    };
    const move = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      if (!rect) rect = el.getBoundingClientRect();
      px = (e.clientX - rect.left) / rect.width;
      py = (e.clientY - rect.top) / rect.height;
      if (!frame) frame = requestAnimationFrame(paint);
    };
    const leave = () => {
      rect = null;
      active = false;
      el.dataset.tilting = "false";
      if (!frame) frame = requestAnimationFrame(paint);
    };
    const onScroll = () => {
      rect = null;
    };

    el.addEventListener("pointerenter", enter);
    el.addEventListener("pointermove", move, { passive: true });
    el.addEventListener("pointerleave", leave);
    window.addEventListener("scroll", onScroll, { passive: true, capture: true });
    return () => {
      cancelAnimationFrame(frame);
      el.removeEventListener("pointerenter", enter);
      el.removeEventListener("pointermove", move);
      el.removeEventListener("pointerleave", leave);
      window.removeEventListener("scroll", onScroll, { capture: true });
    };
  }, [max]);

  return ref;
}
