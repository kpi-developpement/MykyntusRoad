"use client";

import { useEffect, useRef } from "react";

/** Same rhythm as the original background grid. */
const CELL = 46;
/** Points per cell edge: enough to bend the lines smoothly around the cursor. */
const SUB = 4;
/** Radius (px) and depth of the dent the cursor makes in the grid. */
const RADIUS = 150;
const PUSH = 30;
const DEPTH = 0.45;
/** Max DPR rendered: faint 1px lines do not need more (fewer pixels to draw and composite). */
const MAX_DPR = 1.25;
/** Brightness levels of the dented lines: every segment of a level is stroked in one call. */
const LEVELS = 8;
/** Content that hides the grid: under it the dent sleeps (no redraw while working in a card or the table). */
const COVERS = ".surface, .surface-pop, table, [data-fx], [data-grid-quiet], [role='dialog'], header, aside";

/**
 * The background grid as a 3D surface: the cursor presses into it like a finger on a stretched net.
 * Lines bend away from the cursor, sink (they get closer and fainter at the bottom of the dent) and
 * light up on the slopes, then spring back when the cursor leaves.
 * <p>
 * Performance: one canvas, drawn only while something moves (idle = 0 frame), DPR capped,
 * paused when the tab is hidden, disabled with "reduce motion" (static grid).
 */
