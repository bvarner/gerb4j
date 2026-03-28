package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * Utility class for rendering tests.
 * Provides helper methods for image analysis, pixel counting, etc.
 */
public class RendererTestUtils {
    
    // ===== Image Creation =====
    
    /**
     * Create a white BufferedImage of specified size
     */
    public static BufferedImage createWhiteImage(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);
        g2d.dispose();
        return image;
    }
    
    // ===== Pixel Analysis =====

    /**
     * Luminance of an sRGB pixel value (0 = black, 255 = white).
     * Uses the standard Rec.601 coefficients.
     */
    private static int luminance(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >>  8) & 0xFF;
        int b =  rgb        & 0xFF;
        return (int) (0.299 * r + 0.587 * g + 0.114 * b);
    }

    /**
     * Count pixels with exact color (use only when antialiasing is known to be off).
     */
    public static int countPixelsWithColor(BufferedImage image, int rgb) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == rgb) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count pixels that are "dark" — luminance below 128.
     * Works correctly with antialiasing enabled (AA edge pixels are grey,
     * not pure black, but are still counted as dark).
     */
    public static int countBlackPixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (luminance(image.getRGB(x, y)) < 128) count++;
            }
        }
        return count;
    }

    /**
     * Count pixels that are "light" — luminance 200 or above.
     * Works correctly with antialiasing enabled.
     */
    public static int countWhitePixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (luminance(image.getRGB(x, y)) >= 200) count++;
            }
        }
        return count;
    }

    /**
     * Count non-white pixels (luminance below 200).
     */
    public static int countNonWhitePixels(BufferedImage image) {
        return (image.getWidth() * image.getHeight()) - countWhitePixels(image);
    }

    /**
     * Get percentage of image that is dark.
     */
    public static double getBlackPercentage(BufferedImage image) {
        int totalPixels = image.getWidth() * image.getHeight();
        int blackPixels = countBlackPixels(image);
        return (double) blackPixels / totalPixels * 100.0;
    }

    /**
     * Check if pixel at (x, y) is "dark" (luminance &lt; 128).
     * Works correctly with antialiasing enabled.
     */
    public static boolean isPixelBlack(BufferedImage image, int x, int y) {
        return luminance(image.getRGB(x, y)) < 128;
    }

    /**
     * Check if pixel at (x, y) is "light" (luminance &ge; 200).
     * Works correctly with antialiasing enabled.
     */
    public static boolean isPixelWhite(BufferedImage image, int x, int y) {
        return luminance(image.getRGB(x, y)) >= 200;
    }
    
    // ===== Image Comparison =====
    
    /**
     * Calculate percentage difference between two images (pixel-by-pixel)
     */
    public static double getImageDifference(BufferedImage img1, BufferedImage img2) {
        if (img1.getWidth() != img2.getWidth() || img1.getHeight() != img2.getHeight()) {
            return 100.0; // Complete difference if different sizes
        }
        
        int totalPixels = img1.getWidth() * img1.getHeight();
        int differentPixels = 0;
        
        for (int y = 0; y < img1.getHeight(); y++) {
            for (int x = 0; x < img1.getWidth(); x++) {
                if (img1.getRGB(x, y) != img2.getRGB(x, y)) {
                    differentPixels++;
                }
            }
        }
        
        return (double) differentPixels / totalPixels * 100.0;
    }
    
    /**
     * Check if two images are similar within tolerance
     */
    public static boolean imagesSimilar(BufferedImage img1, BufferedImage img2, double tolerance) {
        double difference = getImageDifference(img1, img2);
        return difference <= (100.0 - tolerance);
    }
    
    /**
     * Get bounding box of black pixels (MinX, MinY, MaxX, MaxY)
     */
    public static Rectangle getBoundingBox(BufferedImage image) {
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = 0;
        int maxY = 0;
        
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (isPixelBlack(image, x, y)) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        
        if (minX == image.getWidth() || minY == image.getHeight()) {
            return new Rectangle(0, 0, 0, 0); // No black pixels found
        }
        
        return new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }
    
    /**
     * Verify all pixels in rectangle are black
     */
    public static boolean verifyRectangleBlack(BufferedImage image, Rectangle rect) {
        for (int y = rect.y; y < rect.y + rect.height; y++) {
            for (int x = rect.x; x < rect.x + rect.width; x++) {
                if (!isPixelBlack(image, x, y)) {
                    return false;
                }
            }
        }
        return true;
    }
    
    /**
     * Verify all pixels outside rectangle are white
     */
    public static boolean verifyRectangleWhiteBorder(BufferedImage image, Rectangle rect, int borderSize) {
        // Check left border
        for (int x = Math.max(0, rect.x - borderSize); x < rect.x; x++) {
            for (int y = rect.y; y < rect.y + rect.height; y++) {
                if (!isPixelWhite(image, x, y)) {
                    return false;
                }
            }
        }
        
        // Check right border
        for (int x = rect.x + rect.width; x < Math.min(image.getWidth(), rect.x + rect.width + borderSize); x++) {
            for (int y = rect.y; y < rect.y + rect.height; y++) {
                if (!isPixelWhite(image, x, y)) {
                    return false;
                }
            }
        }
        
        // Check top border
        for (int y = Math.max(0, rect.y - borderSize); y < rect.y; y++) {
            for (int x = rect.x; x < rect.x + rect.width; x++) {
                if (!isPixelWhite(image, x, y)) {
                    return false;
                }
            }
        }
        
        // Check bottom border
        for (int y = rect.y + rect.height; y < Math.min(image.getHeight(), rect.y + rect.height + borderSize); y++) {
            for (int x = rect.x; x < rect.x + rect.width; x++) {
                if (!isPixelWhite(image, x, y)) {
                    return false;
                }
            }
        }
        
        return true;
    }
    
    // ===== Image I/O =====
    
    /**
     * Save image to PNG file for visual inspection
     */
    public static void saveImage(BufferedImage image, String filename) throws IOException {
        ImageIO.write(image, "PNG", new File(filename));
    }
    
    /**
     * Load reference image from test resources
     */
    public static BufferedImage loadReferenceImage(String name) throws IOException {
        File file = new File("src/test/resources/reference_images/" + name + ".png");
        return ImageIO.read(file);
    }
    
    // ===== Connected Component Analysis =====
    
    /**
     * Find distinct shapes/objects in image using flood fill
     */
    public static List<Shape> findConnectedComponents(BufferedImage image) {
        List<Shape> shapes = new ArrayList<>();
        boolean[][] visited = new boolean[image.getHeight()][image.getWidth()];
        
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (isPixelBlack(image, x, y) && !visited[y][x]) {
                    Shape shape = floodFill(image, x, y, visited);
                    shapes.add(shape);
                }
            }
        }
        
        return shapes;
    }
    
    private static Shape floodFill(BufferedImage image, int startX, int startY, boolean[][] visited) {
        Queue<int[]> queue = new LinkedList<>();
        queue.add(new int[]{startX, startY});
        visited[startY][startX] = true;
        
        int minX = startX, maxX = startX;
        int minY = startY, maxY = startY;
        int pixelCount = 0;
        
        while (!queue.isEmpty()) {
            int[] pos = queue.poll();
            int x = pos[0];
            int y = pos[1];
            pixelCount++;
            
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
            
            // Check 4-connected neighbors
            int[][] neighbors = {{x-1, y}, {x+1, y}, {x, y-1}, {x, y+1}};
            for (int[] neighbor : neighbors) {
                int nx = neighbor[0];
                int ny = neighbor[1];
                
                if (nx >= 0 && nx < image.getWidth() && 
                    ny >= 0 && ny < image.getHeight() && 
                    !visited[ny][nx] && 
                    isPixelBlack(image, nx, ny)) {
                    visited[ny][nx] = true;
                    queue.add(new int[]{nx, ny});
                }
            }
        }
        
        return new Shape(minX, minY, maxX - minX + 1, maxY - minY + 1, pixelCount);
    }
    
    /**
     * Simple shape data class
     */
    public static class Shape {
        public int x, y, width, height;
        public int pixelCount;
        
        public Shape(int x, int y, int width, int height, int pixelCount) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.pixelCount = pixelCount;
        }
        
        @Override
        public String toString() {
            return String.format("Shape[%d,%d %dx%d pixels=%d]", x, y, width, height, pixelCount);
        }
    }
    
    // ===== Statistics =====
    
    /**
     * Get number of distinct objects (connected components) in image
     */
    public static int countObjects(BufferedImage image) {
        return findConnectedComponents(image).size();
    }
    
    /**
     * Get average size of objects in image
     */
    public static double getAverageObjectSize(BufferedImage image) {
        List<Shape> shapes = findConnectedComponents(image);
        if (shapes.isEmpty()) {
            return 0;
        }
        
        int totalPixels = 0;
        for (Shape shape : shapes) {
            totalPixels += shape.pixelCount;
        }
        
        return (double) totalPixels / shapes.size();
    }
}

