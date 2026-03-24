# OOP Assessment & Refactoring Checklist — gerb4j

## Summary

The codebase has a well-defined aperture hierarchy and a clean parser, but rendering
behavior, transform logic, and bounds computation had accumulated in `GerberContext`
rather than being distributed to the objects that own the data.  Below is the
updated checklist reflecting completed work, standing decisions, and remaining tasks.

---

## 1. Aperture Should Own Its Own Rendering (the `renderAperture` instanceof chain)

**Status: ✅ DONE**

- `Aperture.render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity)` added as a
  concrete (non-abstract) method with a no-op default — `BlockAperture` renders via the orchestration
  path, not via `render()`.
- `CircleAperture`, `RectangleAperture`, `ObroundAperture`, `PolygonAperture`, and `TemplateAperture`
  all override `render()`.
- `GerberContext.renderAperture()` instanceof cascade eliminated; replaced by a single
  `aperture.render(point, target, polarity)` call.
- `invertPolarity()` helper added to `Aperture` base class.

---

## 2. Aperture Should Own Its Hole Rendering

**Status: ✅ DONE**

- The "draw body, punch CLEAR hole" duplication across four `instanceof` branches is gone.
- Each of the four standard aperture subclasses (Circle, Rectangle, Obround, Polygon) calls
  `target.draw*()` for the body, then `target.drawCircle(... invertPolarity(polarity))` for
  the hole inside its own `render()` — consolidated once per class.

---

## 3. Eliminate `MacroApertureRenderer` as a Standalone Helper

**Status: ✅ DONE**

- `MacroApertureRenderer` no longer accepts a `GerberContext` in its constructor.
- `TemplateAperture.render()` uses its already-stored `MacroDefinition` directly and instantiates
  `MacroApertureRenderer` with a no-arg constructor.
- The renderer is now a pure helper that receives everything it needs as method arguments
  (`macro`, `evaluatedVars`, `parameters`, `flashPoint`, `target`, `polarity`).
- Exception handling in `renderPrimitive()` upgraded from a silent swallow to a logged warning
  on `System.err`.

---

## 4. Unify Macro Primitive Parsing (deduplicate `MacroApertureRenderer` ↔ `MacroPrimitiveParser`)

**Status: ⬜ REMAINING**

`MacroApertureRenderer` and `MacroPrimitiveParser` both:
- Split primitive strings on `,`
- Switch on the type code (`"1"`, `"20"`, `"21"`, `"4"`, `"5"`, `"7"`)
- Parse fields with variable substitution
- Have their own `parseValue()` implementations

**Remaining work:**
- [ ] Create typed primitive value objects (`CirclePrimitive`, `VectorLinePrimitive`, `CenterLinePrimitive`, `OutlinePrimitive`, `PolygonPrimitive`, `ThermalPrimitive`) each implementing `getBounds()` and `render(flashPoint, target, polarity)`.
- [ ] Parse primitives once (in a shared parser, or in `MacroDefinition.addPrimitive()`), store typed objects.
- [ ] Remove raw `String` primitive storage from `MacroDefinition` in favour of the typed objects.
- [ ] `MacroPrimitiveParser` and the switch in `MacroApertureRenderer` both collapse into the typed objects.

---

## 5. `GerberContext` God Class Extraction

**Status: ❌ REJECTED — incorrect assessment**

**Decision:**
`GerberContext` is the **domain object** representing a parsed Gerber file.
`getBounds()`, `render()`, `getRegions()`, and the region-building methods are its
*natural behavior*, exactly as a `Document` would `print()` or a `Shape` would report
its `area()`.  Extracting those into stateless helpers (`BoundsCalculator`,
`RenderOrchestrator`, `RegionBuilder`) would produce the **anemic domain model**
anti-pattern — stripping behavior from the object that owns the data and scattering
it into procedural utility classes that hold nothing.

The legitimate complexity reductions were achieved through the other items:
- Typed operation lists (`GerberOperation`) eliminated runtime `instanceof` casting noise.
- `ApertureTransform` consolidated mirror/rotation/scaling in one place.
- `ArcGeometry` extracted the repeated arc trigonometry.
- `Aperture.render()` moved aperture-specific rendering into the aperture hierarchy.

`GerberContext` remains the authoritative parse result and the entry point for all
queries and rendering — as intended.

---

## 6. Replace `List<Object>` with a Type-Safe Operation Model

**Status: ✅ DONE**

- `GerberOperation` sealed interface introduced in `com.varnernet.gerb4j.render`,
  permitting `DrawingOperation`, `RegionPath`, and `BlockOperation`.
- All `List<Object>` replaced with `List<GerberOperation>` throughout:
  `BlockAperture`, `BlockOperation`, `GerberContext` (topLevelOperations, scope stack,
  and all internal helpers).
- `GerberParser` updated to work with `List<GerberOperation>` (`popOperationScope()` return type,
  SR and AB block construction).

---

## 7. Centralize Transform / Rotation Model

**Status: ✅ DONE**

- `ApertureTransform` value object created holding `Mirror`, `rotation` (double, degrees), and
  `scaling` (double) with `toAffineTransform()` and `shouldFlipArcDirection()`.
- `IDENTITY` singleton constant provided.
- `DrawingOperation` carries one `ApertureTransform` instead of three separate fields;
  legacy three-field constructors delegate to the primary constructor.
- `RegionPath` likewise holds a single `ApertureTransform`.
- `Graphics2DTarget.setTransformation()` now delegates to `ApertureTransform.toAffineTransform()`,
  eliminating the duplicate composition logic.
- `GerberContext.buildBlockTransform()` and `shouldFlipArcDirection()` removed; both
  replaced by `ApertureTransform` methods.

---

## 8. `GerberOutputTarget` Knows Too Many Aperture Shapes

