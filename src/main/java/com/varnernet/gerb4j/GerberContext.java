package com.varnernet.gerb4j;

import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Stack;
import com.varnernet.gerb4j.render.BlockOperation;
import com.varnernet.gerb4j.render.DrawingOperation;
import com.varnernet.gerb4j.render.GerberOutputTarget;
import com.varnernet.gerb4j.render.RegionPath;

/**
 * Interpolation mode for coordinate interpolation.
 * Determines how coordinates are interpreted when drawing.
 */
enum InterpolationMode {
    LINEAR,                  // G01 - Straight line interpolation
    CLOCKWISE_ARC,          // G02 - Clockwise arc interpolation
    COUNTERCLOCKWISE_ARC    // G03 - Counterclockwise arc interpolation
}

public class GerberContext {
    Mode unit;
    FormatSpecification format;

    Point2D currentPoint;
    String currentApertureId;
    PlotState plotState;

    Polarity polarity;
    Mirror mirroring;
    Double rotation;
    Double scaling;

    /**
     * Global aperture dictionary.  Aperture definitions (AD, AB) accumulate
     * here across the entire file and are <strong>not</strong> affected by
     * graphics-state save/restore on block entry/exit.
     */
    private final HashMap<String, Aperture> apertureDictionary;
    private final HashMap<String, MacroDefinition> macroDictionary;

    // Graphics state stack (per Ucamco specification page 15)
    private final Stack<GraphicsState> stateStack;

    // Track operations and blocks for rendering
    private final List<Object> topLevelOperations;  // DrawingOperation, RegionPath, or BlockOperation
    private final List<RegionPath> regions = new ArrayList<>();
    private Path2D.Double currentRegion;
    private Polarity regionPolarity;
    private Mirror regionMirroring;
    private Double regionRotation;
    private Double regionScaling;

    /**
     * Operation scope stack. While parsing an AB or SR block, a new scope is pushed here;
     * all recorded operations go to the top scope rather than topLevelOperations.
     * When the block ends the scope is popped and its contents are packaged.
     */
    private final Deque<List<Object>> operationScopeStack = new ArrayDeque<>();

    /** Returns the list that new operations should be appended to. */
    private List<Object> currentOperationScope() {
        return operationScopeStack.isEmpty() ? topLevelOperations : operationScopeStack.peek();
    }

    /** Push a new empty scope (called at the start of an AB or SR block). */
    public void pushOperationScope() {
        operationScopeStack.push(new ArrayList<>());
    }

    /** Pop the current scope and return its contents (called at the end of an AB or SR block). */
    public List<Object> popOperationScope() {
        if (operationScopeStack.isEmpty()) return new ArrayList<>();
        return operationScopeStack.pop();
    }
    
    // In-region flag for G36/G37 commands
    private boolean inRegion = false;
    
    // Interpolation mode tracking (for G01/G02/G03)
    private InterpolationMode interpolationMode = InterpolationMode.LINEAR;

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    /**
     * Creates a Default GerberContext in a default state.
     *
     * See Ucamco NV Format Specification page 14.
     */
    public GerberContext() {
        this.format = null;
        this.unit = null;
        this.currentPoint = null;
        this.currentApertureId = null;
        this.plotState = PlotState.MOVE;
        this.polarity = Polarity.DARK;
        this.mirroring = Mirror.NONE;
        this.rotation = null;
        this.scaling = null;
        this.apertureDictionary = new HashMap<>();
        this.macroDictionary = new HashMap<>();
        this.stateStack = new Stack<>();
        this.topLevelOperations = new ArrayList<>();
    }

    public void setMode(final Mode unit) {
        if (this.unit != null) {
            throw new IllegalStateException("Mode may not be changed once set.");
        }
        this.unit = unit;
    }

    public void setFormat(final FormatSpecification fs) {
        if (this.format != null) {
            throw new IllegalStateException("FormatSpecification may not be changed once set.");
        }
        this.format = fs;
    }

    public void setMirroring(final Mirror mirror) {
        this.mirroring = mirror;
    }

    public void setRotation(final Double angle) {
        this.rotation = angle;
    }

    public void setScaling(final Double factor) {
        this.scaling = factor;
    }

    public void setPolarity(final Polarity polarity) {
        this.polarity = polarity;
    }

    public Mirror getMirroring() {
        return mirroring;
    }

