package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.DrawingOperation;
import com.varnernet.gerb4j.render.Graphics2DTarget;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class DirectRenderTest {
    public static void main(String[] args) throws Exception {
        System.out.println("Direct Render Test - No file parsing");

        // Create image
        BufferedImage image = new BufferedImage(800, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, 800, 800);

        // Create context and target
        GerberContext context = new GerberContext();
        context.setMode(Mode.MM);
        context.setFormat(new FormatSpecification("2", "6")); // X26Y26 format

        // Add an aperture
        CircleAperture circle = new CircleAperture("10", "1.0", null);
        context.addAperture("10", circle);
        context.setCurrentApertureId("10");

        // Create Graphics2DTarget
        Graphics2DTarget target =
                new Graphics2DTarget(g2d, 100.0, Color.BLACK, Color.WHITE); // Scale to see it

        // Manually add some operations to context
        context.recordOperation(
                new DrawingOperation(
                        DrawingOperation.Type.MOVE,
                        "10",
                        new Point2D.Double(1.0, 1.0),
                        Polarity.DARK,
                        Mirror.NONE,
                        null,
                        null,
                        null));

        context.recordOperation(
                new DrawingOperation(
                        DrawingOperation.Type.FLASH,
                        "10",
                        new Point2D.Double(2.0, 2.0),
                        Polarity.DARK,
                        Mirror.NONE,
                        null,
                        null,
                        null));

        context.recordOperation(
                new DrawingOperation(
                        DrawingOperation.Type.FLASH,
                        "10",
                        new Point2D.Double(3.0, 3.0),
                        Polarity.DARK,
                        Mirror.NONE,
                        null,
                        null,
                        null));

        System.out.println("Operations to render: " + context.getTopLevelOperations().size());

        // Render
        context.render(target);
        g2d.dispose();

        // Check image
        int blackCount = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) == Color.BLACK.getRGB()) {
                    blackCount++;
                }
            }
        }

        System.out.println("Black pixels: " + blackCount);

        if (blackCount > 0) {
            System.out.println("✓ Rendering worked!");
            // Save image
            ImageIO.write(image, "PNG", new File("direct_render_test.png"));
            System.out.println("Saved to direct_render_test.png");
        } else {
            System.out.println("✗ No black pixels - rendering failed");
        }
    }
}
