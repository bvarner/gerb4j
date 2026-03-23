# gerb4j Implementation Status

## Current State
- ✅ **All 77 tests passing**
- ✅ **Core parser working**: FS (format), MO (mode), AD (aperture definition), Dnn (set aperture), LP (polarity), LM (mirror), LR (rotate), LS (scale)
- ✅ **GerberContext**: Tracks format, mode, current point, current aperture, polarity, mirroring, rotation, scaling

## Remaining TODOs

### 1. **Macro Variable Evaluation (GerberParser.java:474)**
   - **Severity**: HIGH - Blocks complex aperture macro support
   - **Location**: `Factor()` rule in macro arithmetic expressions
   - **Details**: 
     - Grammar correctly matches `$1`, `$2`, etc. but doesn't substitute/evaluate them
     - Macro definitions use expressions like `$5=$1/2-$3` where parameters come from AD commands
     - Example: `%AMBOXR*...$5=$1/2-$3*...*%` then `%ADD10BOXR,0.1000X0.0500X0.0200X0.00*%`
   - **Impact**: Prevents custom macro-based apertures from working correctly
   - **Test Files**: `sample_macro.gbr`, `sample_macro_X1.gbr`, `SMD_prim_20.gbr`, `SMD_prim_21.gbr`

### 2. **D01/D02/D03 Drawing Command Implementation (GerberParser.java:115, 132, 147)**
   - **Severity**: MEDIUM - Core drawing operations incomplete
   - **Details**:
     - D01: Should update current point and potentially draw line
     - D02: Should update current point (move without drawing)
     - D03: Should update current point (flash aperture)
     - Currently parse the commands but don't update GerberContext
   - **Missing**: Coordinate string parsing, current point update, aperture flashing tracking
   - **Note**: Tests indicate these should work with format specification coordinate conversion

### 3. **Template Aperture Origin Calculation (TemplateAperture.java)**
   - **Severity**: MEDIUM - Affects aperture positioning accuracy
   - **Details**:
     - Template apertures need calculated origins based on macro primitives
     - Requires: macro definition storage, parameter substitution, primitive evaluation
     - Complex but needed for accurate rendering

### 4. **Comment Handling (GerberParser.java:203)**
   - **Severity**: LOW - Current behavior (parse & discard) is acceptable
   - **Note**: Comments are correctly parsed by G04 rule

## Architecture Notes

### GerberContext
- Tracks state machine for Gerber file processing
- Stores aperture dictionary, current point, transformation parameters
- Missing: macro dictionary (for storing AM command definitions)

### Value Stack Pattern
- All major rules (Start, Block, drawing ops) maintain GerberContext at top of value stack
- Rules pop GerberContext at entry, push at exit
- Example pattern:
  ```java
  Rule SomeRule() {
      Var<GerberContext> gerber = new Var<>();
      return Sequence(
          gerber.set((GerberContext) pop()),
          // ... parsing logic ...
          new Action() {
              @Override
              public boolean run(Context context) {
                  // Modify gerber.get() as needed
                  return true;
              }
          },
          push(gerber.get())
      );
  }
  ```

## Recommended Next Steps (Priority Order)

1. **Implement D01/D02/D03 properly** - Most impactful for basic functionality
2. **Add coordinate parsing helper** - Support format-aware coordinate conversion
3. **Store and retrieve macro definitions** - Prerequisite for variable evaluation
4. **Implement macro variable evaluation** - Complex but high-value feature

## Test Files for Reference
- `2-13-1_Two_square_boxes.gbr` - Basic aperture definitions and drawing
- `sample_macro.gbr` - Complex macros with variable expressions
- `4-11-6_Block_with_different_orientations.gbr` - Block handling (AB statements)

