package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Example showing how to use the visitor pattern for rendering Gerber files.
 * 
 * This is a documentation class. For a working example, see the GerberRenderingExample
 * class in the main com.varnernet.gerb4j package, which shows full parsing and rendering.
 * 
 * Basic usage pattern:
 * <pre>
 * // 1. Parse Gerber file → GerberContext
 * GerberContext context = parseGerberFile("circuit.gbr");
 * 
 * // 2. Create rendering target
 * BufferedImage image = new BufferedImage(2000, 2000, BufferedImage.TYPE_INT_RGB);
 * Graphics2D g2d = image.createGraphics();
 * g2d.fillRect(0, 0, 2000, 2000);
 * 
 * // 3. Create a Graphics2D target
 * Graphics2DTarget target = new Graphics2DTarget(g2d, 1.0e-3);
 * target.setDarkColor(Color.BLACK);
 * target.setClearColor(Color.WHITE);
 * 
 * // 4. Render using visitor pattern
 * context.render(target);
 * g2d.dispose();
 * 
 * // 5. Save
 * ImageIO.write(image, "PNG", new File("output.png"));
 * </pre>
 * 
 * The render() method in GerberContext contains all the rendering logic.
 * Different GerberOutputTarget implementations (Graphics2DTarget, PrintTarget, SVGTarget)
 * use the same logic with different output mechanisms.
 */
public class GerberRenderingExample {
    // This class serves as documentation.
    // For a working example with actual parsing, see the main package GerberRenderingExample.
}




