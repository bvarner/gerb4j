package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Map;

/**
 * Calculates aperture origin for template apertures based on macro primitives.
 * The origin is the geometric center of the expanded macro.
 * 
 * This is a service class that should be dependency-injected where needed.
 * Provides a static DEFAULT instance for convenience, but instances are preferred.
 */
public class ApertureOriginCalculator {
    
    /**
     * Default instance for convenience - can be overridden if needed
     */
    public static final ApertureOriginCalculator DEFAULT = new ApertureOriginCalculator();
    
    private final MacroPrimitiveParser primitiveParser;
    
    /**
     * Creates calculator with default primitive parser
     */
    public ApertureOriginCalculator() {
        this(new MacroPrimitiveParser());
    }
    
    /**
     * Creates calculator with custom primitive parser (dependency injection)
     * Allows for testing with mock parsers or extended behavior
     */
    public ApertureOriginCalculator(MacroPrimitiveParser primitiveParser) {
        this.primitiveParser = primitiveParser;
    }
    
    /**
     * Calculates the origin (geometric center) of a template aperture
     * based on its macro definition and evaluated variables.
     * 
     * @param macro The macro definition containing primitives
     * @param evaluatedVars The evaluated macro variables ($5, $6, etc.)
     * @param parameters The parameters passed to the macro ($1, $2, etc.)
     * @return The calculated origin point, or (0, 0) if calculation fails
     */
    public Point2D calculateOrigin(
            MacroDefinition macro,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        if (macro == null || macro.getPrimitives().isEmpty()) {
            return new Point2D.Double(0, 0);
        }
        
        try {
            Rectangle2D boundingBox = calculateBoundingBox(macro, evaluatedVars, parameters);
            if (boundingBox != null) {
                return new Point2D.Double(boundingBox.getCenterX(), boundingBox.getCenterY());
            }
        } catch (Exception e) {
            System.err.println("Failed to calculate aperture origin: " + e.getMessage());
        }
        
        return new Point2D.Double(0, 0);
    }
    
    /**
     * Calculates the bounding box of all macro primitives
     */
    protected Rectangle2D calculateBoundingBox(
            MacroDefinition macro,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        Rectangle2D bounds = null;
        
        for (String primitive : macro.getPrimitives()) {
            Rectangle2D primBounds = primitiveParser.getBounds(primitive, evaluatedVars, parameters);
            if (primBounds != null) {
                bounds = (bounds == null) ? primBounds : bounds.createUnion(primBounds);
            }
        }
        
        return bounds;
    }
}
