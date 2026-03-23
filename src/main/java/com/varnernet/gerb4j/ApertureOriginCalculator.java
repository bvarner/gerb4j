package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Map;

/**
 * Calculates aperture origin for template apertures based on macro primitives.
 * The origin should be the geometric center of the expanded macro.
 * 
 * This is required by the Ucamco specification for accurate aperture positioning.
 */
public class ApertureOriginCalculator {
    
    /**
     * Calculates the origin (geometric center) of a template aperture
     * based on its macro definition and evaluated variables.
     * 
     * @param macro The macro definition containing primitives
     * @param evaluatedVars The evaluated macro variables ($5, $6, etc.)
     * @param parameters The parameters passed to the macro ($1, $2, etc.)
     * @return The calculated origin point, or (0, 0) if calculation fails
     */
    public static Point2D calculateOrigin(
            MacroDefinition macro,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        if (macro == null || macro.getPrimitives().isEmpty()) {
            return new Point2D.Double(0, 0);
        }
        
        try {
            // Calculate bounding box of all primitives
            Rectangle2D boundingBox = calculateBoundingBox(macro, evaluatedVars, parameters);
            
            if (boundingBox != null) {
                // Return geometric center of bounding box
                double centerX = boundingBox.getCenterX();
                double centerY = boundingBox.getCenterY();
                return new Point2D.Double(centerX, centerY);
            }
        } catch (Exception e) {
            // Log and return default if calculation fails
            System.err.println("Failed to calculate aperture origin: " + e.getMessage());
        }
        
        // Default to origin if calculation fails
        return new Point2D.Double(0, 0);
    }
    
    /**
     * Calculates the bounding box of all macro primitives.
     * Supports basic shapes: circles, rectangles, lines, outlines, polygons.
     * 
     * @return Rectangle2D representing the bounding box, or null if no primitives
     */
    private static Rectangle2D calculateBoundingBox(
            MacroDefinition macro,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        Rectangle2D bounds = null;
        
        for (String primitive : macro.getPrimitives()) {
            Rectangle2D primBounds = getPrimitiveBounds(primitive, evaluatedVars, parameters);
            if (primBounds != null) {
                if (bounds == null) {
                    bounds = primBounds;
                } else {
                    bounds = bounds.createUnion(primBounds);
                }
            }
        }
        
        return bounds;
    }
    
