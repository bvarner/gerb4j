package com.varnernet.gerb4j;

/**
 * Represents the plot state in the Gerber rendering pipeline.
 * 
 * Per Ucamco specification, the plot state determines how D01/D02 operations work:
 * - LINEAR (G01): Linear interpolation between points
 * - ARC_CLOCKWISE (G02): Clockwise arc interpolation  
 * - ARC_COUNTERCLOCKWISE (G03): Counter-clockwise arc interpolation
 * - MOVE: No plotting (D02 operation)
 */
public enum PlotState {
    MOVE,                    // No plotting (D02)
    LINEAR,                  // G01 - Linear interpolation
    ARC_CLOCKWISE,           // G02 - Clockwise arc
    ARC_COUNTERCLOCKWISE     // G03 - Counter-clockwise arc
}

