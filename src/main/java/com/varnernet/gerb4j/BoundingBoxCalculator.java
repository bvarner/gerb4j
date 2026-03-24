package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.util.List;
import com.varnernet.gerb4j.render.DrawingOperation;
import com.varnernet.gerb4j.render.RegionPath;

/**
 * Calculates the bounding box of all drawing operations in a GerberContext.
 * 
 * This is used to:
 * 1. Determine the physical extent of the board
 * 2. Calculate proper scaling for Graphics2D rendering
 * 3. Size the canvas to fit the board with margin
 * 
 * Accounts for aperture diameters to include the full rendered area.
 */
public class BoundingBoxCalculator {
    
    public static class BoundingBox {
        public double minX;
        public double maxX;
        public double minY;
        public double maxY;
        
        public BoundingBox() {
            this.minX = Double.POSITIVE_INFINITY;
            this.maxX = Double.NEGATIVE_INFINITY;
            this.minY = Double.POSITIVE_INFINITY;
            this.maxY = Double.NEGATIVE_INFINITY;
        }
        
        public double getWidth() {
            return maxX - minX;
        }
        
        public double getHeight() {
            return maxY - minY;
        }
        
        /**
         * Returns the larger of width or height
         */
        public double getMaxDimension() {
            return Math.max(getWidth(), getHeight());
        }
        
        /**
         * Add margin around the box (percentage of current size)
         * @param marginPercentage Percentage margin (e.g., 0.1 for 10%)
         */
        public void addMargin(double marginPercentage) {
            double marginX = getWidth() * marginPercentage / 2.0;
            double marginY = getHeight() * marginPercentage / 2.0;
            minX -= marginX;
            maxX += marginX;
            minY -= marginY;
            maxY += marginY;
        }
        
        /**
         * Clamp to non-negative values (starting from origin)
         */
        public void clampToOrigin() {
            minX = Math.max(0, minX);
            minY = Math.max(0, minY);
            // maxX and maxY can stay as-is
        }
        
        @Override
        public String toString() {
            return String.format("BoundingBox[%.3f-%.3f x %.3f-%.3f] (%.3f x %.3f mm)",
                minX, maxX, minY, maxY, getWidth(), getHeight());
        }
        
        /**
         * Check if bounding box is valid (has non-zero area)
         */
        public boolean isValid() {
            return minX < Double.POSITIVE_INFINITY && 
                   maxX > Double.NEGATIVE_INFINITY &&
                   minY < Double.POSITIVE_INFINITY &&
                   maxY > Double.NEGATIVE_INFINITY &&
                   getWidth() > 0 && 
                   getHeight() > 0;
        }
    }
    
    /**
     * Calculate bounding box from GerberContext
     * @param context The GerberContext with operations
     * @return BoundingBox with extent of all operations
     */
    public static BoundingBox calculateBounds(GerberContext context) {
        BoundingBox bounds = new BoundingBox();
        
        // Include all drawing operations (including those in blocks with SR offsets applied)
        for (DrawingOperation op : context.getAllOperations()) {
            if (op.getPoint() == null) {
                continue;
            }
            
            double x = op.getPoint().getX();
            double y = op.getPoint().getY();
            
            // Account for aperture size
            double apertureRadius = 0.0;
            Aperture aperture = context.getAperture(op.getApertureId());
            if (aperture instanceof CircleAperture) {
                CircleAperture circle = (CircleAperture) aperture;
                apertureRadius = circle.getDiameter() / 2.0;
            } else if (aperture instanceof RectangleAperture) {
                RectangleAperture rect = (RectangleAperture) aperture;
                // For rectangles, use half the diagonal
                apertureRadius = Math.sqrt(rect.getWidth() * rect.getWidth() + 
                                          rect.getHeight() * rect.getHeight()) / 2.0;
            } else if (aperture instanceof ObroundAperture) {
                ObroundAperture obround = (ObroundAperture) aperture;
                // For obround, use half the longer dimension
                apertureRadius = Math.max(obround.getWidth(), obround.getHeight()) / 2.0;
            } else if (aperture instanceof PolygonAperture) {
                PolygonAperture poly = (PolygonAperture) aperture;
                apertureRadius = poly.getDiameter() / 2.0;
            }
            
            // Expand bounds to include aperture
            bounds.minX = Math.min(bounds.minX, x - apertureRadius);
            bounds.maxX = Math.max(bounds.maxX, x + apertureRadius);
            bounds.minY = Math.min(bounds.minY, y - apertureRadius);
            bounds.maxY = Math.max(bounds.maxY, y + apertureRadius);
        }
        
        // Include all region paths
        for (RegionPath region : context.getRegions()) {
            // For now, just use the path's current bounds
            // A more sophisticated approach would decompose the path
            java.awt.geom.PathIterator pi = region.getPath().getPathIterator(null);
            double[] coords = new double[6];
            while (!pi.isDone()) {
                int type = pi.currentSegment(coords);
                if (type != java.awt.geom.PathIterator.SEG_CLOSE) {
                    double x = coords[0];
                    double y = coords[1];
                    bounds.minX = Math.min(bounds.minX, x);
                    bounds.maxX = Math.max(bounds.maxX, x);
                    bounds.minY = Math.min(bounds.minY, y);
                    bounds.maxY = Math.max(bounds.maxY, y);
                }
                pi.next();
            }
        }
        
        return bounds;
    }
    
    /**
     * Calculate the scale factor needed to fit the bounding box into a canvas
     * @param bounds The bounding box to fit
     * @param canvasWidth Canvas width in pixels
     * @param canvasHeight Canvas height in pixels
     * @return Scale factor (pixels per unit in Gerber coordinate system)
     */
    public static double calculateScaleFactor(BoundingBox bounds, int canvasWidth, int canvasHeight) {
        if (!bounds.isValid()) {
            // Default to 1 pixel per mm if no bounds
            return 1.0;
        }
        
        double scaleX = canvasWidth / bounds.getWidth();
        double scaleY = canvasHeight / bounds.getHeight();
        
        // Use smaller scale to fit within bounds
        return Math.min(scaleX, scaleY);
    }
    
    /**
     * Calculate the optimal canvas size given bounding box and desired DPI
     * @param bounds The bounding box to fit
     * @param dpi Desired pixels per inch (typical: 72, 100, 150, 300)
     * @return Array [width, height] in pixels
     */
    public static int[] calculateOptimalCanvasSize(BoundingBox bounds, double dpi, boolean metricUnits) {
        if (!bounds.isValid()) {
            return new int[]{800, 800};
        }
        
        double widthInches;
        double heightInches;
        
        if (metricUnits) {
            // Convert mm to inches (1 inch = 25.4 mm)
            widthInches = bounds.getWidth() / 25.4;
            heightInches = bounds.getHeight() / 25.4;
        } else {
            // Already in inches
            widthInches = bounds.getWidth();
            heightInches = bounds.getHeight();
        }
        
        int width = (int) Math.ceil(widthInches * dpi);
        int height = (int) Math.ceil(heightInches * dpi);
        
        // Ensure minimum canvas size and maintain aspect ratio
        int minSize = 200;
        if (width < minSize || height < minSize) {
            double scale = Math.max(minSize / (double) width, minSize / (double) height);
            width = (int) (width * scale);
            height = (int) (height * scale);
        }
        
        // Cap at reasonable maximum
        int maxSize = 4096;
        if (width > maxSize || height > maxSize) {
            double scale = Math.min(maxSize / (double) width, maxSize / (double) height);
            width = (int) (width * scale);
            height = (int) (height * scale);
        }
        
        return new int[]{width, height};
    }
}

