package com.varnernet.gerb4j.render;

import org.junit.After;
import org.junit.Before;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Abstract base class for renderer tests.
 *
 * <p>Provides a white {@link BufferedImage} canvas, a {@link Graphics2D} context, and a {@link
 * Graphics2DTarget} configured at unit scale (1 pixel per Gerber unit) with the standard
 * black/white colour pair.
 *
 * <p>Subclasses can control the canvas dimensions by overriding {@link #imageWidth()} and {@link
 * #imageHeight()} (both default to 300).
 *
 * <p>After calling drawing operations, subclasses must call {@link #flushGraphics()} before
 * inspecting pixel values so that all pending draw calls are committed to the {@link
 * BufferedImage}.
 */
public abstract class RendererTestBase {

    /**
     * The canvas written to by the renderer under test.
     */
    protected BufferedImage testImage;

    /**
     * The graphics context backed by {@link #testImage}.
     */
    protected Graphics2D g2d;

    /**
     * A {@link Graphics2DTarget} at scale 1.0, dark=black, clear=white.
     */
    protected Graphics2DTarget target;

    /**
     * Canvas width in pixels. Override to use a different size.
     */
    protected int imageWidth() {
        return 300;
    }

    /**
     * Canvas height in pixels. Override to use a different size.
     */
    protected int imageHeight() {
        return 300;
    }

    /**
     * Creates the canvas, fills it white, and builds the target. Called automatically by JUnit before
     * each test method.
     */
    @Before
    public void setUp() {
        int w = imageWidth();
        int h = imageHeight();
        testImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        g2d = testImage.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, w, h);
        target = new Graphics2DTarget(g2d, 1.0, Color.BLACK, Color.WHITE);
    }

    /**
     * Disposes the graphics context. Called automatically by JUnit after each test method.
     */
    @After
    public void tearDown() {
        if (g2d != null) {
            g2d.dispose();
            g2d = null;
        }
    }

    /**
     * Flushes pending drawing operations to the image and releases the graphics context. Must be
     * called after drawing and before checking pixel values.
     */
    protected void flushGraphics() {
        if (g2d != null) {
            g2d.dispose();
            g2d = null;
        }
    }
}
