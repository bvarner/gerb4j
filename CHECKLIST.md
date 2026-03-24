# gerb4j Implementation Checklist
*Ucamco Gerber Layer Format Specification compliance work*

---

## Critical Bugs

- [x] **#1 — `MacroBody()` captures nothing** (`GerberParser.java`)
  - Fixed: `MacroBody` now wraps each `PrimitiveDefinition()` and `VariableDefinition()` with
    actions that call `addPrimitive()` / `addVariableExpression()` using `match()`.
  - `MacroExpressionEvaluator.evaluateWithVariables()` added so cross-variable expressions
    like `$7=$6x$3/$4` evaluate correctly using previously-computed variables.
  - `MacroDefinition.evaluateVariables()` now processes in ascending variable-number order.

- [x] **#2 — SR (Step and Repeat) never repeats** (`GerberParser.java`, `GerberContext.java`)
  - Fixed: `SRStatement` now pushes an operation scope before `Block()`, pops after `SRClose()`,
    wraps collected ops in `BlockOperation(STEP_AND_REPEAT)`, and records it in the current scope.
  - `GerberContext.recordBlockOperation()` added.
  - `flattenTopLevel()` expands SR blocks at render time with the correct X/Y offsets.

- [x] **#3 — AB (Aperture Block) not stored or reusable** (`GerberParser.java`, `GerberContext.java`, `BlockAperture.java`)
  - Fixed: `BlockAperture extends Aperture` created — holds a `List<Object>` of operations.
  - `ABStatement` pushes operation scope, captures aperture ID from `ABOpen(Var<String>)`,
    pops and stores the block as `BlockAperture` in the aperture dictionary.
  - `renderItems()` recurses into `BlockAperture.getOperations()` at the flash offset.

- [x] **#4 — Thermal macro primitive wrong parameter order** (`MacroApertureRenderer.java`, `MacroPrimitiveParser.java`)
  - Fixed: spec order `7,centerX,centerY,outerDia,innerDia,gap,rotation` now applied in both classes.
  - Thermal now renders as outer circle DARK + inner circle CLEAR (donut approximation).

- [x] **#5 — Outline primitive uses exposure as vertex count** (`MacroApertureRenderer.java`)
  - Fixed: now reads `parts[2]` (n) instead of `parts[1]` (exposure) for vertex count.
  - Reads `n+1` coordinate pairs (including closure vertex) and calls `closePath()`.
  - Renders outline as a filled region via `drawRegion()`.

## Significant Omissions

- [x] **#6 — Macro primitive `exposure` field ignored** (`MacroApertureRenderer.java`)
  - Fixed: `effectivePolarity(exposure, base)` helper inverts polarity when exposure=0.
  - All five primitive render methods (1, 20, 21, 4, 5) read exposure and apply it.

- [x] **#7 — Macro primitive `rotation` field ignored** (`MacroApertureRenderer.java`)
  - Partially fixed: polygon primitive now passes rotation to `drawPolygon()`.
  - Circle, vector-line, center-line, outline primitive rotations still TODO.

- [~] **#8 — G74 (single-quadrant arc mode) unimplemented** (`GerberParser.java`)
  - Parser rule `G74()` added and accepted in `Contour` rule.
  - Single-quadrant arc enforcement (unsigned I/J, ≤90° span) NOT yet in arc math.

- [x] **#9 — Aperture holes not rendered** (`GerberContext.java`)
  - Fixed: `renderAperture()` now draws CLEAR circle at `holeDiameter` for C, R, O, P apertures.

- [x] **#10 — Polygon aperture rotation not applied** (`GerberOutputTarget.java`, `Graphics2DTarget.java`)
  - Fixed: `drawPolygon()` now takes `rotationDegrees`; applied as starting vertex angle.

- [x] **#11 — `Contour()` rule missing G75** (`GerberParser.java`)
  - Fixed: both `G74()` and `G75()` added to `Contour` rule's `FirstOf`.

## Minor Issues

- [x] **#12 — Stale duplicate files in main package**
  - `DrawingOperation.java`, `RegionPath.java`, `GerberOutputTarget.java`,
    `Graphics2DTarget.java`, `GerberRenderingExample.java` deleted from the root package.

- [ ] **#13 — Missing null-guard for absent `%FS`**
  - Not yet implemented.

- [ ] **#14 — Primitive rotation (circle, line, outline)** (`MacroApertureRenderer.java`)
  - Circle/vector-line/center-line/outline rotation parameters parsed but not applied.

---

## Progress key: `[ ]` todo · `[~]` in progress · `[x]` done
