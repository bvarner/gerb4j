# Architecture & Object Model - OOP Refactoring

## Overall Design Philosophy

The refactored design follows these principles:
1. **Service Objects**: All calculation/parsing logic is now encapsulated in service objects
2. **Dependency Injection**: Key dependencies are injected via constructors
3. **Extensibility**: Protected methods allow subclassing for customization
4. **Testability**: All services can be mocked or replaced for testing
5. **Single Responsibility**: Each class has one clear purpose

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                    Domain Objects                           │
├─────────────────────────────────────────────────────────────┤
│  Aperture (Abstract)                                        │
│    ├─ StandardAperture                                      │
│    ├─ TemplateAperture ────────┐                            │
│    └─ BlockAperture           │                             │
│                                │ Uses/Depends On            │
│  MacroDefinition ──────┬───────┘                            │
│  (Name, Primitives,    │                                    │
│   Variables)           │                                    │
│                        ▼                                    │
├─────────────────────────────────────────────────────────────┤
│                   Service Objects                           │
├─────────────────────────────────────────────────────────────┤
│  ApertureOriginCalculator                                   │
│  ├─ DEFAULT instance                                        │
│  ├─ calculateOrigin(macro, vars, params)                    │
│  └─ calculateBoundingBox(...)                               │
│       │                                                     │
│       ├─ Uses ──────────────────────┐                       │
│       │                             │                       │
│       ▼                             ▼                        │
│  MacroPrimitiveParser         MacroExpressionEvaluator      │
│  ├─ DEFAULT instance          ├─ DEFAULT instance           │
│  ├─ getBounds(...)            ├─ evaluate(expr, params)     │
│  ├─ parseCircle(...)          ├─ substituteVariables(...)   │
│  ├─ parseVectorLine(...)      └─ ExpressionParser (inner)   │
│  ├─ parseCenterLine(...)          ├─ parseExpression()      │
│  ├─ parseOutline(...)             ├─ parseAdditive()        │
│  ├─ parsePolygon(...)             ├─ parseMultiplicative()  │
│  └─ parseThermal(...)             ├─ parseUnary()           │
│                                   └─ parsePrimary()         │
│                                                              │
│  Used by MacroDefinition:                                   │
│  └─ evaluateVariables(params)                               │
│     Uses MacroExpressionEvaluator.evaluate(...)             │
│                                                              │
│  Used by TemplateAperture:                                  │
│  └─ recalculateOrigin()                                     │
│     Uses ApertureOriginCalculator.calculateOrigin(...)      │
└─────────────────────────────────────────────────────────────┘
```

## Class Responsibilities

### ApertureOriginCalculator
**Purpose**: Calculates the geometric origin (center) of an aperture macro instance

**Dependencies**:
- `MacroPrimitiveParser` - to get primitive bounds

**Public Methods**:
- `calculateOrigin(macro, evaluatedVars, parameters)` - Main calculation entry point

**Protected Methods**:
- `calculateBoundingBox(...)` - Protected for extension

**Usage Pattern**:
```java
ApertureOriginCalculator calculator = new ApertureOriginCalculator();
// Or with custom parser:
ApertureOriginCalculator calculator = 
    new ApertureOriginCalculator(customParser);

Point2D origin = calculator.calculateOrigin(macro, vars, params);
```

### MacroPrimitiveParser
**Purpose**: Parses Gerber macro primitives and calculates their bounding boxes

**Supports**:
- Type 1: Circle
- Type 20: Vector Line  
- Type 21: Center Line
- Type 4: Outline
- Type 5: Polygon
- Type 7: Thermal

**Key Methods**:
- `getBounds(primitiveString, evaluatedVars, parameters)` - Get bounding box for any primitive
- Individual `parse*()` methods for each type - Protected for customization

**Usage Pattern**:
```java
MacroPrimitiveParser parser = new MacroPrimitiveParser();
Rectangle2D bounds = parser.getBounds(primitiveStr, vars, params);
```

### MacroExpressionEvaluator
**Purpose**: Evaluates arithmetic expressions with variable substitution

**Features**:
- Supports: +, -, *, /, x operators
- Variable substitution: $1-$9
- Proper operator precedence
- Decimal number support
- Negative number handling

**Key Methods**:
- `evaluate(expression, parameters)` - Evaluate expression string
- `substituteVariables(expression, parameters)` - Protected for override

**Inner Class**:
- `ExpressionParser` - Recursive descent parser (protected inner class)
  - Non-static for access to outer instance
  - Allows customization through inner class overriding

**Usage Pattern**:
```java
MacroExpressionEvaluator evaluator = MacroExpressionEvaluator.DEFAULT;
double result = evaluator.evaluate("$1/2-$3", params);
```

### MacroDefinition
**Purpose**: Represents a Gerber aperture macro definition (AM command)

**Dependencies** (Injected):
- `MacroExpressionEvaluator` - for evaluating variables

**Responsibilities**:
- Store macro name, primitives, variable expressions
- Evaluate variables when instantiated with parameters

**Usage Pattern**:
```java
// Standard usage with DEFAULT evaluator
MacroDefinition macro = new MacroDefinition("BOXR");

// Testing with custom evaluator
MacroDefinition macro = new MacroDefinition("BOXR", testEvaluator);