    public Double getRotation() {
        return rotation;
    }

    public Double getScaling() {
        return scaling;
    }

    public Polarity getPolarity() {
        return polarity;
    }

    public Mode getUnit() {
        return unit;
    }

    public FormatSpecification getFormat() {
        return format;
    }

    public void setCurrentApertureId(final String apertureId) {
        this.currentApertureId = apertureId;
    }

    public String getCurrentApertureId() {
        return currentApertureId;
    }

    public Point2D getCurrentPoint() {
        return currentPoint != null ? (Point2D) currentPoint.clone() : null;
    }

    public void setCurrentPoint(final double x, final double y) {
        if (this.currentPoint == null) {
            this.currentPoint = new Point2D.Double(x, y);
        } else {
            this.currentPoint.setLocation(x, y);
        }
    }

    /**
     * Gets a macro definition by name
     * @param macroName The name of the macro (e.g., "BOXR")
     * @return The MacroDefinition or null if not found
     */
    public MacroDefinition getMacro(final String macroName) {
        return macroDictionary.get(macroName);
    }

    /**
     * Stores a macro definition
     * @param macroName The name of the macro (e.g., "BOXR")
     * @param macro The MacroDefinition to store
     */
    public void addMacro(final String macroName, final MacroDefinition macro) {
        macroDictionary.put(macroName, macro);
    }
    
    /**
     * Gets an aperture by ID
     * @param apertureId The aperture ID without "D" prefix (e.g., "10", "11")
     * @return The Aperture or null if not found
     */
    public Aperture getAperture(final String apertureId) {
        if (apertureId == null) {
            return null;
        }
        return apertureDictionary.get(apertureId);
    }
    
    /**
     * Stores an aperture in the global dictionary.
     * @param apertureId The aperture ID without "D" prefix (e.g., "10")
     * @param aperture The Aperture to store
     */
    public void addAperture(final String apertureId, final Aperture aperture) {
        apertureDictionary.put(apertureId, aperture);
    }

    /**
     * Returns the number of apertures in the global dictionary.
     */
    public int getApertureCount() {
        return apertureDictionary.size();
    }
    
    /**
     * Set the interpolation mode (LINEAR, CLOCKWISE_ARC, or COUNTERCLOCKWISE_ARC)
     */
    public void setInterpolationMode(final InterpolationMode mode) {
        this.interpolationMode = mode;
    }

    /**
     * Get the current interpolation mode
     */
    public InterpolationMode getInterpolationMode() {
        return this.interpolationMode;
    }
    
    /**
     * Record a drawing operation (D01, D02, D03).
     * Goes to the innermost active scope (AB/SR block or top-level).
     */
    public void recordOperation(DrawingOperation op) {
        currentOperationScope().add(op);
    }

    /**
     * Record a completed Step-and-Repeat block operation into the current scope.
     */
    public void recordBlockOperation(BlockOperation block) {
        currentOperationScope().add(block);
    }
    
    /**
     * Returns a defensive copy of the top-level operation list.
     * Items may be DrawingOperation, RegionPath, or BlockOperation (SR).
     * Available for diagnostic access in tests.
     */
    public List<Object> getTopLevelOperations() {
        return new ArrayList<>(topLevelOperations);
    }