**Status: ⬜ OPEN (optional)**

The interface still has shape-specific methods: `drawCircle`, `drawRectangle`, `drawObround`,
`drawPolygon`.  Adding a new standard aperture type requires changing the interface and every
implementation.

Options:
- [ ] Have apertures produce a `java.awt.Shape` via `toShape(Point2D center)` and the target
  receives a generic `fillShape(Shape, Polarity)`.
- [ ] Explicit visitor / double-dispatch if output-format fidelity (SVG `<circle>` vs `<rect>`)
  is a goal.

*This is only worth pursuing if a second `GerberOutputTarget` implementation is planned
(e.g. SVG export).  For a single `Graphics2DTarget`, the shape-specific methods are
a reasonable convenience and not worth the churn.*

---

## 9. `DrawingOperation` Is a Mutable Bag of Unrelated State

**Status: ✅ DONE**

- All fields made `final`.
- Graphics-state snapshot consolidated into `ApertureTransform` (plus a separate `Polarity` field).
- Legacy 8- and 9-argument constructors kept for parser call sites; they delegate to the
  primary `(Type, String, Point2D, Polarity, ApertureTransform, Point2D, boolean)` constructor.

---

## 10. `GraphicsState` Uses Public Mutable Fields

**Status: ✅ DONE**

- All fields made `private final`.
- Getters added for all fields (`getCurrentPoint()`, `getCurrentApertureId()`, `getPolarity()`,
  `getMirroring()`, `getRotation()`, `getScaling()`).
- Copy constructor retained; `GerberContext` uses `snapshotState()` / `restoreFromState()` to
  push/pop the stack cleanly.
- Vestigial `plotState` field removed (see Item 13).

---

## 11. `TemplateAperture` Two-Phase Initialization

**Status: 🔶 PARTIALLY DONE**

**Done:**
- Full constructor `TemplateAperture(id, templateName, parameters, macro, evaluatedVariables)`
  added — produces a fully initialised object in one step.
- `render()` implemented directly on `TemplateAperture` using the stored `MacroDefinition`.
- `GerberParser.TemplateCallWithEvaluation` updated to prefer the full constructor.

**Remaining:**
- [ ] Remove the public `setMacro()` / `setEvaluatedVariables()` mutators once all call sites
  use the full constructor. (Currently retained for compatibility.)

---

## 12. Arc Math Is Duplicated in Three Places

**Status: ✅ DONE**

- `ArcGeometry` utility class created in `com.varnernet.gerb4j`.
- Encapsulates: center (X, Y), radius, startAngle, endAngle, angularExtent, clockwise flag.
- `approximationSegments()` and `expandBounds(strokeRadius, extents[])` methods provided.
- `GerberContext.addArcToRegion()` and `expandBounds()` now construct an `ArcGeometry` and
  call its methods, eliminating the duplicate trigonometry.
- The old private helpers `expandArcBounds()`, `angleInArc()`, `normalizeAngle()` in
  `GerberContext` removed.

*Note: `Graphics2DTarget.drawArc()` still contains its own angle computation for the
`Arc2D` screen-space conversion.  This is legitimately different — it must account for
the Y-axis flip applied by the base transform — and is not a true duplicate.*

---

## 13. `PlotState` Enum Appears Redundant with `InterpolationMode`

**Status: ✅ DONE**

- `PlotState` deleted entirely — it was never read after construction.
- `InterpolationMode` promoted to its own public top-level file
  (`com.varnernet.gerb4j.InterpolationMode`), removed from its former hiding place
  as a package-private inner enum inside `GerberContext.java`.

---

## 14. Encapsulate `FormatSpecification` Field Access

**Status: ✅ DONE**

- All `GerberContext` fields (`unit`, `format`, `currentPoint`, `currentApertureId`,
  `polarity`, `mirroring`, `rotation`, `scaling`) made `private`.
- `GerberParser` updated throughout (D01, D02, D03 actions) to use getters:
  `ctx.getFormat()`, `ctx.getCurrentPoint()`, `ctx.getCurrentApertureId()`,
  `ctx.getPolarity()`, `ctx.getMirroring()`, `ctx.getRotation()`, `ctx.getScaling()`.
- Tests that previously accessed fields directly (`ctx.unit`, `ctx.format`) updated to
  use getters.

---

## 15. Minor / Housekeeping

| Item | Status |
|------|--------|
| `GerberContext.hashCode()` override removed (no matching `equals()`) | ✅ DONE |
| `GerberContext.regions` shadow list — kept intentionally so `getRegions()` works without walking the full operation tree; documented in code | ✅ DONE |
| `BlockOperation.getOperations()` now returns a defensive copy (consistent with `BlockAperture`) | ✅ DONE |
| `MacroApertureRenderer.renderPrimitive()` silent exception swallow → logged warning on `System.err` | ✅ DONE |
| Document `ThreadLocal<GerberContext> currentParsingContext` in `GerberParser` | ⬜ REMAINING |

---

## Remaining Work (priority order)

1. **Item 4** — Unify macro primitive parsing into typed primitive objects.
   Highest remaining value: eliminates the parallel `MacroApertureRenderer` /
   `MacroPrimitiveParser` implementations and makes adding new primitive types a
   single-class change.

2. **Item 11 (remainder)** — Remove `setMacro()` / `setEvaluatedVariables()` once all
   parser paths use the full `TemplateAperture` constructor.

3. **Item 15 (remainder)** — Add an explanatory comment to the `ThreadLocal` workaround
   in `GerberParser` describing why it exists and what constraint parboiled's stack
   model imposes.

4. **Item 8** — `GerberOutputTarget` shape decoupling.  Defer until a second output
   target (e.g. SVG) is actually planned; the current shape-specific methods are not
   harmful with a single implementation.
