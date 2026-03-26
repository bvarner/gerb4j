# Ucamco Gerber X3 Specification Compliance Checklist — gerb4j

Reference: *The Gerber Layer Format Specification — Revision 2024.05*
(Ucamco NV, formerly Ucamco GmbH)

This document lists every known gap between the current gerb4j implementation
and the Ucamco specification.  Items are grouped by spec section and ordered
by estimated impact.  Each item is actionable as a checkbox.

---

## Legend

- ☐ — Not started
- 🔶 — Partially implemented / known limitation
- ✅ — Complete (listed for reference only)

---

## 1. Rendering Bugs (incorrect output for valid input)

### 1.1 Obround corner radius is half the required value
**Severity: Bug — visually wrong**
**File:** `Graphics2DTarget.drawObround()`

`RoundRectangle2D(x, y, w, h, arcw, arch)` interprets `arcw`/`arch` as the
**full width and height** of the corner arc section.  For a true obround
(stadium shape) the arc at each end is a semicircle whose diameter equals the
short side: `arcw = arch = min(scaledWidth, scaledHeight)`.

The current code passes `min(scaledWidth, scaledHeight) / 2.0`, producing
corners that are only quarter-circles — noticeably less rounded than spec.

- [✅] Change `cornerRadius` calculation to `min(scaledWidth, scaledHeight)`
      (drop the `/ 2.0`).
- [✅] Add a visual regression test for an obround flash.

### 1.2 Macro primitive 20 (Vector Line) renders with round end caps
**Severity: Bug — visually wrong**
**File:** `VectorLineMacroPrimitive.render()`

Per spec §4.5.1.5, primitive 20 is a filled rectangle (square ends), not a
stroked path with round caps.  The current implementation creates a
`Path2D.Double` and passes it to `drawPath()` with a `CircleAperture`, which
renders via `BasicStroke(CAP_ROUND)` — giving semicircular ends.

- [✅] Re-implement as a filled rectangle outline (four rotated corner points)
      rendered via `target.drawRegion()`, identical to `CenterLineMacroPrimitive`.
- [✅] Remove the `CircleAperture` dependency from this class.

### 1.3 Thermal primitive (type 7) gap cutouts not rendered
**Severity: Bug — incomplete rendering**
**File:** `ThermalMacroPrimitive.render()`

The outer and inner circles are drawn, but the four cross-shaped gap cutouts
defined by `gapThickness` and `rotation` are missing.  This produces a solid
annulus instead of a thermal relief.

- [✅] Render four rectangular CLEAR cutouts rotated by the specified angle,
      clipped to the annular ring.
- [✅] Add a test with a known thermal-relief Gerber file.

---

## 2. Missing Spec Compliance (valid input not handled or silently ignored)

### 2.1 G74 single-quadrant arc mode not enforced
**Spec:** §4.7.2 — Single Quadrant mode
**File:** `GerberParser.java` (G74 rule), `GerberContext.java`

G74 is parsed and accepted, but the arc math always uses multi-quadrant mode
(G75).  In single-quadrant mode, arcs may not exceed 90° and the I/J signs
carry quadrant information.  Older files (pre-X2) rely on this.

- [✅] Track the current quadrant mode in `GerberContext` (G74 vs G75).
- [✅] In `addArcToRegion()` and the render pipeline, when G74 is active:
      - Clamp arc extent to ≤ 90°.
      - Use I/J sign to select the correct quadrant.
- [✅] Add test cases with single-quadrant arcs.

### 2.2 Attributes (TF, TA, TO, TD) parsed but not stored
**Spec:** §5 — Attributes
**Files:** `GerberParser.java`, `GerberContext.java`

The parser correctly consumes all four attribute commands, but discards
the values.  No attribute dictionary exists in `GerberContext`.

- [✅] Add `fileAttributes`, `apertureAttributes`, and `objectAttributes`
      maps to `GerberContext`.