    /**
     * Flatten source items into result, expanding SR BlockOperations by translating
     * each repetition's DrawingOperations and RegionPaths.
     * AB blocks (BlockAperture) are handled at render time via recursive renderItems().
     *
     * @param blockTransform  An AffineTransform encoding the outer block's
     *                        mirroring / rotation / scaling (identity when there
     *                        is no enclosing block transformation).
     * @param flipArcDir      If true, swap clockwise ↔ counterclockwise on arcs
     *                        (needed when the outer transform has an odd number of
     *                        mirror axes, which reverses handedness).
     */
    private void flattenTopLevel(List<Object> source, List<Object> result,
                                  double baseDx, double baseDy,
                                  AffineTransform blockTransform,
                                  boolean flipArcDir) {
        for (Object obj : source) {
            if (obj instanceof DrawingOperation) {
                DrawingOperation op = (DrawingOperation) obj;
                // Transform coordinates: mirror/rotate/scale about origin, then translate
                Point2D orig = op.getPoint();
                if (orig != null) {
                    Point2D transformed = new Point2D.Double();
                    blockTransform.transform(orig, transformed);

                    // Transform interpolation (I,J) offset vector — rotation/mirror/scale only
                    Point2D interpPoint = op.getInterpolationPoint();
                    Point2D transformedInterp = null;
                    if (interpPoint != null) {
                        transformedInterp = new Point2D.Double();
                        blockTransform.deltaTransform(interpPoint, transformedInterp);
                    }

                    boolean clockwise = op.isClockwise();
                    if (flipArcDir && op.getType() == DrawingOperation.Type.DRAW
                            && interpPoint != null) {
                        clockwise = !clockwise;
                    }

                    result.add(new DrawingOperation(
                        op.getType(), op.getApertureId(),
                        new Point2D.Double(transformed.getX() + baseDx,
                                           transformed.getY() + baseDy),
                        op.getPolarity(), op.getMirroring(),
                        op.getRotation(), op.getScaling(),
                        transformedInterp, clockwise
                    ));
                }
            } else if (obj instanceof RegionPath) {
                RegionPath rp = (RegionPath) obj;
                // Compose the block transform with the translation
                AffineTransform combined = new AffineTransform();
                combined.translate(baseDx, baseDy);
                combined.concatenate(blockTransform);
                Path2D.Double transformedPath = new Path2D.Double(rp.getPath(), combined);
                result.add(new RegionPath(transformedPath, rp.getPolarity(),
                    rp.getMirroring(), rp.getRotation(), rp.getScaling()));
            } else if (obj instanceof BlockOperation) {
                BlockOperation block = (BlockOperation) obj;
                int rX = block.getRepeatX() != null ? block.getRepeatX() : 1;
                int rY = block.getRepeatY() != null ? block.getRepeatY() : 1;
                double stepI = block.getOffsetI() != null ? block.getOffsetI() : 0;
                double stepJ = block.getOffsetJ() != null ? block.getOffsetJ() : 0;
                for (int y = 0; y < rY; y++) {
                    for (int x = 0; x < rX; x++) {
                        flattenTopLevel(block.getOperations(), result,
                            baseDx + x * stepI, baseDy + y * stepJ,
                            blockTransform, flipArcDir);
                    }
                }
            }
            // BlockAperture is an Aperture, not in this list — handled via renderAperture()
        }
    }

    /**
     * Build an AffineTransform that applies mirroring → rotation → scaling
     * (in that order on coordinates) about the origin.
     */
    private static AffineTransform buildBlockTransform(Mirror mirroring,
                                                       Double rotation,
                                                       Double scaling) {
        AffineTransform t = new AffineTransform();
        // Last-applied-first ordering: scale, then rotate, then mirror
        if (scaling != null && scaling != 1.0) {
            t.scale(scaling, scaling);
        }
        if (rotation != null && rotation != 0.0) {
            t.rotate(Math.toRadians(rotation));
        }
        if (mirroring != null && mirroring != Mirror.NONE) {
            switch (mirroring) {
                case X:  t.scale(-1,  1); break;
                case Y:  t.scale( 1, -1); break;
                case XY: t.scale(-1, -1); break;
                default: break;
            }
        }
        return t;
    }

    /**
     * A single mirror axis reverses handedness, so CW arcs become CCW and vice-versa.
     * Two mirrors (XY) cancel out and preserve the original direction.
     */
    private static boolean shouldFlipArcDirection(Mirror mirroring) {
        return mirroring == Mirror.X || mirroring == Mirror.Y;
    }

    /**
     * Push graphics state onto the stack (for block entry)
     */
    public void pushGraphicsState() {
        stateStack.push(new GraphicsState(getCurrentState()));
    }
    
    /**
     * Pop graphics state from the stack (for block exit)
     */
    public void popGraphicsState() {
        if (!stateStack.isEmpty()) {
            GraphicsState restored = stateStack.pop();
            restoreFromState(restored);
        }
    }
    
    /**
     * Capture the current graphics state as a snapshot.
     */
    private GraphicsState getCurrentState() {
        GraphicsState state = new GraphicsState();
        state.currentPoint = this.currentPoint;
        state.currentApertureId = this.currentApertureId;
        state.polarity = this.polarity;
        state.mirroring = this.mirroring;
        state.rotation = this.rotation;
        state.scaling = this.scaling;
        state.plotState = this.plotState;
        return state;
    }
    
