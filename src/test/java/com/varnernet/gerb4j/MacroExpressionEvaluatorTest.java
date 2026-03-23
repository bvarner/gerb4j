package com.varnernet.gerb4j;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Unit tests for MacroExpressionEvaluator.
 * Tests macro expression evaluation with variable substitution.
 */
public class MacroExpressionEvaluatorTest {

    /**
     * Test: Simple variable substitution
     * $1 with parameter [0.1] → 0.1
     */
    @Test
    public void testSimpleVariable() {
        List<String> params = Arrays.asList("0.1");
        double result = MacroExpressionEvaluator.evaluate("$1", params);
        assertEquals("Simple variable substitution", 0.1, result, 0.0001);
    }

    /**
     * Test: Addition
     * $1 + $2 with [0.1, 0.05] → 0.15
     */
    @Test
    public void testAddition() {
        List<String> params = Arrays.asList("0.1", "0.05");
        double result = MacroExpressionEvaluator.evaluate("$1+$2", params);
        assertEquals("Addition", 0.15, result, 0.0001);
    }

    /**
     * Test: Subtraction
     * $1 - $2 with [0.1, 0.02] → 0.08
     */
    @Test
    public void testSubtraction() {
        List<String> params = Arrays.asList("0.1", "0.02");
        double result = MacroExpressionEvaluator.evaluate("$1-$2", params);
        assertEquals("Subtraction", 0.08, result, 0.0001);
    }

    /**
     * Test: Multiplication with 'x'
     * $1 x $2 with [2.0, 3.0] → 6.0
     */
    @Test
    public void testMultiplicationWithX() {
        List<String> params = Arrays.asList("2.0", "3.0");
        double result = MacroExpressionEvaluator.evaluate("$1x$2", params);
        assertEquals("Multiplication with 'x'", 6.0, result, 0.0001);
    }

    /**
     * Test: Multiplication with '*'
     * $1 * $2 with [2.0, 3.0] → 6.0
     */
    @Test
    public void testMultiplicationWithAsterisk() {
        List<String> params = Arrays.asList("2.0", "3.0");
        double result = MacroExpressionEvaluator.evaluate("$1*$2", params);
        assertEquals("Multiplication with '*'", 6.0, result, 0.0001);
    }

    /**
     * Test: Division
     * $1 / $2 with [1.0, 2.0] → 0.5
     */
    @Test
    public void testDivision() {
        List<String> params = Arrays.asList("1.0", "2.0");
        double result = MacroExpressionEvaluator.evaluate("$1/$2", params);
        assertEquals("Division", 0.5, result, 0.0001);
    }

    /**
     * Test: Operator precedence - multiplication before addition
     * $1 + $2 * $3 with [1.0, 2.0, 3.0]
     * Should be: 1.0 + (2.0 * 3.0) = 7.0
     */
    @Test
    public void testPrecedenceMultiplicationBeforeAddition() {
        List<String> params = Arrays.asList("1.0", "2.0", "3.0");
        double result = MacroExpressionEvaluator.evaluate("$1+$2*$3", params);
        assertEquals("Precedence: * before +", 7.0, result, 0.0001);
    }

    /**
     * Test: Operator precedence - division before subtraction
     * $1 - $2 / $3 with [1.0, 2.0, 4.0]
     * Should be: 1.0 - (2.0 / 4.0) = 0.5
     */
    @Test
    public void testPrecedenceDivisionBeforeSubtraction() {
        List<String> params = Arrays.asList("1.0", "2.0", "4.0");
        double result = MacroExpressionEvaluator.evaluate("$1-$2/$3", params);
        assertEquals("Precedence: / before -", 0.5, result, 0.0001);
    }

    /**
     * Test: Complex expression with mixed operators
     * $1/2-$3 with [0.1, 0.05, 0.02]
     * Should be: (0.1/2) - 0.02 = 0.05 - 0.02 = 0.03
     */
    @Test
    public void testComplexExpression() {
        List<String> params = Arrays.asList("0.1", "0.05", "0.02");
        double result = MacroExpressionEvaluator.evaluate("$1/2-$3", params);
        assertEquals("Complex: $1/2-$3", 0.03, result, 0.0001);
    }