- [✅] Populate them from `TF`, `TA`, `TO` actions; clear via `TD`.
- [✅] Attach snapshot of `apertureAttributes` to each aperture at AD time
      (per spec: "the AD command … attaches the aperture attributes at that
      moment in the attribute dictionary to it").
- [✅] Expose attribute accessors for downstream consumers
      (e.g. `getFileAttribute(".FileFunction")`).

### 2.3 Rectangle / Obround apertures used for D01 linear draws
**Spec:** §4.8.4 — Draw with non-circular aperture

When a rectangle or obround aperture is the current aperture during a D01
(linear interpolation), the pen cross-section is that shape — the stroke is
not round.  The Gerber spec explicitly permits this for PCB trace routing.

Currently only `CircleAperture` overrides `getStrokeWidth()`.  Rectangle and
obround apertures fall through to the base-class default of `0.0` (hairline),
and `drawPath()` always uses `CAP_ROUND`.

- [✅] Have `RectangleAperture` override `getStrokeWidth()` (use `min(xSize, ySize)`
      or `max(xSize, ySize)` depending on axis, or pass the full aperture to the
      stroke builder).
- [✅] Modify `Graphics2DTarget.drawPath()` to inspect the aperture type and
      choose `CAP_SQUARE` / `CAP_BUTT` or custom `Shape`-based stroke when
      the aperture is not circular.
- [✅] Alternatively, flatten each D01 segment into a filled region whose
      outline is the swept aperture shape (the fully correct solution).
      **Implemented:** `Graphics2DTarget.drawPath()` now detects non-circular
      apertures via `Aperture.getApertureShape()` and computes the exact
      Minkowski sum (convex hull of the aperture vertices translated to both
      segment endpoints) for each line segment, filling the result as a region.
      Arcs with non-circular apertures are handled by discretising the arc
      into line segments via `ArcGeometry.approximationSegments()`.
      `RectangleAperture` and `ObroundAperture` override `getApertureShape()`;
      `CircleAperture` returns `null` to retain the efficient `BasicStroke`
      fallback.  Added `SweptRegionRenderingTest` (13 tests).

### 2.4 D01 linear draws with non-circle aperture: stroke shape
**Spec:** §4.8.4

Even for `CircleAperture`, the `BasicStroke(CAP_ROUND, JOIN_ROUND)` is only
correct for isolated segments.  When consecutive D01 segments share vertices,
the Gerber spec produces miter/bevel joins — `JOIN_ROUND` can over-fill at
sharp corners.  This is cosmetically minor but technically non-compliant for
certain board edge geometries.

- [✅] Evaluate whether `JOIN_MITER` with a sensible limit or `JOIN_BEVEL`
      better matches the spec for multi-segment paths.
- [✅] Add a visual test with acute-angle trace segments.

### 2.5 Step-and-Repeat (SR) not supported inside regions
**Spec:** §4.10

The `Block()` rule (used inside AB and SR) does not include `SRStatement` as
an alternative.  Nested SR blocks are valid per spec.

- [✅] Add `SRStatement` to the `Block()` rule.
- [✅] Verify that nested SR operations flatten correctly in bounds and rendering.

### 2.6 `FormatSpecification` fields are package-private
**File:** `FormatSpecification.java`

`xLeading`, `xTrailing`, `yLeading`, `yTrailing` are package-private (no
modifier).  Tests access them directly.  While the class works, it violates
encapsulation and the pattern established elsewhere.

- [N/A] ~~Make fields `private final`; add getters.~~
      Package-private visibility is intentional — fields are primitives set
      once at construction, with no invariant to protect.  Getters would add
      code burden with no safety benefit.
- [N/A] ~~Update tests (`GerberParserTest`) to use getters.~~

---

## 3. Defensive / Robustness Gaps

### 3.1 Missing `FS` or `MO` before coordinate commands
**Spec:** §4.1 — "FS must appear before any D command"

If a file omits `%FS…%` or `%MO…%`, the parser will proceed and
`ctx.getFormat()` will be `null`, causing a `NullPointerException` inside
the D01/D02/D03 actions when `ctx.getFormat().getX(…)` is called.

- [✅] Add a null-check or throw a clear `GerberFormatException` with a
      meaningful message ("FS command required before coordinate commands").
- [✅] Same for `MO` if coordinate scaling depends on units.

### 3.2 Aperture flash before any aperture is selected (Dnn not issued)
**Spec:** §4.8 — "An aperture must be selected before it is used"

If D01/D02/D03 is issued before any `Dnn*` command, `currentApertureId` is
`null`.  The rendering pipeline guards against this (`if (op.getApertureId() == null) continue`), but silently skips the operation with no diagnostic.

- [✅] Log a warning when a drawing operation references a null aperture ID.

### 3.3 Undefined aperture reference
If `Dnn*` selects an aperture ID that was never defined by `AD`, the
rendering pipeline silently skips it (`if (aperture == null) continue`).

- [✅] Log a warning when an undefined aperture is selected or referenced.

---

## 4. Specification Features Not Yet Parsed

### 4.1 Deprecated commands for backward compatibility
**Spec:** §8 — Deprecated commands

Many legacy Gerber files contain deprecated commands that the current parser
will fail on.  Supporting these improves real-world compatibility:

- [✅] `G54` — legacy select-aperture prefix (e.g. `G54D10*`).
      Very common in older Gerber files.  Should be treated as equivalent to `Dnn`.
- [✅] `G70` / `G71` — legacy unit commands (imperial / metric).
      Equivalent to `%MOIN*%` / `%MOMM*%`.
- [✅] `G90` / `G91` — legacy absolute / incremental mode.
      G90 (absolute) is the only valid mode; G91 should warn.
- [✅] `M00` / `M01` — legacy program stop / optional stop.
      Should be treated as no-ops or equivalent to M02.
- [✅] `IP` — image polarity (legacy, deprecated in X2).
      Should be parsed and stored if present.
- [✅] `AS` — axis select (legacy, deprecated).
      Rarely seen; parse-and-warn is sufficient.
- [✅] `OF` — offset (legacy, deprecated).
      Parse-and-warn.
- [✅] `MI` — mirror image (legacy, deprecated).
      Parse-and-warn.
- [✅] `SF` — scale factor (legacy, deprecated).
      Parse-and-warn.
- [✅] `IN` — image name (legacy, deprecated).
      Parse-and-warn.
- [✅] `LN` — layer name (legacy, deprecated).
      Parse-and-warn.

### 4.2 Extended command `%…%` general handling
**Spec:** §3.4

The parser currently matches only known `%XX…%` commands.  An unrecognised
extended command will cause a parse failure.  The spec recommends that
unknown extended commands be accepted and ignored (forward compatibility).

- [✅] Add a catch-all rule that consumes `%` … `*%` for any unknown
      extended command and logs a warning.  Negative lookaheads prevent
      the rule from consuming `%AB*%` / `%SR*%` block-close markers.

---

## 5. Rendering Pipeline Gaps

### 5.1 Aperture block (AB) rendering does not restore pen position
**Spec:** §4.11

After flashing an AB block, the current point should remain at the flash
position.  The `renderItems()` recursive call may leave `renderCurrentPt`
at an interior coordinate of the block.

- [✅] Verify that after `renderItems()` returns from an AB block, the
      pen position is restored to the flash point.
      **Already correct:** `renderCurrentPt` is a local variable in
      `renderItems()`, so the recursive call gets its own copy.  Line 658
      explicitly sets it back to the flash point on return.
- [✅] Add a test that flashes an AB block and then draws a line segment.

### 5.2 No polarity compositing (CLEAR does not truly erase)
**Spec:** §4.9 — "Clear polarity creates a 'hole'"

`Graphics2DTarget` implements CLEAR by painting in `clearColor` (white by
default).  This works for single-layer rendering over a white background, but
is not true compositing: CLEAR over another CLEAR produces double-white, and
CLEAR over a colored background is incorrect.

For correct compositing, CLEAR should use `AlphaComposite.CLEAR` or render
to a mask/stencil and composite in a final pass.

- [✅] Evaluate whether `AlphaComposite.CLEAR` or destination-out compositing
      mode is needed for multi-layer overlays.
      **Result:** For single-layer rendering (the current and primary use case),
      the paint-`clearColor` approach is correct — `clearColor` matches the
      background so the visual result is a "hole".  True alpha compositing
      (`AlphaComposite.DST_OUT` with `TYPE_INT_ARGB` buffers) would be needed
      only for multi-layer overlay rendering, which no current consumer does.
      Implementing it would be an API change (callers must supply ARGB images).
- [✅] Document the current single-layer limitation if not fixing now.
      **Documented here.**  When multi-layer compositing is needed, each Gerber
      layer should be rendered to a `TYPE_INT_ARGB` `BufferedImage` and CLEAR
      polarity should use `AlphaComposite.DST_OUT` instead of painting
      `clearColor`.  The `setColor()` method in `Graphics2DTarget` is the
      single choke-point for this change.

---

## 6. Test Coverage Gaps

- [✅] No unit tests for `ArcGeometry` (angles, bounds, segment approximation).
      Added `ArcGeometryTest` — 23 tests covering `normalizeAngle`,
      multi/single-quadrant constructors, `angleInArc`, `expandBounds`,
      and `approximationSegments`.
- [✅] No unit tests for `ApertureTransform` (`toAffineTransform()`,
      `shouldFlipArcDirection()`, `isIdentity()`, `equals`/`hashCode`).
      Added `ApertureTransformTest` — 28 tests covering IDENTITY constant,
      null defaults, geometry (rotation/scale/mirror), arc direction
      flipping, equals/hashCode, and toString.
- [✅] No unit tests for `MacroPrimitiveFactory` (parsing each of the 7 primitive
      types, variable substitution, malformed input handling).
      Added `MacroPrimitiveFactoryTest` — 22 tests covering all 7 types,
      variable/parameter substitution, comment skipping, unknown types,
      malformed input resilience, and bounds sanity checks.
- [✅] No unit tests for individual `MacroPrimitive` implementations (`getBounds()`,
      `render()`, exposure/polarity inversion).
      Added `MacroPrimitiveImplTest` — 30 tests using a recording
      `GerberOutputTarget` to verify getBounds geometry, render call
      delegation, flash-offset translation, and exposure/polarity
      inversion for all 6 concrete types (Circle, VectorLine, CenterLine,
      Outline, Polygon, Thermal) plus AbstractMacroPrimitive helpers.
- [ ] No visual regression tests comparing rendered PNGs against known-good
      reference images (pixel-diff or perceptual-hash based).
- [✅] No negative tests for malformed Gerber input (missing FS, invalid aperture
      ID, unclosed region, etc.).
      Added `MalformedInputTest` — 13 characterization tests verifying
      no-crash behaviour for empty input, garbage, missing M02, unclosed
      regions/commands, invalid aperture IDs, bad format digits, invalid
      units, and duplicate FS commands.  Documents that the lenient PEG
      grammar + unknown-extended-command catch-all gracefully absorbs many
      malformed inputs rather than rejecting them.

---

## Summary

| Category | ✅ Done | ☐ Open | N/A | Total items |
|----------|---------|--------|-----|-------------|
| Rendering Bugs | 6 | 0 | — | 6 |
| Missing Spec Compliance | 13 | 0 | 2 | 15 |
| Defensive / Robustness | 5 | 0 | — | 5 |
| Unparsed Spec Features | 12 | 0 | — | 12 |
| Rendering Pipeline Gaps | 4 | 0 | — | 4 |
| Test Coverage | 5 | 1 | — | 6 |
| **Total** | **45** | **1** | **2** | **48** |

