package com.varnernet.gerb4j.macro;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * A single resolved primitive inside a Gerber aperture macro.
 *
 * <p>Each implementation holds the fully-evaluated numeric parameters for one
 * primitive line from an {@code AM} block (after macro-variable substitution),
 * and knows both how to report its bounding box and how to render itself.
 * This replaces the parallel raw-string processing that previously existed in
 * {@code MacroApertureRenderer} and {@code MacroPrimitiveParser}.</p>
 *
 * <p>Instances are created by {@link MacroPrimitiveFactory} at aperture
 * instantiation time (AD) and stored in {@link com.varnernet.gerb4j.TemplateAperture}.</p>
 */
public interface MacroPrimitive {

    /**
     * Returns the bounding box of this primitive in aperture-local coordinates
     * (origin at the macro's anchor point, before flash translation).
     *
     * @return bounding rectangle, or {@code null} if the primitive contributes
     *         no visible geometry (e.g. a comment primitive).
     */
    Rectangle2D getBounds();

    /**
     * Render this primitive at the given flash position.
     *
     * @param flashPoint world-space position of the macro's anchor point.
     * @param target     output target receiving drawing calls.
     * @param polarity   effective polarity at render time.
     */
    void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity);
}

