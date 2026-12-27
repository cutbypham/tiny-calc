package com.cutbypham.tinycalc;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Tiny recursive-descent arithmetic evaluator backed by BigDecimal.
 * Supports +, −, ×, ÷, %, parentheses, unary minus/plus, and implicit multiplication.
 */
final class Evaluator {

    private static final MathContext MC = MathContext.DECIMAL64;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final String input;
    private int pos;

    private Evaluator(String input) {
        this.input = input;
        this.pos = 0;
    }

    static BigDecimal evaluate(String raw) {
        String normalized = raw
                .replace('×', '*')
                .replace('÷', '/')
                .replace('−', '-')
                .replace(" ", "");
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Empty expression");
        }
        Evaluator parser = new Evaluator(normalized);
        BigDecimal result = parser.parseExpression();
        if (parser.pos != parser.input.length()) {
            throw new IllegalArgumentException("Unexpected character");
        }
        return result;
    }

    static String format(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }
        return stripped.toPlainString();
    }

    private BigDecimal parseExpression() {
        BigDecimal value = parseTerm();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '+') {
                pos++;
                value = value.add(parseTerm(), MC);
            } else if (c == '-') {
                pos++;
                value = value.subtract(parseTerm(), MC);
            } else {
                break;
            }
        }
        return value;
    }

    private BigDecimal parseTerm() {
        BigDecimal value = parseUnary();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '*') {
                pos++;
                value = value.multiply(parseUnary(), MC);
            } else if (c == '/') {
                pos++;
                BigDecimal divisor = parseUnary();
                if (divisor.compareTo(BigDecimal.ZERO) == 0) {
                    throw new ArithmeticException("Division by zero");
                }
                value = value.divide(divisor, MC);
            } else if (c == '(') {
                // Implicit multiplication: e.g. 2(3) or (2)(3)
                value = value.multiply(parseUnary(), MC);
            } else {
                break;
            }
        }
        return value;
    }

    private BigDecimal parseUnary() {
        if (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '+') {
                pos++;
                return parseUnary();
            } else if (c == '-') {
                pos++;
                return parseUnary().negate(MC);
            }
        }
        return parsePostfix();
    }

    private BigDecimal parsePostfix() {
        BigDecimal value = parsePrimary();
        while (pos < input.length() && input.charAt(pos) == '%') {
            pos++;
            value = value.divide(HUNDRED, MC);
        }
        return value;
    }

    private BigDecimal parsePrimary() {
        if (pos >= input.length()) {
            throw new IllegalArgumentException("Unexpected end");
        }
        char c = input.charAt(pos);
        if (c == '(') {
            pos++;
            BigDecimal value = parseExpression();
            if (pos >= input.length() || input.charAt(pos) != ')') {
                throw new IllegalArgumentException("Unclosed parenthesis");
            }
            pos++;
            return value;
        }
        int start = pos;
        boolean hasDigit = false;
        boolean hasDot = false;
        while (pos < input.length()) {
            char ch = input.charAt(pos);
            if (ch >= '0' && ch <= '9') {
                hasDigit = true;
                pos++;
            } else if (ch == '.' && !hasDot) {
                hasDot = true;
                pos++;
            } else {
                break;
            }
        }
        if (!hasDigit) {
            throw new IllegalArgumentException("Expected number");
        }
        return new BigDecimal(input.substring(start, pos));
    }
}
