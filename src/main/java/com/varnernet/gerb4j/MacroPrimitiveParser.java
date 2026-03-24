package com.varnernet.gerb4j;

import java.awt.geom.Rectangle2D;
import java.util.Map;

/**
 * Parses Gerber macro primitives and calculates their bounding boxes.
 * Supports all Ucamco primitive types (1, 20, 21, 4, 5, 7).
 * 
 * This is a service class that encapsulates primitive parsing logic.
 * Can be extended or mocked for testing.
 */
public class MacroPrimitiveParser {
    
    /**
     * Gets the bounding box for a primitive definition string
     */
    public Rectangle2D getBounds(
            String primitive,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        try {
            if (primitive.endsWith("*")) {
                primitive = primitive.substring(0, primitive.length() - 1);
            }
            
            String[] parts = primitive.split(",");
            if (parts.length < 2) {
                return null;
            }
            
            String type = parts[0].trim();
            
            if (type.equals("0")) {
                return null;  // Skip comments
            }
            
            switch (type) {
                case "1":
                    return parseCircle(parts, evaluatedVars, parameters);
                case "20":
                    return parseVectorLine(parts, evaluatedVars, parameters);
                case "21":
                    return parseCenterLine(parts, evaluatedVars, parameters);
                case "4":
                    return parseOutline(parts, evaluatedVars, parameters);
                case "5":
                    return parsePolygon(parts, evaluatedVars, parameters);
                case "7":
                    return parseThermal(parts, evaluatedVars, parameters);
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Parses a value that may be a variable reference ($1-$9) or a literal number
     */
    protected double parseValue(
            String value,
            Map<Integer, Double> evaluatedVars,
            java.util.List<String> parameters) {
        
        value = value.trim();
        
        if (value.startsWith("$")) {
            try {
                int varNum = Integer.parseInt(value.substring(1));
                if (evaluatedVars.containsKey(varNum)) {
                    return evaluatedVars.get(varNum);
                }
                if (varNum >= 1 && varNum <= parameters.size()) {
                    return Double.parseDouble(parameters.get(varNum - 1));
                }
            } catch (NumberFormatException e) {
                // Fall through
            }
        }
        
        return Double.parseDouble(value);
    }
    
    // Primitive parsing methods - protected to allow overriding
    
    /**
     * Parses primitive type 1: Circle
     * Format: 1,exposure,diameter,centerX,centerY[,rotation]
     */
    protected Rectangle2D parseCircle(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        if (parts.length < 5) return null;
        double diameter = parseValue(parts[2], evaluatedVars, parameters);
        double centerX = parseValue(parts[3], evaluatedVars, parameters);
        double centerY = parseValue(parts[4], evaluatedVars, parameters);
        double radius = diameter / 2.0;
        return new Rectangle2D.Double(centerX - radius, centerY - radius, diameter, diameter);
    }
    
    /**
     * Parses primitive type 20: Vector Line
     * Format: 20,exposure,width,startX,startY,endX,endY[,rotation]
     */
    protected Rectangle2D parseVectorLine(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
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
    
    /**
     * Parses primitive type 21: Center Line
     * Format: 21,exposure,width,height,centerX,centerY[,rotation]
     */
    protected Rectangle2D parseCenterLine(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        if (parts.length < 6) return null;
        double width = parseValue(parts[2], evaluatedVars, parameters);
        double height = parseValue(parts[3], evaluatedVars, parameters);
        double centerX = parseValue(parts[4], evaluatedVars, parameters);
        double centerY = parseValue(parts[5], evaluatedVars, parameters);
        return new Rectangle2D.Double(centerX - width / 2.0, centerY - height / 2.0, width, height);
    }
    
    /**
     * Parses primitive type 4: Outline
     * Format: 4,exposure,numVertices,x1,y1,x2,y2,...[,rotation]
     */
    protected Rectangle2D parseOutline(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        if (parts.length < 5) return null;
        try {
            int numVertices = Integer.parseInt(parts[2].trim());
            double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
            double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
            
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
    
    /**
     * Parses primitive type 5: Polygon
     * Format: 5,exposure,numVertices,centerX,centerY,diameter[,rotation]
     */
    protected Rectangle2D parsePolygon(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        if (parts.length < 6) return null;
        double centerX = parseValue(parts[3], evaluatedVars, parameters);
        double centerY = parseValue(parts[4], evaluatedVars, parameters);
        double diameter = parseValue(parts[5], evaluatedVars, parameters);
        double radius = diameter / 2.0;
        return new Rectangle2D.Double(centerX - radius, centerY - radius, diameter, diameter);
    }
    
    /**
     * Parses primitive type 7: Thermal
     * Format: 7,centerX,centerY,outerDiameter,innerDiameter,gapThickness,rotationAngle
     */
    protected Rectangle2D parseThermal(String[] parts, Map<Integer, Double> evaluatedVars, java.util.List<String> parameters) {
        if (parts.length < 5) return null;
        // Correct order: parts[1]=centerX, parts[2]=centerY, parts[3]=outerDia
        double centerX = parseValue(parts[1], evaluatedVars, parameters);
        double centerY = parseValue(parts[2], evaluatedVars, parameters);
        double outerDia = parseValue(parts[3], evaluatedVars, parameters);
        double radius = outerDia / 2.0;
        return new Rectangle2D.Double(centerX - radius, centerY - radius, outerDia, outerDia);
    }
}

