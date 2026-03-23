# OOP Refactoring - Quick Developer Reference

## What Changed?

Static utility classes were converted to proper service objects with dependency injection.

## For Users of the API

### MacroExpressionEvaluator
```java
// Use the instance (not static anymore)
MacroExpressionEvaluator evaluator = MacroExpressionEvaluator.DEFAULT;
double result = evaluator.evaluate("$1+$2", params);

// Or create your own
MacroExpressionEvaluator eval = new MacroExpressionEvaluator();
```

### ApertureOriginCalculator
```java
// Use the instance
ApertureOriginCalculator calc = ApertureOriginCalculator.DEFAULT;
Point2D origin = calc.calculateOrigin(macro, vars, params);

// Or with custom parser
ApertureOriginCalculator calc = new ApertureOriginCalculator(customParser);
```

### MacroDefinition
```java
// Default usage (unchanged)
MacroDefinition macro = new MacroDefinition("NAME");

// Or with custom evaluator
MacroDefinition macro = new MacroDefinition("NAME", customEvaluator);
```

### TemplateAperture
```java
// Default usage (unchanged)
TemplateAperture aperture = new TemplateAperture("D10", "BOXR", params);

// Or with custom calculator
TemplateAperture aperture = new TemplateAperture("D10", "BOXR", params, customCalc);
```

## For Test Writers

### Mock a Service
```java
MacroExpressionEvaluator mockEval = mock(MacroExpressionEvaluator.class);
when(mockEval.evaluate("$1", params)).thenReturn(0.1);

MacroDefinition macro = new MacroDefinition("TEST", mockEval);
```

### Create Test Double
```java
class TestEvaluator extends MacroExpressionEvaluator {
    @Override
    public double evaluate(String expr, List<String> params) {
        return 42.0; // Always return test value
    }
}

MacroDefinition macro = new MacroDefinition("TEST", new TestEvaluator());
```

### Inject Different Implementation
```java
class StrictEvaluator extends MacroExpressionEvaluator {
    @Override
    protected String substituteVariables(String expr, List<String> params) {
        // Custom validation logic
        return super.substituteVariables(expr, params);
    }
}

MacroDefinition macro = new MacroDefinition("TEST", new StrictEvaluator());
```

## For Extending

### Extend Expression Evaluator
```java
public class MyEvaluator extends MacroExpressionEvaluator {
    @Override
    protected String substituteVariables(String expression, List<String> parameters) {
        // Custom logic here
        return super.substituteVariables(expression, parameters);
    }
}
```

### Extend Origin Calculator
```java
public class MyCalculator extends ApertureOriginCalculator {
    public MyCalculator(MacroPrimitiveParser parser) {
        super(parser);
    }
    
    @Override
    protected Rectangle2D calculateBoundingBox(MacroDefinition macro, 
            Map<Integer, Double> vars, List<String> params) {
        // Custom calculation
        return super.calculateBoundingBox(macro, vars, params);
    }
}
```

### Extend Primitive Parser
```java
public class MyPrimitiveParser extends MacroPrimitiveParser {
    @Override
    protected Rectangle2D parseCircle(String[] parts, 
            Map<Integer, Double> vars, List<String> params) {
        // Custom circle parsing
        return super.parseCircle(parts, vars, params);
    }
}
```

## Backward Compatibility

✅ All changes are backward compatible.

**Your existing code continues to work as-is.**

```java
// This still works exactly the same
MacroExpressionEvaluator evaluator = MacroExpressionEvaluator.DEFAULT;
double result = evaluator.evaluate("$1+$2", params);
```

## Migration Guide

No migration needed! The refactoring maintains full backward compatibility.

However, if you want to adopt the new patterns:

### Before (Using Defaults)
```java
MacroDefinition macro = new MacroDefinition("NAME");
macro.evaluateVariables(params);
```

### After (Same, but now testable)
```java
MacroDefinition macro = new MacroDefinition("NAME"); // Still works

// But now you CAN test with custom evaluator:
@Test
public void testWithMock() {
    MacroExpressionEvaluator mock = mock(MacroExpressionEvaluator.class);
    MacroDefinition macro = new MacroDefinition("NAME", mock);
    // Test-specific behavior
}
```

## Classes & Responsibilities

| Class | Responsibility |
|-------|-----------------|
| `MacroExpressionEvaluator` | Evaluate arithmetic expressions with variable substitution |
| `MacroPrimitiveParser` | Parse Gerber macro primitives and calculate bounds |
| `ApertureOriginCalculator` | Calculate aperture origin from macro primitives |
| `MacroDefinition` | Store and manage macro definitions |
| `TemplateAperture` | Represent aperture instance with calculated origin |

## Common Patterns

### Using DEFAULT instance (simplest)
```java
MacroExpressionEvaluator evaluator = MacroExpressionEvaluator.DEFAULT;
```

### Creating new instance
```java
MacroExpressionEvaluator evaluator = new MacroExpressionEvaluator();
```

### Dependency injection (testable)
```java
MacroDefinition macro = new MacroDefinition("NAME", customEvaluator);
```

### Testing with mock
```java
MacroExpressionEvaluator mock = mock(MacroExpressionEvaluator.class);
MacroDefinition macro = new MacroDefinition("NAME", mock);
```

### Testing with custom implementation
```java
MacroDefinition macro = new MacroDefinition("NAME", new TestEvaluator());
```

## FAQs

**Q: Do I need to change my code?**  
A: No. All changes are backward compatible.

**Q: How do I test now?**  
A: Pass mock implementations to constructors.

**Q: Can I still use the DEFAULT instances?**  
A: Yes, they're still available for convenience.

**Q: How do I extend functionality?**  
A: Subclass the service and override protected methods.

**Q: What about static methods?**  
A: Converted to instance methods. Use `DEFAULT` instance or create new one.

## Key Methods

### MacroExpressionEvaluator
```java
double evaluate(String expression, List<String> parameters)
```

### ApertureOriginCalculator  
```java
Point2D calculateOrigin(MacroDefinition macro, Map<Integer, Double> evaluatedVars, List<String> parameters)
```

### MacroPrimitiveParser
```java
Rectangle2D getBounds(String primitive, Map<Integer, Double> evaluatedVars, List<String> parameters)
```

### MacroDefinition
```java
Map<Integer, Double> evaluateVariables(List<String> parameters)
```

### TemplateAperture
```java
void setMacro(MacroDefinition macro)
void setEvaluatedVariables(Map<Integer, Double> evaluatedVariables)
```

## Need More Info?

- **Architecture Details**: See `ARCHITECTURE_OOP_DESIGN.md`
- **Design Patterns**: See `OOP_REFACTORING_SUMMARY.md`
- **Implementation Status**: See `OOP_REFACTORING_COMPLETE.md`