Map<Integer, Double> evaluated = macro.evaluateVariables(params);
```

### TemplateAperture
**Purpose**: Represents an aperture instance created from a macro template

**Dependencies** (Injected):
- `ApertureOriginCalculator` - for calculating aperture origin

**Responsibilities**:
- Store template name, parameters, evaluated variables, macro
- Calculate origin automatically when macro is set

**Usage Pattern**:
```java
// Standard usage with DEFAULT calculator
TemplateAperture aperture = new TemplateAperture("D10", "BOXR", params);

// Testing with custom calculator
TemplateAperture aperture = new TemplateAperture("D10", "BOXR", params, testCalculator);

aperture.setMacro(macroDef);  // Triggers origin recalculation
```

## Dependency Injection Flow

### Configuration (Default)
```
TemplateAperture
  └─ ApertureOriginCalculator.DEFAULT
      └─ MacroPrimitiveParser() [default]

MacroDefinition
  └─ MacroExpressionEvaluator.DEFAULT
```

### Configuration (Testing/Custom)
```
TemplateAperture
  └─ MockApertureOriginCalculator
      └─ MockMacroPrimitiveParser

MacroDefinition
  └─ CustomMacroExpressionEvaluator
```

## Extension Points

### 1. Custom Primitive Parser
```java
class MyMacroPrimitiveParser extends MacroPrimitiveParser {
    @Override
    protected double parseValue(String value, Map<Integer, Double> vars, List<String> params) {
        // Custom variable/value handling
        return super.parseValue(value, vars, params);
    }
    
    @Override
    protected Rectangle2D parseCircle(String[] parts, Map<Integer, Double> vars, List<String> params) {
        // Custom circle parsing
        return super.parseCircle(parts, vars, params);
    }
}
```

### 2. Custom Expression Evaluator
```java
class MyMacroExpressionEvaluator extends MacroExpressionEvaluator {
    @Override
    protected String substituteVariables(String expr, List<String> params) {
        // Custom substitution logic
        return super.substituteVariables(expr, params);
    }
}
```

### 3. Custom Origin Calculator
```java
class MyApertureOriginCalculator extends ApertureOriginCalculator {
    @Override
    protected Rectangle2D calculateBoundingBox(MacroDefinition macro, 
            Map<Integer, Double> vars, List<String> params) {
        // Custom bounding box calculation
        return super.calculateBoundingBox(macro, vars, params);
    }
}
```

## Benefits of This Design

### Testability
- All services can be mocked
- Each component tested in isolation
- No shared state between tests

### Extensibility
- Protected methods allow inheritance
- Can customize behavior without modifying originals
- Clear extension points

### Maintainability
- Single responsibility per class
- Clear dependencies
- Easy to understand data flow

### Reusability
- Service objects can be used independently
- Can combine with different implementations
- Consistent API across components

### Flexibility
- Can swap implementations at runtime
- Per-instance configuration possible
- No global state issues

## Design Patterns Used

1. **Service Object Pattern**: Encapsulate operations in objects
2. **Constructor Injection**: Specify dependencies at creation
3. **Template Method Pattern**: Protected methods for override
4. **Recursive Descent Parser**: Expression parsing
5. **Strategy Pattern**: Pluggable evaluators and parsers

## Comparison: Before vs After

### Before (Anti-patterns)
```java
// Static utility - hard to test, not extensible
double result = MacroExpressionEvaluator.evaluate(expr, params);
Point2D origin = ApertureOriginCalculator.calculateOrigin(macro);
// Impossible to mock or customize
```

### After (OOP Principles)
```java
// Dependency injection - easy to test, extensible
MacroExpressionEvaluator evaluator = new MacroExpressionEvaluator();
double result = evaluator.evaluate(expr, params);

// Can be mocked:
MacroExpressionEvaluator mockEval = mock(MacroExpressionEvaluator.class);
MacroDefinition macro = new MacroDefinition("NAME", mockEval);

// Can be customized:
class CustomEvaluator extends MacroExpressionEvaluator { }
MacroDefinition macro = new MacroDefinition("NAME", new CustomEvaluator());
```

## Future Enhancements

1. **Extract Interfaces**: Create `ExpressionEvaluator`, `PrimitiveParser` interfaces
2. **Immutability**: Make evaluators and parsers fully immutable
3. **Factory Pattern**: Add factories for common configurations
4. **Builder Pattern**: For complex aperture construction
5. **Event System**: Notify on origin recalculation
6. **Caching**: Cache bounds/origins for performance
7. **Validators**: Separate validation from parsing

## Testing Strategy

All service objects support:
- **Unit Testing**: Direct method calls with test data
- **Integration Testing**: With real components
- **Mocking**: Complete replacement of services
- **Stubbing**: Partial behavior override

Example test setup:
```java
@Before
public void setup() {
    mockParser = mock(MacroPrimitiveParser.class);
    calculator = new ApertureOriginCalculator(mockParser);
    macro = new MacroDefinition("TEST", evaluator);
}

@Test
public void testOriginCalculation() {
    when(mockParser.getBounds(...)).thenReturn(expectedBounds);
    Point2D origin = calculator.calculateOrigin(macro, vars, params);
    assertEquals(expectedOrigin, origin);
}
```

