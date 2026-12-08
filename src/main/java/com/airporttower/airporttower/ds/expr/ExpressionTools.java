package com.airporttower.airporttower.ds.expr;

import com.airporttower.airporttower.ds.stack.ArrayStack;
import java.util.StringTokenizer;

/**
 * Stack-based expression tools for delay-penalty formulas (Module 3: parentheses check,
 * infix-to-postfix conversion, and postfix evaluation).
 */
public class ExpressionTools {

    private ExpressionTools() { }

    /**
     * Checks whether parentheses/brackets/braces in the expression are balanced.
     */
    public static boolean isBalanced(String expression) {
        if (expression == null) {
            return false;
        }
        ArrayStack<Character> stack = new ArrayStack<>();
        for (int i = 0; i < expression.length(); i++) {
            char ch = expression.charAt(i);
            if (ch == '(' || ch == '[' || ch == '{') {
                stack.push(ch);
            } else if (ch == ')' || ch == ']' || ch == '}') {
                if (stack.isEmpty()) {
                    return false;
                }
                char open = stack.pop();
                if (!matches(open, ch)) {
                    return false;
                }
            }
        }
        return stack.isEmpty();
    }

    /**
     * Converts a space-separated or compact infix arithmetic expression into
     * space-separated postfix notation using an operator stack.
     * Supports +, -, *, /, ^ and parentheses (...).
     */
    public static String infixToPostfix(String infix) {
        if (infix == null || infix.isBlank()) {
            throw new IllegalArgumentException("Infix expression must not be blank");
        }
        if (!isBalanced(infix)) {
            throw new IllegalArgumentException("Unbalanced parentheses in infix expression: " + infix);
        }

        String normalized = normalizeTokens(infix);
        StringTokenizer tokenizer = new StringTokenizer(normalized);
        ArrayStack<String> ops = new ArrayStack<>();
        StringBuilder out = new StringBuilder();

        while (tokenizer.hasMoreTokens()) {
            String token = tokenizer.nextToken();

            if (isNumber(token)) {
                appendToken(out, token);
            } else if ("(".equals(token)) {
                ops.push(token);
            } else if (")".equals(token)) {
                while (!ops.isEmpty() && !"(".equals(ops.peek())) {
                    appendToken(out, ops.pop());
                }
                if (ops.isEmpty()) {
                    throw new IllegalArgumentException("Mismatched closing parenthesis");
                }
                ops.pop(); // discard '('
            } else if (isOperator(token)) {
                while (!ops.isEmpty() && isOperator(ops.peek())) {
                    String topOp = ops.peek();
                    int pTop = precedence(topOp);
                    int pCur = precedence(token);
                    boolean shouldPop = isRightAssociative(token) ? (pTop > pCur) : (pTop >= pCur);
                    if (shouldPop) {
                        appendToken(out, ops.pop());
                    } else {
                        break;
                    }
                }
                ops.push(token);
            } else {
                throw new IllegalArgumentException("Invalid token in infix expression: " + token);
            }
        }

        while (!ops.isEmpty()) {
            String op = ops.pop();
            if ("(".equals(op) || ")".equals(op)) {
                throw new IllegalArgumentException("Mismatched parenthesis in expression");
            }
            appendToken(out, op);
        }

        return out.toString();
    }

    /**
     * Evaluates a space-separated postfix expression using an operand stack.
     * Supports +, -, *, /, ^.
     */
    public static double evaluatePostfix(String postfix) {
        if (postfix == null || postfix.isBlank()) {
            throw new IllegalArgumentException("Postfix expression must not be blank");
        }
        StringTokenizer tokenizer = new StringTokenizer(postfix.trim());
        ArrayStack<Double> stack = new ArrayStack<>();

        while (tokenizer.hasMoreTokens()) {
            String token = tokenizer.nextToken();
            if (isNumber(token)) {
                stack.push(Double.parseDouble(token));
            } else if (isOperator(token)) {
                if (stack.size() < 2) {
                    throw new IllegalArgumentException("Insufficient operands for operator: " + token);
                }
                double b = stack.pop();
                double a = stack.pop();
                stack.push(applyOperator(a, b, token));
            } else {
                throw new IllegalArgumentException("Invalid token in postfix expression: " + token);
            }
        }

        if (stack.size() != 1) {
            throw new IllegalArgumentException("Malformed postfix expression: " + postfix);
        }
        return stack.pop();
    }

    // ---- helpers ----

    private static boolean matches(char open, char close) {
        return (open == '(' && close == ')')
                || (open == '[' && close == ']')
                || (open == '{' && close == '}');
    }

    private static boolean isOperator(String s) {
        return "+".equals(s) || "-".equals(s) || "*".equals(s) || "/".equals(s) || "^".equals(s);
    }

    private static boolean isRightAssociative(String op) {
        return "^".equals(op);
    }

    private static int precedence(String op) {
        return switch (op) {
            case "+", "-" -> 1;
            case "*", "/" -> 2;
            case "^" -> 3;
            default -> -1;
        };
    }

    private static boolean isNumber(String token) {
        try {
            Double.parseDouble(token);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static double applyOperator(double a, double b, String op) {
        return switch (op) {
            case "+" -> a + b;
            case "-" -> a - b;
            case "*" -> a * b;
            case "/" -> {
                if (b == 0.0) {
                    throw new ArithmeticException("Division by zero in delay-penalty expression");
                }
                yield a / b;
            }
            case "^" -> Math.pow(a, b);
            default -> throw new IllegalArgumentException("Unknown operator: " + op);
        };
    }

    private static void appendToken(StringBuilder sb, String token) {
        if (sb.length() > 0) {
            sb.append(' ');
        }
        sb.append(token);
    }

    /** Inserts spaces around operators/parentheses so both "10+5*2" and "10 + 5 * 2" work. */
    private static String normalizeTokens(String expr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < expr.length(); i++) {
            char ch = expr.charAt(i);
            if (ch == '(' || ch == ')' || ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^') {
                sb.append(' ').append(ch).append(' ');
            } else {
                sb.append(ch);
            }
        }
        return sb.toString().trim();
    }
}