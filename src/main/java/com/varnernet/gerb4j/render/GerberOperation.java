package com.varnernet.gerb4j.render;

/**
 * Marker sealed interface for all operations that can be recorded into a Gerber
 * operation list and later replayed for rendering or bounds computation.
 *
 * <p>Replacing the raw {@code List<Object>} with {@code List<GerberOperation>}
 * provides compile-time safety: only {@link DrawingOperation}, {@link RegionPath},
 * and {@link BlockOperation} can appear in an operation list.</p>
 */
public sealed interface GerberOperation permits DrawingOperation, RegionPath, BlockOperation {
}

