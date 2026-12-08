package com.velqis.launcher.allapps.search;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Evaluates simple arithmetic typed into the search box (for example "250*18" or "(1200+300)/4")
 * so the launcher can answer instantly. Supports + - * / % ^ and parentheses.
 */
public final class QuickAnswer {

    private QuickAnswer() { }

    /** Returns the formatted result, or null when the query is not a calculation. */
    public static String evaluate(String query) {
        if (query == null) {
            return null;
        }
        String expr = query.trim().replace('x', '*').replace('X', '*').replace('×', '*')
                .replace('÷', '/').replace(",", "");
        // Must contain a digit and at least one operator, otherwise it is just a number or a name.
        if (!expr.matches("[0-9+\\-*/%^().\\s]+") || !expr.matches(".*[0-9].*")
                || !expr.matches(".*[0-9)]\\s*[+\\-*/%^].*")) {
            return null;
        }
        try {
            Parser parser = new Parser(expr);
            double value = parser.parse();
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return null;
            }
            return format(value);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String format(double value) {
        BigDecimal decimal = new BigDecimal(value).setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        String plain = decimal.toPlainString();
        return plain;
    }

    /** Small recursive descent parser: expr -> term (+|- term)*, with ^ right associative. */
    private static final class Parser {
        private final String mText;
        private int mPos = 0;

        Parser(String text) {
            mText = text;
        }

        double parse() {
            double v = expression();
            skipSpaces();
            if (mPos != mText.length()) {
                throw new IllegalArgumentException("Unexpected input");
            }
            return v;
        }

        private double expression() {
            double v = term();
            while (true) {
                skipSpaces();
                if (match('+')) {
                    v += term();
                } else if (match('-')) {
                    v -= term();
                } else {
                    return v;
                }
            }
        }

        private double term() {
            double v = power();
            while (true) {
                skipSpaces();
                if (match('*')) {
                    v *= power();
                } else if (match('/')) {
                    v /= power();
                } else if (match('%')) {
                    v %= power();
                } else {
                    return v;
                }
            }
        }

        private double power() {
            double base = unary();
            skipSpaces();
            if (match('^')) {
                return Math.pow(base, power());
            }
            return base;
        }

        private double unary() {
            skipSpaces();
            if (match('-')) {
                return -unary();
            }
            if (match('+')) {
                return unary();
            }
            return primary();
        }

        private double primary() {
            skipSpaces();
            if (match('(')) {
                double v = expression();
                skipSpaces();
                if (!match(')')) {
                    throw new IllegalArgumentException("Missing )");
                }
                return v;
            }
            int start = mPos;
            while (mPos < mText.length()
                    && (Character.isDigit(mText.charAt(mPos)) || mText.charAt(mPos) == '.')) {
                mPos++;
            }
            if (start == mPos) {
                throw new IllegalArgumentException("Number expected");
            }
            return Double.parseDouble(mText.substring(start, mPos));
        }

        private boolean match(char c) {
            if (mPos < mText.length() && mText.charAt(mPos) == c) {
                mPos++;
                return true;
            }
            return false;
        }

        private void skipSpaces() {
            while (mPos < mText.length() && Character.isWhitespace(mText.charAt(mPos))) {
                mPos++;
            }
        }
    }
}
