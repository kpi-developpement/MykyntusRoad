import { cn } from "../utils/cn";

interface FxLayersProps {
  /** Light along the edge of the card too (hairline that lights up near the cursor). */
  edge?: boolean;
  /** Colour of the light: brand blue (default), white glare (dark / tilted cards) or warm. */
  tone?: "brand" | "glare" | "warm";
  /** Diameter of the inner light, px. */
  size?: number;
}

/**
 * Light layers of a `data-fx` card (moved by the hover engine, see pointerFx). Place them as DIRECT
 * children of the element carrying `data-fx`; the element must be positioned (relative) and isolated.
 */
export function FxLayers({ edge = true, tone = "brand", size }: FxLayersProps) {
  const style = size ? ({ "--fx-size": `${size}px` } as React.CSSProperties) : undefined;
  return (
    <>
      <span data-fx-layer aria-hidden className="fx-clip">
        <span data-fx-glow className={cn("fx-glow", tone === "glare" && "fx-glow-glare", tone === "warm" && "fx-glow-warm")} style={style} />
      </span>
      {edge && (
        <span data-fx-layer aria-hidden className="fx-edge">
          <span data-fx-glow className="fx-glow fx-glow-edge" />
        </span>
      )}
    </>
  );
}