    /**
     * Restore graphics state from a saved snapshot.
     */
    private void restoreFromState(GraphicsState state) {
        this.currentPoint = state.currentPoint;
        this.currentApertureId = state.currentApertureId;
        this.polarity = state.polarity;
        this.mirroring = state.mirroring;
        this.rotation = state.rotation;
        this.scaling = state.scaling;
        this.plotState = state.plotState;
    }
    
    /**
     * Check if currently inside a region (G36...G37)
     */
    public boolean isInRegion() {
        return inRegion;
    }
    
    /**
     * Start a region (G36 command)
     */
    public void startRegion() {
        inRegion = true;
        currentRegion = new Path2D.Double();
        regionPolarity = this.polarity;
        regionMirroring = this.mirroring;
        regionRotation = this.rotation;
        regionScaling = this.scaling;
    }
    
    /**
     * Start a new contour inside the current region (D02 within G36…G37).
     * Per the Ucamco spec, each contour starts with D02.  If a previous
     * contour is already open, it is explicitly closed before the new one
     * begins.  This keeps multi-contour regions (e.g. donut shapes) correct.
     */
    public void startContourInRegion(Point2D point) {
        if (currentRegion != null) {
            if (currentRegion.getCurrentPoint() != null) {
                // Close the previously open contour before starting a new one
                currentRegion.closePath();
            }
            currentRegion.moveTo(point.getX(), point.getY());
        }
    }

    /**
     * Add a linear point to the current region path (D01 linear segment inside G36…G37).
     * Always appends a lineTo — the contour must already have been started by
     * {@link #startContourInRegion}.
     */
    public void addPointToRegion(Point2D point) {
        if (currentRegion != null) {
            if (currentRegion.getCurrentPoint() == null) {
                // Defensive fall-back: start implicitly if no D02 was seen first
                currentRegion.moveTo(point.getX(), point.getY());
            } else {
                currentRegion.lineTo(point.getX(), point.getY());
            }
        }
    }
    
    /**
     * Add an arc segment to the current region path.
     * Approximates the arc with multiple line segments for proper curve rendering.
     *
     * @param startPoint   The arc start (current point BEFORE the D01, i.e. from-point)
     * @param endPoint     The arc end (destination from the D01 command)
     * @param centerOffset Relative offset from startPoint to arc center (I, J parameters)
     * @param clockwise    true = G02 (clockwise in Gerber Y-up space), false = G03 (CCW)
     */
    public void addArcToRegion(Point2D startPoint, Point2D endPoint, Point2D centerOffset, boolean clockwise) {
        if (currentRegion == null) {
            return;
        }
        
        // Arc centre = startPoint + centerOffset (offset is relative to startPoint)
        double centerX = startPoint.getX() + centerOffset.getX();
        double centerY = startPoint.getY() + centerOffset.getY();
        
        // Radius = distance from startPoint to centre
        double radius = startPoint.distance(new Point2D.Double(centerX, centerY));
        
        // Angles in Gerber Y-up space (mathematical convention, CCW positive)
        double startAngle = Math.atan2(startPoint.getY() - centerY, startPoint.getX() - centerX);
        double endAngle   = Math.atan2(endPoint.getY()   - centerY, endPoint.getX()   - centerX);
        
        // Compute angular extent respecting G02/G03 direction
        double angularExtent;
        if (clockwise) {
            // G02: CW → decreasing angle → negative extent
            angularExtent = endAngle - startAngle;
            if (angularExtent >= 0) angularExtent -= 2 * Math.PI;
            if (angularExtent == 0) angularExtent = -2 * Math.PI;  // full-circle CW
        } else {
            // G03: CCW → increasing angle → positive extent
            angularExtent = endAngle - startAngle;
            if (angularExtent <= 0) angularExtent += 2 * Math.PI;
            if (angularExtent == 0) angularExtent = 2 * Math.PI;   // full-circle CCW
        }
        
        // Approximate arc with 1-degree line segments for smooth curves
        int segments = Math.max(4, (int) Math.ceil(Math.abs(Math.toDegrees(angularExtent))));
        double angleStep = angularExtent / segments;
        
        // Ensure the contour is open (should always be — D02 came before D01)
        if (currentRegion.getCurrentPoint() == null) {
            currentRegion.moveTo(startPoint.getX(), startPoint.getY());
        }
        
        // Append line segments that approximate the arc
        for (int i = 1; i <= segments; i++) {
            double angle = startAngle + angleStep * i;
            double x = centerX + radius * Math.cos(angle);
            double y = centerY + radius * Math.sin(angle);
            currentRegion.lineTo(x, y);
        }
    }
    