export function InteractiveGrid() {
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    const ctx = canvas?.getContext("2d");
    if (!canvas || !ctx) return;
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    let width = 0;
    let height = 0;
    let rect = canvas.getBoundingClientRect();
    // target / current cursor (local px) and dent strength 0..1
    let tx = -9999;
    let ty = -9999;
    let cx = -9999;
    let cy = -9999;
    let targetAmp = 0;
    let amp = 0;
    // parallax offset: the grid drifts a little opposite to the cursor (depth)
    let px = 0;
    let py = 0;
    let frame = 0;

    const resize = () => {
      rect = canvas.getBoundingClientRect();
      const dpr = Math.min(window.devicePixelRatio || 1, MAX_DPR);
      width = rect.width;
      height = rect.height;
      canvas.width = Math.round(width * dpr);
      canvas.height = Math.round(height * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      request();
    };

    /** Displacement of a grid point: pushed away from the cursor, sinking toward it. */
    const project = (x: number, y: number): [number, number, number] => {
      const dx = x - cx;
      const dy = y - cy;
      const d2 = dx * dx + dy * dy;
      const f = amp * Math.exp(-d2 / (2 * RADIUS * RADIUS));
      if (f < 0.002) return [x, y, 0];
      const d = Math.sqrt(d2) || 1;
      // sideways push (lines flee the cursor) + perspective pull (deeper = closer to the centre)
      const push = (PUSH * f * Math.min(d, RADIUS)) / RADIUS;
      const sink = 1 - DEPTH * f;
      return [cx + (dx / d) * push + dx * sink, cy + (dy / d) * push + dy * sink, f];
    };

    /** Flat parts of every line + one path per brightness level inside the dent: a handful of strokes per frame. */
    let flat = new Path2D();
    let levels: Path2D[] = [];
    const line = (pts: [number, number][]) => {
      let prev = project(pts[0][0], pts[0][1]);
      for (let i = 1; i < pts.length; i++) {
        const cur = project(pts[i][0], pts[i][1]);
        const f = Math.max(prev[2], cur[2]);
        const path = f < 0.01 ? flat : levels[Math.min(LEVELS - 1, Math.floor(f * LEVELS))];
        path.moveTo(prev[0], prev[1]);
        path.lineTo(cur[0], cur[1]);
        prev = cur;
      }
    };
    /** Colour and width of a level (deeper = brighter, a little thicker). */
    const STYLES = Array.from({ length: LEVELS }, (_, i) => {
      const f = (i + 0.5) / LEVELS;
      return {
        color: `rgba(${Math.round(47 + 10 * f)},${Math.round(107 + 60 * f)},${Math.round(255 - 20 * f)},${(0.05 + 0.4 * f).toFixed(3)})`,
        width: 1 + f * 0.9,
      };
    });

    const draw = () => {
      frame = 0;
      // ease toward the target (spring-like, frame-rate independent enough at 60-144 Hz)
      cx += (tx - cx) * 0.22;
      cy += (ty - cy) * 0.22;
      amp += (targetAmp - amp) * 0.12;
      const ptx = targetAmp > 0 ? -(tx / Math.max(width, 1) - 0.5) * 10 : 0;
      const pty = targetAmp > 0 ? -(ty / Math.max(height, 1) - 0.5) * 10 : 0;
      px += (ptx - px) * 0.08;
      py += (pty - py) * 0.08;

      ctx.clearRect(0, 0, width, height);
      const step = CELL / SUB;
      const ox = (((px % CELL) + CELL) % CELL) - CELL;
      const oy = (((py % CELL) + CELL) % CELL) - CELL;
      const near = amp > 0.01;
      flat = new Path2D();
      levels = Array.from({ length: LEVELS }, () => new Path2D());

      for (let x = ox; x <= width + CELL; x += CELL) {
        // far from the cursor a straight line is enough (2 points)
        if (!near || Math.abs(x - cx) > RADIUS * 3) line([[x, oy], [x, height + CELL]]);
        else {
          const pts: [number, number][] = [];
          for (let y = oy; y <= height + CELL; y += step) pts.push([x, y]);
          line(pts);
        }
      }
      for (let y = oy; y <= height + CELL; y += CELL) {
        if (!near || Math.abs(y - cy) > RADIUS * 3) line([[ox, y], [width + CELL, y]]);
        else {
          const pts: [number, number][] = [];
          for (let x = ox; x <= width + CELL; x += step) pts.push([x, y]);
          line(pts);
        }
      }

      ctx.strokeStyle = "rgba(47,107,255,0.05)";
      ctx.lineWidth = 1;
      ctx.stroke(flat);
      if (near) {
        for (let i = 0; i < LEVELS; i++) {
          ctx.strokeStyle = STYLES[i].color;
          ctx.lineWidth = STYLES[i].width;
          ctx.stroke(levels[i]);
        }
      }

      // glowing nodes at the bottom of the dent (one fill per level)
      if (near) {
        const dots = Array.from({ length: LEVELS }, () => new Path2D());
        for (let x = ox; x <= width + CELL; x += CELL) {
          if (Math.abs(x - cx) > RADIUS * 1.6) continue;
          for (let y = oy; y <= height + CELL; y += CELL) {
            if (Math.abs(y - cy) > RADIUS * 1.6) continue;
            const [nx, ny, f] = project(x, y);
            if (f < 0.08) continue;
            const r = 1 + 1.6 * f;
            const dot = dots[Math.min(LEVELS - 1, Math.floor(f * LEVELS))];
            dot.moveTo(nx + r, ny);
            dot.arc(nx, ny, r, 0, Math.PI * 2);
          }
        }
        for (let i = 0; i < LEVELS; i++) {
          ctx.fillStyle = `rgba(47,107,255,${(0.55 * ((i + 0.5) / LEVELS)).toFixed(3)})`;
          ctx.fill(dots[i]);
        }
      }

      const moving =
        Math.abs(tx - cx) > 0.3 || Math.abs(ty - cy) > 0.3 || Math.abs(targetAmp - amp) > 0.003 || Math.abs(ptx - px) > 0.05 || Math.abs(pty - py) > 0.05;
      if (moving) request();
    };

    function request() {
      if (!frame && !document.hidden) frame = requestAnimationFrame(draw);
    }

    const onMove = (e: PointerEvent) => {
      if (e.pointerType !== "mouse") return;
      const x = e.clientX - rect.left;
      const y = e.clientY - rect.top;
      const target = e.target as Element | null;
      const covered = !!target && typeof target.closest === "function" && !!target.closest(COVERS);
      const inside = !covered && x >= 0 && y >= 0 && x <= width && y <= height;
      if (!inside) {
        // over a card / the table / outside: the dent fades where it is, then nothing is drawn any more
        if (targetAmp !== 0) {
          targetAmp = 0;
          request();
        }
        return;
      }
      if (targetAmp === 0 && amp < 0.02) {
        // enters: the dent starts under the cursor instead of sliding from far away
        cx = x;
        cy = y;
      }
      tx = x;
      ty = y;
      targetAmp = 1;
      request();
    };
    const onLeave = () => {
      targetAmp = 0;
      request();
    };
    const onScroll = () => {
      rect = canvas.getBoundingClientRect();
    };

    const observer = new ResizeObserver(resize);
    observer.observe(canvas);
    resize();
    if (!reduce) {
      window.addEventListener("pointermove", onMove, { passive: true });
      document.documentElement.addEventListener("pointerleave", onLeave);
      window.addEventListener("scroll", onScroll, { passive: true, capture: true });
      document.addEventListener("visibilitychange", request);
    }
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
      window.removeEventListener("pointermove", onMove);
      document.documentElement.removeEventListener("pointerleave", onLeave);
      window.removeEventListener("scroll", onScroll, { capture: true });
      document.removeEventListener("visibilitychange", request);
    };
  }, []);

  return <canvas ref={ref} aria-hidden className="pointer-events-none absolute inset-0 size-full" />;
}
