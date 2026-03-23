package com.varnernet.gerb4j;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Integration tests for macro variable evaluation.
 * Tests MacroDefinition in combination with MacroExpressionEvaluator.
 */
public class MacroVariableIntegrationTest {

    /**
     * Test: MacroDefinition stores and evaluates variables
     */
    @Test
    public void testMacroDefinitionVariableEvaluation() {
        MacroDefinition macro = new MacroDefinition("BOXR");
        
        // Add variable expressions like in Ucamco BOXR macro
        macro.addVariableExpression(5, "$1/2-$3");
        macro.addVariableExpression(6, "-$3+$2/2");
        
        // Parameters: [width=0.1, height=0.05, cornerRadius=0.02, rotation=0.0]
        List<String> params = Arrays.asList("0.1", "0.05", "0.02", "0.0");
        
        // Evaluate all variables
        Map<Integer, Double> evaluated = macro.evaluateVariables(params);
        
        // Verify results
        assertEquals("$5 = $1/2-$3", 0.03, evaluated.get(5), 0.0001);
        assertEquals("$6 = -$3+$2/2", 0.005, evaluated.get(6), 0.0001);
    }

    /**
     * Test: MacroDefinition with GerberContext
     */
    @Test
    public void testMacroStorageInContext() {
        GerberContext ctx = new GerberContext();
        
        // Create and store a macro
        MacroDefinition boxrMacro = new MacroDefinition("BOXR");
        boxrMacro.addVariableExpression(5, "$1/2-$3");
        boxrMacro.addPrimitive("21,1,$1,$2-$7,0,0,$4*");
        boxrMacro.addPrimitive("1,1,$7,$5,$6,$4*");
        
        ctx.addMacro("BOXR", boxrMacro);
        
        // Retrieve and verify
        MacroDefinition retrieved = ctx.getMacro("BOXR");
        assertNotNull("Macro should be retrievable", retrieved);
        assertEquals("Macro name should match", "BOXR", retrieved.getName());
        assertEquals("Should have 2 primitives", 2, retrieved.getPrimitives().size());
    }

    /**
     * Test: Macro with complex expressions
     */
    @Test
    public void testComplexMacroExpressions() {
        MacroDefinition macro = new MacroDefinition("COMPLEX");
        
        // Add various expression types
        macro.addVariableExpression(1, "$1+$2*$3");           // Precedence
        macro.addVariableExpression(2, "($1+$2)*$3");         // Parentheses
        macro.addVariableExpression(3, "$1-$2/$3");           // Mixed
        
        List<String> params = Arrays.asList("2.0", "3.0", "4.0");
        Map<Integer, Double> evaluated = macro.evaluateVariables(params);
        
        assertEquals("$1 = $1+$2*$3 = 2.0+3.0*4.0 = 14.0", 14.0, evaluated.get(1), 0.0001);
        assertEquals("$2 = ($1+$2)*$3 = (2.0+3.0)*4.0 = 20.0", 20.0, evaluated.get(2), 0.0001);
        assertEquals("$3 = $1-$2/$3 = 2.0-3.0/4.0 = 1.25", 1.25, evaluated.get(3), 0.0001);
    }

    /**
     * Test: Multiple macro definitions in context
     */
    @Test
    public void testMultipleMacrosInContext() {
        GerberContext ctx = new GerberContext();
        
        // Create BOXR macro
        MacroDefinition boxr = new MacroDefinition("BOXR");
        boxr.addVariableExpression(5, "$1/2-$3");
        ctx.addMacro("BOXR", boxr);
        
        // Create BOXS macro
        MacroDefinition boxs = new MacroDefinition("BOXS");
        boxs.addVariableExpression(1, "$1*$2");
        ctx.addMacro("BOXS", boxs);
        
        // Verify both are retrievable
        assertNotNull("BOXR should be retrievable", ctx.getMacro("BOXR"));
        assertNotNull("BOXS should be retrievable", ctx.getMacro("BOXS"));
        assertEquals("BOXR name correct", "BOXR", ctx.getMacro("BOXR").getName());
        assertEquals("BOXS name correct", "BOXS", ctx.getMacro("BOXS").getName());
    }