    /**
     * End the current region (G37 command).
     * The region is added to both the regions list (for bounding-box queries)
     * and the current operation scope (to preserve correct render order with other draw ops).
     */
    public void endRegion() {
        if (currentRegion != null) {
            currentRegion.closePath();
            RegionPath region = new RegionPath(
                currentRegion,
                regionPolarity,
                regionMirroring,
                regionRotation,
                regionScaling
            );
            regions.add(region);
            currentOperationScope().add(region);
            currentRegion = null;
            inRegion = false;
        }
    }
    
    /**
     * Get all recorded regions
     */
    public List<RegionPath> getRegions() {
        return new ArrayList<>(regions);
    }

    /**
     * Returns the bounding box of all drawing operations in Gerber coordinate
     * space.  The rectangle encloses every leaf-level coordinate (including
     * aperture extent), recursively expanding Step-and-Repeat blocks and
     * BlockAperture flashes.
     *
     * @return A {@link Rectangle2D.Double} describing the extents, or an
     *         empty rectangle at the origin if the context contains no
     *         geometry.
     */
    public Rectangle2D.Double getBounds() {
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        double[] extents = { minX, maxX, minY, maxY };
        expandBounds(topLevelOperations, 0.0, 0.0, new AffineTransform(), extents);

        minX = extents[0]; maxX = extents[1];
        minY = extents[2]; maxY = extents[3];

        if (minX > maxX || minY > maxY) {
            // No geometry found
            return new Rectangle2D.Double(0, 0, 0, 0);
        }
        return new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY);
    }

    /**
     * Recursively walk items, accumulating coordinate extents into
     * {@code extents} ({@code [minX, maxX, minY, maxY]}).
     *
     * <p>Tracks the pen position so that arc DRAW operations contribute
     * their full swept path (not just endpoints) to the bounds.
     * Each aperture type reports its own geometry via {@link Aperture#getBounds()}
     * and {@link Aperture#getStrokeWidth()} — no instanceof dispatch needed here.</p>
     */
    private void expandBounds(List<Object> items, double dx, double dy,
                              AffineTransform blockTransform, double[] extents) {
        // Pen position in output space — null until the first MOVE or DRAW
        Point2D.Double penPos = null;

        for (Object item : items) {
            if (item instanceof DrawingOperation) {
                DrawingOperation op = (DrawingOperation) item;
                if (op.getPoint() == null) continue;

                Point2D transformed = new Point2D.Double();
                blockTransform.transform(op.getPoint(), transformed);
                double x = transformed.getX() + dx;
                double y = transformed.getY() + dy;

                Aperture aperture = getAperture(op.getApertureId());

                // FLASH: stamp the aperture's local bounds at the flash point
                if (op.getType() == DrawingOperation.Type.FLASH) {
                    if (aperture instanceof BlockAperture) {
                        // Block aperture bounds require context; recurse into its operations
                        AffineTransform inner = buildBlockTransform(
                                op.getMirroring(), op.getRotation(), op.getScaling());
                        expandBounds(((BlockAperture) aperture).getOperations(),
                                     x, y, inner, extents);
                    } else {
                        Rectangle2D localBounds = (aperture != null) ? aperture.getBounds() : null;
                        if (localBounds != null) {
                            extents[0] = Math.min(extents[0], x + localBounds.getMinX());
                            extents[1] = Math.max(extents[1], x + localBounds.getMaxX());
                            extents[2] = Math.min(extents[2], y + localBounds.getMinY());
                            extents[3] = Math.max(extents[3], y + localBounds.getMaxY());
                        } else {
                            expandPointExtent(x, y, 0, extents);
                        }
                    }
                    penPos = new Point2D.Double(x, y);
                    continue;
                }

                // DRAW: stroke path — half-width comes from the aperture itself
                double strokeRadius = (aperture != null) ? aperture.getStrokeWidth() / 2.0 : 0.0;

                if (op.getType() == DrawingOperation.Type.DRAW
                        && op.getInterpolationPoint() != null && penPos != null) {
                    // Arc DRAW → full swept-arc bounding box
                    Point2D transformedInterp = new Point2D.Double();
                    blockTransform.deltaTransform(op.getInterpolationPoint(), transformedInterp);
                    expandArcBounds(penPos, new Point2D.Double(x, y),
                                    transformedInterp, op.isClockwise(),
                                    strokeRadius, extents);
                } else if (op.getType() == DrawingOperation.Type.DRAW) {
                    // Linear DRAW: expand at each endpoint by stroke half-width
                    expandPointExtent(x, y, strokeRadius, extents);
                    if (penPos != null) {
                        expandPointExtent(penPos.x, penPos.y, strokeRadius, extents);
                    }
                }
                // MOVE: update penPos only, no drawing

                penPos = new Point2D.Double(x, y);

            } else if (item instanceof RegionPath) {
                RegionPath region = (RegionPath) item;
                AffineTransform combined = new AffineTransform();
                combined.translate(dx, dy);
                combined.concatenate(blockTransform);
                PathIterator pi = region.getPath().getPathIterator(combined);
                double[] coords = new double[6];
                while (!pi.isDone()) {
                    int type = pi.currentSegment(coords);
                    if (type != PathIterator.SEG_CLOSE) {
                        extents[0] = Math.min(extents[0], coords[0]);
                        extents[1] = Math.max(extents[1], coords[0]);
                        extents[2] = Math.min(extents[2], coords[1]);
                        extents[3] = Math.max(extents[3], coords[1]);
                    }
                    pi.next();
                }
                penPos = null; // pen position undefined after a region

            } else if (item instanceof BlockOperation) {
                BlockOperation block = (BlockOperation) item;
                int rX = block.getRepeatX() != null ? block.getRepeatX() : 1;
                int rY = block.getRepeatY() != null ? block.getRepeatY() : 1;
                double stepI = block.getOffsetI() != null ? block.getOffsetI() : 0;
                double stepJ = block.getOffsetJ() != null ? block.getOffsetJ() : 0;
                for (int iy = 0; iy < rY; iy++) {
                    for (int ix = 0; ix < rX; ix++) {
                        expandBounds(block.getOperations(),
                                     dx + ix * stepI, dy + iy * stepJ,
                                     blockTransform, extents);
                    }
                }
                penPos = null; // pen position undefined after a block
            }
        }
    }

    /** Expand extents by a point ± radius. */
    private static void expandPointExtent(double x, double y, double r,
                                          double[] extents) {
        extents[0] = Math.min(extents[0], x - r);
        extents[1] = Math.max(extents[1], x + r);
        extents[2] = Math.min(extents[2], y - r);
        extents[3] = Math.max(extents[3], y + r);
    }

    /**
     * Expand extents to enclose a circular arc (including stroke half-width).
     *
     * <p>The arc extremes occur at the start/end points and at any cardinal
     * angles (0°, 90°, 180°, 270°) that fall within the swept arc.</p>
     */
    private static void expandArcBounds(Point2D start, Point2D end,
                                        Point2D centerOffset,
                                        boolean clockwise,
                                        double strokeRadius,
                                        double[] extents) {
        double cx = start.getX() + centerOffset.getX();
        double cy = start.getY() + centerOffset.getY();
        double radius = start.distance(cx, cy);

        // Always include start and end with stroke
        expandPointExtent(start.getX(), start.getY(), strokeRadius, extents);
        expandPointExtent(end.getX(), end.getY(), strokeRadius, extents);

        double startAngle = Math.atan2(start.getY() - cy, start.getX() - cx);
        double endAngle   = Math.atan2(end.getY()   - cy, end.getX()   - cx);

        // Full circle when start ≈ end
        boolean fullCircle =
                start.distanceSq(end.getX(), end.getY()) < 1e-12;

        // Cardinal directions: 0° → +X, 90° → +Y, 180° → −X, 270° → −Y
        double[] cardinals = { 0, Math.PI / 2, Math.PI, -Math.PI / 2 };
        double[][] offsets  = {
            { radius, 0 }, { 0, radius }, { -radius, 0 }, { 0, -radius }
        };

        for (int i = 0; i < 4; i++) {
            if (fullCircle || angleInArc(cardinals[i], startAngle,
                                         endAngle, clockwise)) {
                expandPointExtent(cx + offsets[i][0], cy + offsets[i][1],
                                  strokeRadius, extents);
            }
        }
    }

    /**
     * Test whether {@code angle} lies within the arc swept from
     * {@code startAngle} to {@code endAngle}.
     *
     * @param clockwise true = CW (G02, decreasing angle),
     *                  false = CCW (G03, increasing angle)
     */
    private static boolean angleInArc(double angle, double startAngle,
                                      double endAngle, boolean clockwise) {
        angle      = normalizeAngle(angle);
        startAngle = normalizeAngle(startAngle);
        endAngle   = normalizeAngle(endAngle);

        if (clockwise) {
            // CW sweep: angles decrease from start to end
            if (startAngle >= endAngle) {
                return angle <= startAngle && angle >= endAngle;
            } else {
                return angle <= startAngle || angle >= endAngle;
            }
        } else {
            // CCW sweep: angles increase from start to end
            if (endAngle >= startAngle) {
                return angle >= startAngle && angle <= endAngle;
            } else {
                return angle >= startAngle || angle <= endAngle;
            }
        }
    }

    /** Normalize an angle to [0, 2π). */
    private static double normalizeAngle(double a) {
        a = a % (2 * Math.PI);
        if (a < 0) a += 2 * Math.PI;
        return a;
    }

    /**
     * Render this context to a GerberOutputTarget (visitor pattern).
     * Entry point: renders all top-level operations with zero offset.
     */
    public void render(GerberOutputTarget target) {
        renderItems(topLevelOperations, 0.0, 0.0, target);
    }

    /**
     * Render a list of items (DrawingOperation, RegionPath, BlockOperation) to the target,
     * applying a coordinate offset (dx, dy) to every position.  This allows AB block
     * apertures to be "stamped" at their flash location by passing the flash coordinates
     * as the offset when replaying the block's operation list.
     *
     * The offset accumulates recursively: flashing a block that itself flashes another
     * block adds the offsets together automatically.
     */
    private void renderItems(List<Object> items, double dx, double dy, GerberOutputTarget target) {
        renderItems(items, dx, dy, target, null, null, null);
    }

    /**
     * Render items with an outer block-aperture transformation.
     * When a block aperture is flashed with LM / LR / LS, those parameters are
     * forwarded here so that every inner coordinate is mirrored, rotated, and
     * scaled about the block's origin before being translated to the flash
     * position.
     */
    private void renderItems(List<Object> items, double dx, double dy,
                             GerberOutputTarget target,
                             Mirror outerMirroring, Double outerRotation, Double outerScaling) {

        AffineTransform blockTransform = buildBlockTransform(outerMirroring, outerRotation, outerScaling);
        boolean flipArcDirection = shouldFlipArcDirection(outerMirroring);

        // Flatten in source order (expands SR repetitions)
        List<Object> allItems = new ArrayList<>();
        flattenTopLevel(items, allItems, dx, dy, blockTransform, flipArcDirection);

        // Accumulated linear path and the polarity it was started under
        Path2D.Double currentPath = new Path2D.Double();
        String lastApertureId = null;
        Polarity currentPathPolarity = Polarity.DARK;

        // Independent pen position during rendering — starts at the offset origin
        Point2D renderCurrentPoint = new Point2D.Double(dx, dy);

        for (Object item : allItems) {

            // ── Region (G36…G37) ─────────────────────────────────────────
            if (item instanceof RegionPath) {
                flushPath(currentPath, lastApertureId, currentPathPolarity, target);
                currentPath = new Path2D.Double();
                lastApertureId = null;

                RegionPath region = (RegionPath) item;
                target.setTransformation(region.getRotation(), region.getScaling(), region.getMirroring());
                target.drawRegion(region.getPath(), region.getPolarity());
                continue;
            }

            if (!(item instanceof DrawingOperation)) continue;
            DrawingOperation op = (DrawingOperation) item;

            if (op.getApertureId() == null) continue;
            Aperture aperture = getAperture(op.getApertureId());
            if (aperture == null) continue;

            // Offset the operation's stored coordinate by (dx, dy)
            Point2D rawPoint = op.getPoint();
            if (rawPoint == null) continue;
            Point2D point = new Point2D.Double(rawPoint.getX(), rawPoint.getY());

            target.setTransformation(op.getRotation(), op.getScaling(), op.getMirroring());

            switch (op.getType()) {

                case FLASH:
                    flushPath(currentPath, lastApertureId, currentPathPolarity, target);
                    currentPath = new Path2D.Double();
                    lastApertureId = null;

                    if (aperture instanceof BlockAperture) {
                        // Replay the block's operations at the flash position,
                        // applying the flash operation's LM / LR / LS transformations
                        // to every inner coordinate about the block's origin.
                        BlockAperture block = (BlockAperture) aperture;
                        renderItems(block.getOperations(), point.getX(), point.getY(), target,
                                    op.getMirroring(), op.getRotation(), op.getScaling());
                    } else {
                        renderAperture(aperture, point, target, op.getPolarity());
                    }
                    renderCurrentPoint = new Point2D.Double(point.getX(), point.getY());
                    break;

                case DRAW:
                    if (op.getInterpolationPoint() != null) {
                        // Arc segment
                        flushPath(currentPath, lastApertureId, currentPathPolarity, target);
                        currentPath = new Path2D.Double();
                        lastApertureId = null;

                        target.drawArc(
                            new Point2D.Double(renderCurrentPoint.getX(), renderCurrentPoint.getY()),
                            point,
                            op.getInterpolationPoint(),
                            aperture,
                            op.getPolarity(),
                            op.isClockwise()
                        );
                        renderCurrentPoint = new Point2D.Double(point.getX(), point.getY());
                    } else {
                        // Linear segment — accumulate into current path
                        if (currentPath.getCurrentPoint() == null) {
                            currentPath.moveTo(renderCurrentPoint.getX(), renderCurrentPoint.getY());
                            currentPathPolarity = op.getPolarity();
                        }
                        currentPath.lineTo(point.getX(), point.getY());
                        renderCurrentPoint = new Point2D.Double(point.getX(), point.getY());
                        lastApertureId = op.getApertureId();
                    }
                    break;

                case MOVE:
                    flushPath(currentPath, lastApertureId, currentPathPolarity, target);
                    currentPath = new Path2D.Double();
                    currentPath.moveTo(point.getX(), point.getY());
                    currentPathPolarity = op.getPolarity();
                    renderCurrentPoint = new Point2D.Double(point.getX(), point.getY());
                    lastApertureId = op.getApertureId();
                    break;
            }
        }

        // Flush any remaining accumulated path
        flushPath(currentPath, lastApertureId, currentPathPolarity, target);
        target.clearTransformation();
    }

    /** Flush the accumulated linear path to the target, then reset it. */
    private void flushPath(Path2D.Double path, String apertureId,
                           Polarity polarity, GerberOutputTarget target) {
        if (path.getCurrentPoint() != null && apertureId != null) {
            Aperture aperture = getAperture(apertureId);
            if (aperture != null) {
                target.drawPath(path, aperture, polarity);
            }
        }
    }

    /**
     * Helper method to render a standard aperture shape (flash operation).
     * Renders the aperture body, then renders the hole (if any) as CLEAR.
     */
    private void renderAperture(Aperture aperture, Point2D point,
                                GerberOutputTarget target, Polarity polarity) {
        if (aperture instanceof CircleAperture) {
            CircleAperture circle = (CircleAperture) aperture;
            target.drawCircle(point, circle.getDiameter(), 0.0, polarity);
            // Aperture hole
            if (circle.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, circle.getHoleDiameter(), 0.0, clear);
            }
        } else if (aperture instanceof RectangleAperture) {
            RectangleAperture rect = (RectangleAperture) aperture;
            target.drawRectangle(point, rect.getWidth(), rect.getHeight(), 0.0, polarity);
            if (rect.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, rect.getHoleDiameter(), 0.0, clear);
            }
        } else if (aperture instanceof ObroundAperture) {
            ObroundAperture obround = (ObroundAperture) aperture;
            target.drawObround(point, obround.getWidth(), obround.getHeight(), 0.0, polarity);
            if (obround.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, obround.getHoleDiameter(), 0.0, clear);
            }
        } else if (aperture instanceof PolygonAperture) {
            PolygonAperture polygon = (PolygonAperture) aperture;
            target.drawPolygon(point, polygon.getNumVertices(), polygon.getDiameter(),
                               polygon.getRotation(), polarity);
            if (polygon.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, polygon.getHoleDiameter(), 0.0, clear);
            }
        } else if (aperture instanceof TemplateAperture) {
            TemplateAperture template = (TemplateAperture) aperture;
            MacroApertureRenderer renderer = new MacroApertureRenderer(this);
            renderer.renderMacroAperture(template, point, target, polarity);
        }
    }
}