    /**
     * Gets the bounding box for a single primitive definition.
     * Parses the primitive string and extracts coordinates.
     * 
     * Primitive formats:
     * - 1: circle (1,exposure,diameter,centerX,centerY,rotation)
     * - 20: vector line (20,exposure,width,startX,startY,endX,endY,rotation)
     * - 21: center line (21,exposure,width,height,centerX,centerY,rotation)
     * - 4: outline (4,exposure,numVertices,x1,y1,x2,y2,...,rotation)
     * - 5: polygon (5,exposure,numVertices,centerX,centerY,diameter,rotation)
     * - 7: thermal (7,exposure,centerX,centerY,outerDia,innerDia,thickness,rotation)
     */
    private static Rectangle2D getPrimitiveBounds(
            String primitive,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        try {
            // Remove trailing '*'
            if (primitive.endsWith("*")) {
                primitive = primitive.substring(0, primitive.length() - 1);
            }
            
            String[] parts = primitive.split(",");
            if (parts.length < 2) {
                return null;
            }
            
            String type = parts[0].trim();
            
            // Skip comment primitives (type 0)
            if (type.equals("0")) {
                return null;
            }
            
            // Parse based on primitive type
            switch (type) {
                case "1":
                    return parsCircleBounds(parts, evaluatedVars, parameters);
                case "20":
                    return parseVectorLineBounds(parts, evaluatedVars, parameters);
                case "21":
                    return parseCenterLineBounds(parts, evaluatedVars, parameters);
                case "4":
                    return parseOutlineBounds(parts, evaluatedVars, parameters);
                case "5":
                    return parsePolygonBounds(parts, evaluatedVars, parameters);
                case "7":
                    return parseThermalBounds(parts, evaluatedVars, parameters);
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Parses a value that might be a variable reference or a number
     */
    private static double parseValue(String value, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        value = value.trim();
        
        // Check if it's a variable reference ($1-$9)
        if (value.startsWith("$")) {
            try {
                int varNum = Integer.parseInt(value.substring(1));
                
                // Check evaluated variables first
                if (evaluatedVars.containsKey(varNum)) {
                    return evaluatedVars.get(varNum);
                }
                
                // Otherwise check parameters
                if (varNum >= 1 && varNum <= parameters.size()) {
                    return Double.parseDouble(parameters.get(varNum - 1));
                }
            } catch (NumberFormatException e) {
                // Fall through to parse as number
            }
        }
        
        // Parse as literal number
        return Double.parseDouble(value);
    }
    
    private static Rectangle2D parsCircleBounds(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        // 1,exposure,diameter,centerX,centerY[,rotation]
        if (parts.length < 5) return null;
        
        double diameter = parseValue(parts[2], evaluatedVars, parameters);
        double centerX = parseValue(parts[3], evaluatedVars, parameters);
        double centerY = parseValue(parts[4], evaluatedVars, parameters);
        double radius = diameter / 2.0;
        
        return new Rectangle2D.Double(
            centerX - radius,
            centerY - radius,
            diameter,
            diameter
        );
    }
    
    private static Rectangle2D parseVectorLineBounds(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        // 20,exposure,width,startX,startY,endX,endY[,rotation]
        if (parts.length < 7) return null;
        
        double width = parseValue(parts[2], evaluatedVars, parameters);
        double startX = parseValue(parts[3], evaluatedVars, parameters);
        double startY = parseValue(parts[4], evaluatedVars, parameters);
        double endX = parseValue(parts[5], evaluatedVars, parameters);
        double endY = parseValue(parts[6], evaluatedVars, parameters);
        
        double minX = Math.min(startX, endX) - width / 2.0;
        double maxX = Math.max(startX, endX) + width / 2.0;
        double minY = Math.min(startY, endY) - width / 2.0;
        double maxY = Math.max(startY, endY) + width / 2.0;
        
        return new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY);
    }
    
    private static Rectangle2D parseCenterLineBounds(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        // 21,exposure,width,height,centerX,centerY[,rotation]
        if (parts.length < 6) return null;
        
        double width = parseValue(parts[2], evaluatedVars, parameters);
        double height = parseValue(parts[3], evaluatedVars, parameters);
        double centerX = parseValue(parts[4], evaluatedVars, parameters);
        double centerY = parseValue(parts[5], evaluatedVars, parameters);
        
        return new Rectangle2D.Double(
            centerX - width / 2.0,
            centerY - height / 2.0,
            width,
            height
        );
    }
    
    private static Rectangle2D parseOutlineBounds(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        // 4,exposure,numVertices,x1,y1,x2,y2,...[,rotation]
        if (parts.length < 5) return null;
        
        try {
            int numVertices = Integer.parseInt(parts[2].trim());
            
            double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
            double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
            
            // Parse vertex coordinates
            for (int i = 0; i < numVertices && (3 + i * 2 + 1) < parts.length; i++) {
                double x = parseValue(parts[3 + i * 2], evaluatedVars, parameters);
                double y = parseValue(parts[3 + i * 2 + 1], evaluatedVars, parameters);
                
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
            
            if (minX != Double.MAX_VALUE) {
                return new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY);
            }
        } catch (Exception e) {
            // Fall through
        }
        
        return null;
    }
    
    private static Rectangle2D parsePolygonBounds(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        // 5,exposure,numVertices,centerX,centerY,diameter[,rotation]
        if (parts.length < 6) return null;
        
        double centerX = parseValue(parts[3], evaluatedVars, parameters);
        double centerY = parseValue(parts[4], evaluatedVars, parameters);
        double diameter = parseValue(parts[5], evaluatedVars, parameters);
        double radius = diameter / 2.0;
        
        return new Rectangle2D.Double(
            centerX - radius,
            centerY - radius,
            diameter,
            diameter
        );
    }
    
    private static Rectangle2D parseThermalBounds(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        // 7,exposure,centerX,centerY,outerDia,innerDia,thickness[,rotation]
        if (parts.length < 5) return null;
        
        double centerX = parseValue(parts[2], evaluatedVars, parameters);
        double centerY = parseValue(parts[3], evaluatedVars, parameters);
        double outerDia = parseValue(parts[4], evaluatedVars, parameters);
        double radius = outerDia / 2.0;
        
        return new Rectangle2D.Double(
            centerX - radius,
            centerY - radius,
            outerDia,
            outerDia
        );
    }
}