    /**
     * Test: Macro variable evaluation with different parameter sets
     */
    @Test
    public void testMacroWithVariousParameters() {
        MacroDefinition macro = new MacroDefinition("SCALE");
        macro.addVariableExpression(1, "$1*$2");
        macro.addVariableExpression(2, "$1+$2");
        
        // First parameter set
        List<String> params1 = Arrays.asList("2.0", "3.0");
        Map<Integer, Double> eval1 = macro.evaluateVariables(params1);
        assertEquals("First eval: $1 = 2.0*3.0 = 6.0", 6.0, eval1.get(1), 0.0001);
        assertEquals("First eval: $2 = 2.0+3.0 = 5.0", 5.0, eval1.get(2), 0.0001);
        
        // Second parameter set
        List<String> params2 = Arrays.asList("4.0", "5.0");
        Map<Integer, Double> eval2 = macro.evaluateVariables(params2);
        assertEquals("Second eval: $1 = 4.0*5.0 = 20.0", 20.0, eval2.get(1), 0.0001);
        assertEquals("Second eval: $2 = 4.0+5.0 = 9.0", 9.0, eval2.get(2), 0.0001);
    }

    /**
     * Test: Macro with decimal parameter values
     */
    @Test
    public void testMacroWithDecimalParameters() {
        MacroDefinition macro = new MacroDefinition("DECIMAL");
        macro.addVariableExpression(1, "$1/2.0");
        
        List<String> params = Arrays.asList("0.00254");  // 10 mils in inches
        Map<Integer, Double> evaluated = macro.evaluateVariables(params);
        
        assertEquals("Half of 0.00254 = 0.00127", 0.00127, evaluated.get(1), 0.000001);
    }

    /**
     * Test: Macro primitive storage and retrieval
     */
    @Test
    public void testMacroPrimitiveStorage() {
        MacroDefinition macro = new MacroDefinition("THERMAL");
        
        // Add various primitives
        macro.addPrimitive("7,0,0.5,0.5,0.4,45*");     // Thermal
        macro.addPrimitive("1,1,0.3,0,0*");             // Circle
        macro.addPrimitive("20,1,0.1,0,0,90,0,0,0*");  // Line vector
        
        assertEquals("Should have 3 primitives", 3, macro.getPrimitives().size());
        assertEquals("First primitive", "7,0,0.5,0.5,0.4,45*", macro.getPrimitives().get(0));
        assertEquals("Second primitive", "1,1,0.3,0,0*", macro.getPrimitives().get(1));
        assertEquals("Third primitive", "20,1,0.1,0,0,90,0,0,0*", macro.getPrimitives().get(2));
    }

    /**
     * Test: Macro with unresolved variable reference (should still evaluate)
     * The macro doesn't need to define all variables - some may be parameters
     */
    @Test
    public void testMacroWithParameterOnlyVariables() {
        MacroDefinition macro = new MacroDefinition("SIMPLE");
        
        // No variable expressions defined - only uses parameters directly
        macro.addPrimitive("1,1,$1,0,0*");  // Uses $1 directly (parameter 1)
        
        List<String> params = Arrays.asList("0.5");
        
        // This should work - macro just stores primitives, evaluation happens during rendering
        assertEquals("Should have 1 primitive", 1, macro.getPrimitives().size());
        
        // Macro definitions don't require all referenced variables to be defined
        // Undefined variables in expressions are OK - they're parameters
    }

    /**
     * Test: Get variable expressions
     */
    @Test
    public void testGetVariableExpressions() {
        MacroDefinition macro = new MacroDefinition("EXPR");
        macro.addVariableExpression(1, "$1*2");
        macro.addVariableExpression(2, "$2/3");
        
        Map<Integer, String> expressions = macro.getVariableExpressions();
        
        assertEquals("Should have 2 expressions", 2, expressions.size());
        assertEquals("$1 expression", "$1*2", expressions.get(1));
        assertEquals("$2 expression", "$2/3", expressions.get(2));
    }

    /**
     * Test: Macro evaluation error handling
     */
    @Test(expected = IllegalArgumentException.class)
    public void testMacroEvaluationWithUndefinedVariable() {
        MacroDefinition macro = new MacroDefinition("ERROR");
        macro.addVariableExpression(1, "$10");  // $10 not provided in parameters
        
        List<String> params = Arrays.asList("1.0");  // Only $1 provided
        
        // Should throw IllegalArgumentException
        macro.evaluateVariables(params);
    }
}

