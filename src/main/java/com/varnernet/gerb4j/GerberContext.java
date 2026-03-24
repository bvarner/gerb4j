package com.varnernet.gerb4j;

import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Stack;
import com.varnernet.gerb4j.render.DrawingOperation;
import com.varnernet.gerb4j.render.GerberOutputTarget;
import com.varnernet.gerb4j.render.RegionPath;
import com.varnernet.gerb4j.render.BlockOperation;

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

    HashMap<String, Aperture> apertureDictionary;
    HashMap<String, MacroDefinition> macroDictionary;
    
    // Graphics state stack (per Ucamco specification page 15)
    private Stack<GraphicsState> stateStack;
    
    // Track operations and blocks for rendering
    private List<Object> topLevelOperations;  // Can be DrawingOperation, RegionPath, or BlockOperation
    private List<RegionPath> regions = new ArrayList<>();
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
    private Deque<List<Object>> operationScopeStack = new ArrayDeque<>();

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
     * Stores an aperture
     * @param apertureId The aperture ID (e.g., "D10")
     * @param aperture The Aperture to store
     */
    public void addAperture(final String apertureId, final Aperture aperture) {
        apertureDictionary.put(apertureId, aperture);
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
     * Record a completed block operation (SR) into the current scope.
     */
    public void recordBlockOperation(com.varnernet.gerb4j.render.BlockOperation block) {
        currentOperationScope().add(block);
    }
    
    /**
     * Get all recorded top-level operations/blocks
     * @return List of DrawingOperation and BlockOperation objects
     */
    public List<Object> getTopLevelOperations() {
        return new ArrayList<>(topLevelOperations);
    }
    
    /**
     * Get all recorded drawing operations (flat list, no blocks).
     * Used by BoundingBoxCalculator.
     */
    public List<DrawingOperation> getAllOperations() {
        List<DrawingOperation> result = new ArrayList<>();
        flattenOperations(topLevelOperations, result);
        return result;
    }

    private void flattenOperations(List<Object> source, List<DrawingOperation> result) {
        for (Object obj : source) {
            if (obj instanceof DrawingOperation) {
                result.add((DrawingOperation) obj);
            } else if (obj instanceof com.varnernet.gerb4j.render.BlockOperation) {
                com.varnernet.gerb4j.render.BlockOperation block =
                    (com.varnernet.gerb4j.render.BlockOperation) obj;
                int repeatX = block.getRepeatX() != null ? block.getRepeatX() : 1;
                int repeatY = block.getRepeatY() != null ? block.getRepeatY() : 1;
                double offsetI = block.getOffsetI() != null ? block.getOffsetI() : 0;
                double offsetJ = block.getOffsetJ() != null ? block.getOffsetJ() : 0;
                for (int y = 0; y < repeatY; y++) {
                    for (int x = 0; x < repeatX; x++) {
                        double ox = x * offsetI;
                        double oy = y * offsetJ;
                        for (Object inner : block.getOperations()) {
                            if (inner instanceof DrawingOperation) {
                                DrawingOperation op = (DrawingOperation) inner;
                                result.add(new DrawingOperation(
                                    op.getType(), op.getApertureId(),
                                    new Point2D.Double(op.getPoint().getX() + ox,
                                                       op.getPoint().getY() + oy),
                                    op.getPolarity(), op.getMirroring(),
                                    op.getRotation(), op.getScaling(),
                                    op.getInterpolationPoint(), op.isClockwise()
                                ));
                            }
                        }
                    }
                }
            }
            // RegionPath and BlockAperture: skip for bounding-box flattening
        }
    }

    /**
     * Flatten source items into result, expanding SR BlockOperations by translating
     * each repetition's DrawingOperations and RegionPaths.
     * AB blocks (BlockAperture) are handled at render time via recursive renderItems().
     */
    private void flattenTopLevel(List<Object> source, List<Object> result,
                                  double baseDx, double baseDy) {
        for (Object obj : source) {
            if (obj instanceof DrawingOperation) {
                DrawingOperation op = (DrawingOperation) obj;
                // Translate coordinates by the current offset
                Point2D orig = op.getPoint();
                if (orig != null) {
                    result.add(new DrawingOperation(
                        op.getType(), op.getApertureId(),
                        new Point2D.Double(orig.getX() + baseDx, orig.getY() + baseDy),
                        op.getPolarity(), op.getMirroring(),
                        op.getRotation(), op.getScaling(),
                        op.getInterpolationPoint(), op.isClockwise()
                    ));
                }
            } else if (obj instanceof RegionPath) {
                if (baseDx == 0.0 && baseDy == 0.0) {
                    result.add(obj);
                } else {
                    // Translate region path
                    RegionPath rp = (RegionPath) obj;
                    Path2D.Double translated = new Path2D.Double(
                        rp.getPath(), AffineTransform.getTranslateInstance(baseDx, baseDy));
                    result.add(new RegionPath(translated, rp.getPolarity(),
                        rp.getMirroring(), rp.getRotation(), rp.getScaling()));
                }
            } else if (obj instanceof com.varnernet.gerb4j.render.BlockOperation) {
                com.varnernet.gerb4j.render.BlockOperation block =
                    (com.varnernet.gerb4j.render.BlockOperation) obj;
                int rX = block.getRepeatX() != null ? block.getRepeatX() : 1;
                int rY = block.getRepeatY() != null ? block.getRepeatY() : 1;
                double stepI = block.getOffsetI() != null ? block.getOffsetI() : 0;
                double stepJ = block.getOffsetJ() != null ? block.getOffsetJ() : 0;
                for (int y = 0; y < rY; y++) {
                    for (int x = 0; x < rX; x++) {
                        flattenTopLevel(block.getOperations(), result,
                            baseDx + x * stepI, baseDy + y * stepJ);
                    }
                }
            }
            // BlockAperture is an Aperture, not in this list — handled via renderAperture()
        }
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
     * Get the current graphics state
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
        state.apertureDictionary = new HashMap<>(this.apertureDictionary);
        return state;
    }
    
    /**
     * Restore graphics state from a saved state
     */
    private void restoreFromState(GraphicsState state) {
        this.currentPoint = state.currentPoint;
        this.currentApertureId = state.currentApertureId;
        this.polarity = state.polarity;
        this.mirroring = state.mirroring;
        this.rotation = state.rotation;
        this.scaling = state.scaling;
        this.plotState = state.plotState;
        this.apertureDictionary = new HashMap<>(state.apertureDictionary);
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

        // Flatten in source order (expands SR repetitions)
        List<Object> allItems = new ArrayList<>();
        flattenTopLevel(items, allItems, dx, dy);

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
                        // Replay the block's operations at the flash position
                        BlockAperture block = (BlockAperture) aperture;
                        renderItems(block.getOperations(), point.getX(), point.getY(), target);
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
            target.drawCircle(point, circle.getDiameter(), polarity);
            // Aperture hole
            if (circle.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, circle.getHoleDiameter(), clear);
            }
        } else if (aperture instanceof RectangleAperture) {
            RectangleAperture rect = (RectangleAperture) aperture;
            target.drawRectangle(point, rect.getWidth(), rect.getHeight(), polarity);
            if (rect.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, rect.getHoleDiameter(), clear);
            }
        } else if (aperture instanceof ObroundAperture) {
            ObroundAperture obround = (ObroundAperture) aperture;
            target.drawObround(point, obround.getWidth(), obround.getHeight(), polarity);
            if (obround.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, obround.getHoleDiameter(), clear);
            }
        } else if (aperture instanceof PolygonAperture) {
            PolygonAperture polygon = (PolygonAperture) aperture;
            target.drawPolygon(point, polygon.getNumVertices(), polygon.getDiameter(),
                               polygon.getRotation(), polarity);
            if (polygon.getHoleDiameter() > 0) {
                Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
                target.drawCircle(point, polygon.getHoleDiameter(), clear);
            }
        } else if (aperture instanceof TemplateAperture) {
            TemplateAperture template = (TemplateAperture) aperture;
            MacroApertureRenderer renderer = new MacroApertureRenderer(this);
            renderer.renderMacroAperture(template, point, target, polarity);
        }
    }
}
