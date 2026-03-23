# GerberParser TODO Assessment & Next Steps

## Overview
gerb4j is a Gerber X2/X3 PCB file parser using the Parboiled PEG parser library. All 77 current tests are passing.

---

## ASSESSMENT: Remaining TODOs

### 1. **Macro Variable Handling** ⚠️ HIGH PRIORITY
**Location**: `GerberParser.java:474` in `Factor()` rule  
**Current State**: Variables ($1, $2, etc.) are matched by grammar but not evaluated  
**Problem**: Macro expressions like `$5=$1/2-$3` don't substitute parameter values  
**Example from Test File**:
```gerber
%AMBOXR*
0 Rectangle with Rounded corners
0 $1 width, $2 height, $3 corner radius, $4 rotation
$5=$1/2-$3*        ← This expression doesn't evaluate
$6=-$3+$2/2*       ← These variables aren't substituted
21,1,$1,$2-$7,...*  ← Circular primitives won't render correctly
```
**Impact**: Complex aperture macros (very common in real PCB files) won't work  
**Solution Needed**: 
- Store macro definitions when parsed (AM command)
- When instantiating apertures (AD command), substitute parameters into expressions
- Evaluate arithmetic expressions with substituted values

---

### 2. **D01/D02/D03 Drawing Operations** ⚠️ MEDIUM PRIORITY
**Location**: `GerberParser.java:115, 132, 147`  
**Current State**: Commands parse but don't update GerberContext or track drawing state  
**Problem**: 
- D01 (draw line): Should update current point, track that a line was drawn
- D02 (move): Should update current point without drawing  
- D03 (flash): Should update current point and flash the aperture
- Currently just parse the syntax and return, no actions taken

**What's Missing**:
- Coordinate string parsing (requires format-aware conversion)
- GerberContext update (setCurrentPoint)
- Drawing state tracking (which aperture was flashed, line vs move)
- I/J offsets for circular interpolation (D01 optional)

**Impact**: Drawing operations won't produce output or update parser state  
**Solution Approach**:
```java
// Need to properly parse coordinates using FormatSpecification
// Similar to what's done in Dnn() rule which calls getX() and getY()
CoordinateString() should return parsed string
ctx.format.getX(xString) converts to double based on format (26, 36, etc.)
```

---

### 3. **Template Aperture Origin Calculation** ⚠️ MEDIUM PRIORITY
**Location**: `TemplateAperture.java:14`  
**Current State**: Template apertures created but origins are at (0,0)  
**Problem**: When flashing a template aperture with D03, the aperture's origin needs to be calculated from its macro definition  
**Example**: A "BOXR" macro (rounded rectangle) origin should be its geometric center, not (0,0)  
**Impact**: Template apertures won't be positioned correctly  
**Dependency**: Requires macro definition storage and primitive evaluation  
**Solution**:
1. Store macro definitions in GerberContext (add `macroDictionary`)
2. When AD command creates TemplateAperture, fetch its macro definition
3. Evaluate macro primitives with substituted parameters
4. Calculate bounding box of all resulting shapes
5. Set aperture origin to geometric center

---

### 4. **Comment Handling** ✅ LOW PRIORITY (acceptable as-is)
**Location**: `GerberParser.java:203` in `G04()` rule  
**Current State**: Comments parsed but discarded  
**Assessment**: This is fine - discarding comments is standard behavior for parsers  
**Could enhance for**: Debug/logging purposes (store comments for reporting)

---

## Logical Next Step Recommendation

### **IMPLEMENT D01/D02/D03 PROPERLY**

**Why This First?**
1. ✅ Core functionality - Basic drawing operations are essential
2. ✅ Fewer dependencies - Doesn't require macro storage/evaluation
3. ✅ Quick wins - Can be completed in one focused effort
4. ✅ Unblocks testing - Once working, can test against real Gerber files
5. ✅ Foundation - Required before template aperture origins work correctly

**Implementation Steps**:
1. Create a `CoordinateString` rule similar to existing parsing rules
2. Update D01/D02/D03 to:
   - Pop GerberContext from stack
   - Parse coordinate strings using format specification
   - Update current point via `ctx.setCurrentPoint(x, y)`
   - Push GerberContext back to stack
3. Add coordinate conversion helper similar to `Dnn()` pattern
4. Add tests using real Gerber files from test resources

**Estimated Effort**: 1-2 hours  
**Value**: Unblocks all subsequent drawing-dependent features

---

## Test Coverage Status
- ✅ Format specification (7 tests)
- ✅ Aperture transformation (24 tests) 
- ✅ Polarity/Mirror/Rotation/Scaling (6+6+6=18 tests)
- ✅ Set current aperture (10 tests)
- ✅ Parser general (18 tests)
- ⚠️ Drawing operations (need to re-implement tests)
- ⚠️ Real file parsing (sample_macro.gbr, etc.)
- ⚠️ Template apertures (depend on macro variables)

---

## Architecture Patterns

### Value Stack Pattern for Context Modification
All rules that modify GerberContext follow this pattern:
```java
Rule SomeCommand() {
    Var<GerberContext> gerber = new Var<>();
    Var<String> someValue = new Var<>();
    return Sequence(
        gerber.set((GerberContext) pop()),           // Get context from stack
        String("%SOME"),                             // Parse header
        SomeRule(someValue),                         // Parse value
        String("*%"),                                // Parse trailer
        new Action() {
            @Override
            public boolean run(Context context) {
                gerber.get().setSomeProperty(...);   // Modify context
                return true;
            }
        },
        push(gerber.get())                          // Put context back on stack
    );
}
```

### Coordinate Format Handling
```java
// From Dnn() and other working rules:
double x = ctx.format.getX(xString);  // Converts format-specific string to double
double y = ctx.format.getY(yString);
```

---

## Files to Create/Modify for Next Phase

1. **GerberParser.java** - Enhance D01/D02/D03 rules
2. **GerberContext.java** - Add macro dictionary (if tackling variable evaluation)
3. **New: DrawingOperationsTest.java** - Recreate drawing operation tests
4. **New: MacroVariableTest.java** - Test macro variable evaluation (phase 2)

