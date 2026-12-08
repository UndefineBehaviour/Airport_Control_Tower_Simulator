package com.airporttower.airporttower.ds.expr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExpressionToolsTest {

    @Test
    void parenthesisBalanceCheck() {
        assertTrue(ExpressionTools.isBalanced("(15 + 5) * 2"));
        assertTrue(ExpressionTools.isBalanced("{[()]}"));
        assertFalse(ExpressionTools.isBalanced("(15 + 5 * 2"));
        assertFalse(ExpressionTools.isBalanced("15 + 5) * 2"));
        assertFalse(ExpressionTools.isBalanced("(]"));
    }

    @Test
    void infixToPostfixAndEvaluate() {
        String postfix = ExpressionTools.infixToPostfix("(15 + 5) * 2 - 10 / 2");
        assertEquals(35.0, ExpressionTools.evaluatePostfix(postfix), 1e-9);
    }

    @Test
    void operatorPrecedenceAndRightAssociativePower() {
        assertEquals(14.0, ExpressionTools.evaluatePostfix(ExpressionTools.infixToPostfix("2 + 3 * 4")), 1e-9);
        assertEquals(512.0, ExpressionTools.evaluatePostfix(ExpressionTools.infixToPostfix("2 ^ 3 ^ 2")), 1e-9);
    }

    @Test
    void malformedPostfixIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ExpressionTools.evaluatePostfix(""));
        assertThrows(IllegalArgumentException.class, () -> ExpressionTools.evaluatePostfix(null));
        assertThrows(IllegalArgumentException.class, () -> ExpressionTools.evaluatePostfix("1 +"));
        assertThrows(IllegalArgumentException.class, () -> ExpressionTools.evaluatePostfix("1 2"));
        assertThrows(IllegalArgumentException.class, () -> ExpressionTools.evaluatePostfix("1 2 x"));
    }
}