    /**
     * Test: Expression from Ucamco spec example
     * $5 = $1/2-$3 (BOXR macro)
     * With parameters [0.1, 0.05, 0.02, 0.0], calculate $5
     * $5 = 0.1/2 - 0.02 = 0.05 - 0.02 = 0.03
     */
    @Test
    public void testUcamcoBoxRMacro() {
        List<String> params = Arrays.asList("0.1", "0.05", "0.02", "0.0");
        double result = MacroExpressionEvaluator.evaluate("$1/2-$3", params);
        assertEquals("BOXR macro: $1/2-$3", 0.03, result, 0.0001);
    }

    /**
     * Test: Another BOXR variable
     * $6 = -$3 + $2/2 with [0.1, 0.05, 0.02, 0.0]
     * = -0.02 + 0.05/2 = -0.02 + 0.025 = 0.005
     */
    @Test
    public void testUcamcoBoxRMacroVariable6() {
        List<String> params = Arrays.asList("0.1", "0.05", "0.02", "0.0");
        double result = MacroExpressionEvaluator.evaluate("-$3+$2/2", params);
        assertEquals("BOXR macro: -$3+$2/2", 0.005, result, 0.0001);
    }

    /**
     * Test: Arithmetic with negative numbers
     * -$3 + $2 with [0.1, 0.05, 0.02]
     * = -0.02 + 0.05 = 0.03
     */
    @Test
    public void testNegativeNumber() {
        List<String> params = Arrays.asList("0.1", "0.05", "0.02");
        double result = MacroExpressionEvaluator.evaluate("-$3+$2", params);
        assertEquals("With negative: -$3+$2", 0.03, result, 0.0001);
    }

    /**
     * Test: Multiple operations
     * $1 + $2 + $3 with [1.0, 2.0, 3.0] → 6.0
     */
    @Test
    public void testMultipleAdditions() {
        List<String> params = Arrays.asList("1.0", "2.0", "3.0");
        double result = MacroExpressionEvaluator.evaluate("$1+$2+$3", params);
        assertEquals("Multiple additions", 6.0, result, 0.0001);
    }

    /**
     * Test: Expression with whitespace
     * $1 + $2 with [1.0, 2.0] (with spaces) → 3.0
     */
    @Test
    public void testExpressionWithWhitespace() {
        List<String> params = Arrays.asList("1.0", "2.0");
        double result = MacroExpressionEvaluator.evaluate("$1 + $2", params);
        assertEquals("With whitespace", 3.0, result, 0.0001);
    }

    /**
     * Test: Decimal parameters
     * $1 * $2 with [1.5, 2.5] → 3.75
     */
    @Test
    public void testDecimalParameters() {
        List<String> params = Arrays.asList("1.5", "2.5");
        double result = MacroExpressionEvaluator.evaluate("$1*$2", params);
        assertEquals("Decimal parameters", 3.75, result, 0.0001);
    }

    /**
     * Test: Error - undefined variable
     */
    @Test(expected = IllegalArgumentException.class)
    public void testUndefinedVariable() {
        List<String> params = Arrays.asList("0.1");
        MacroExpressionEvaluator.evaluate("$2", params); // $2 doesn't exist
    }

    /**
     * Test: Error - division by zero (wrapped in IllegalArgumentException)
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDivisionByZero() {
        List<String> params = Arrays.asList("1.0", "0.0");
        MacroExpressionEvaluator.evaluate("$1/$2", params);
    }

    /**
     * Test: Literal numbers (no variables)
     * 1.0 + 2.0 → 3.0
     */
    @Test
    public void testLiteralNumbers() {
        List<String> params = Arrays.asList();
        double result = MacroExpressionEvaluator.evaluate("1.0+2.0", params);
        assertEquals("Literal numbers", 3.0, result, 0.0001);
    }

    /**
     * Test: Mixed literal and variable
     * 2.0 * $1 with [3.0] → 6.0
     */
    @Test
    public void testMixedLiteralAndVariable() {
        List<String> params = Arrays.asList("3.0");
        double result = MacroExpressionEvaluator.evaluate("2.0*$1", params);
        assertEquals("Literal and variable", 6.0, result, 0.0001);
    }
}



