import type { HTMLAttributes } from "react";
import { FxLayers } from "../../../fx/FxLayers";
import { cn } from "../../../utils/cn";

interface SurfaceProps extends HTMLAttributes<HTMLElement> {
  as?: "div" | "section" | "article";
  /** Light following the cursor, inside the card and on its edge (GPU only, see pointerFx). */
  spotlight?: boolean;
  /** HUD brackets in two corners. */
  corners?: boolean;
  /** Lifts on hover. */
  interactive?: boolean;
  /** Stronger shadow (floating panels). */
  elevated?: boolean;
}

/**
 * White "holo" panel: gradient hairline edge, layered shadow and optional
 * cursor spotlight / HUD corners. Pure CSS + one shared pointer listener, no re-render on mouse move.
 */
export function Surface({ as: Tag = "div", spotlight, corners, interactive, elevated, className, children, ...rest }: SurfaceProps) {
  return (
    <Tag
      {...rest}
      data-fx={spotlight ? "" : undefined}
      className={cn(elevated ? "surface-pop" : "surface", "relative", interactive && "surface-interactive", className)}
    >
      {spotlight && <FxLayers />}
      {corners && <span aria-hidden className="hud-corners" />}
      {children}
    </Tag>
  );
}
