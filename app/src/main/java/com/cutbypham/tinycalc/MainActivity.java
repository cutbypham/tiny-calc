package com.cutbypham.tinycalc;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.util.List;

public class MainActivity extends Activity {

    private static final String STATE_EXPR = "expr";
    private static final String STATE_JUST_EVALUATED = "just_eval";

    private HistoryStore historyStore;
    private List<HistoryStore.Entry> history;

    private LinearLayout historyContainer;
    private ScrollView historyScroll;
    private HorizontalScrollView expressionScroll;
    private TextView tvExpression;
    private TextView tvPreview;
    private TextView btnClearHistory;

    private final StringBuilder expression = new StringBuilder();
    private boolean justEvaluated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        applySystemBarPadding();

        historyStore = new HistoryStore(this);
        history = historyStore.load();

        historyContainer = findViewById(R.id.history_container);
        historyScroll = findViewById(R.id.history_scroll);
        expressionScroll = findViewById(R.id.expression_scroll);
        tvExpression = findViewById(R.id.tv_expression);
        tvPreview = findViewById(R.id.tv_preview);
        btnClearHistory = findViewById(R.id.btn_clear_history);

        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_EXPR, "");
            expression.setLength(0);
            expression.append(saved);
            justEvaluated = savedInstanceState.getBoolean(STATE_JUST_EVALUATED, false);
        }

        bindButtons();
        renderHistory();
        updateDisplay();
        UpdateChecker.check(this, findViewById(R.id.btn_update));
    }

    private void applySystemBarPadding() {
        Window window = getWindow();
        if (window == null) return;
        View root = findViewById(R.id.root);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                int top = insets.getInsets(WindowInsets.Type.systemBars()).top;
                int bottom = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
                int padH = dp(10);
                v.setPadding(padH, top + dp(8), padH, bottom + dp(10));
                return insets;
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_EXPR, expression.toString());
        outState.putBoolean(STATE_JUST_EVALUATED, justEvaluated);
    }

    private void bindButtons() {
        int[] digits = {
                R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3, R.id.btn_4,
                R.id.btn_5, R.id.btn_6, R.id.btn_7, R.id.btn_8, R.id.btn_9
        };
        for (int id : digits) {
            TextView btn = findViewById(id);
            final String value = btn.getText().toString();
            btn.setOnClickListener(v -> {
                haptic(v);
                appendDigit(value);
            });
        }

        bindOp(R.id.btn_add, "+");
        bindOp(R.id.btn_sub, "−");
        bindOp(R.id.btn_mul, "×");
        bindOp(R.id.btn_div, "÷");

        findViewById(R.id.btn_dot).setOnClickListener(v -> {
            haptic(v);
            appendDot();
        });

        findViewById(R.id.btn_percent).setOnClickListener(v -> {
            haptic(v);
            appendPercent();
        });

        findViewById(R.id.btn_paren).setOnClickListener(v -> {
            haptic(v);
            appendParen();
        });

        findViewById(R.id.btn_c).setOnClickListener(v -> {
            haptic(v);
            expression.setLength(0);
            justEvaluated = false;
            updateDisplay();
        });

        findViewById(R.id.btn_del).setOnClickListener(v -> {
            haptic(v);
            if (justEvaluated) {
                expression.setLength(0);
                justEvaluated = false;
            } else if (expression.length() > 0) {
                expression.deleteCharAt(expression.length() - 1);
            }
            updateDisplay();
        });

        findViewById(R.id.btn_eq).setOnClickListener(v -> {
            haptic(v);
            evaluateFinal();
        });

        btnClearHistory.setOnClickListener(v -> {
            haptic(v);
            history.clear();
            historyStore.clear();
            renderHistory();
        });

        // One-tap copy for the active display (result or expression) and live preview
        tvExpression.setOnClickListener(v -> {
            String text = tvExpression.getText().toString();
            if (!text.isEmpty() && !text.equals("0")) {
                haptic(v);
                copyToClipboard(text);
            }
        });
        tvExpression.setLongClickable(true);
        tvExpression.setOnLongClickListener(v -> {
            String text = tvExpression.getText().toString();
            if (!text.isEmpty()) {
                haptic(v);
                copyToClipboard(text);
                return true;
            }
            return false;
        });

        tvPreview.setOnClickListener(v -> {
            String text = tvPreview.getText().toString();
            if (!text.isEmpty() && !text.equals(getString(R.string.error_text))) {
                haptic(v);
                copyToClipboard(text);
            }
        });
    }

    private void bindOp(int id, final String op) {
        findViewById(id).setOnClickListener(v -> {
            haptic(v);
            appendOperator(op);
        });
    }

    private void appendDigit(String digit) {
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
        }
        expression.append(digit);
        updateDisplay();
    }

    private void appendDot() {
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
        }
        // Prevent multiple dots inside the same number segment
        for (int i = expression.length() - 1; i >= 0; i--) {
            char c = expression.charAt(i);
            if (c == '.') return;
            if (isOperator(c) || c == '(' || c == ')' || c == '%') break;
        }
        if (expression.length() == 0 || isOperator(lastChar()) || lastChar() == '(') {
            expression.append('0');
        }
        expression.append('.');
        updateDisplay();
    }

    private void appendOperator(String op) {
        justEvaluated = false;
        if (expression.length() == 0) {
            if ("−".equals(op)) {
                expression.append(op);
                updateDisplay();
            }
            return;
        }
        char last = lastChar();
        if (isOperator(last)) {
            if ("−".equals(op) && (last == '×' || last == '÷')) {
                expression.append(op);
            } else {
                expression.setCharAt(expression.length() - 1, op.charAt(0));
            }
        } else if (last == '(' && !"−".equals(op)) {
            return;
        } else if (last == '.') {
            expression.deleteCharAt(expression.length() - 1);
            if (expression.length() > 0) {
                expression.append(op);
            }
        } else {
            expression.append(op);
        }
        updateDisplay();
    }

    private void appendPercent() {
        justEvaluated = false;
        if (expression.length() == 0) return;
        char last = lastChar();
        if (Character.isDigit(last) || last == ')') {
            expression.append('%');
            updateDisplay();
        }
    }

    private void appendParen() {
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
        }
        int open = 0;
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c == '(') open++;
            else if (c == ')') open--;
        }
        if (expression.length() == 0 || isOperator(lastChar()) || lastChar() == '(') {
            expression.append('(');
        } else if (open > 0 && (Character.isDigit(lastChar()) || lastChar() == ')' || lastChar() == '%')) {
            expression.append(')');
        } else {
            expression.append('(');
        }
        updateDisplay();
    }

    private void evaluateFinal() {
        String expr = expression.toString();
        if (expr.isEmpty()) return;
        try {
            String autoClosed = autoCloseParens(expr);
            BigDecimal result = Evaluator.evaluate(autoClosed);
            String formatted = Evaluator.format(result);

            if (!autoClosed.equals(formatted)) {
                history.add(new HistoryStore.Entry(autoClosed, formatted));
                historyStore.save(history);
                renderHistory();
            }

            expression.setLength(0);
            expression.append(formatted);
            justEvaluated = true;
            tvExpression.setText(formatted);
            tvPreview.setText("");
            scrollExpressionToEnd();
        } catch (RuntimeException e) {
            tvPreview.setText(R.string.error_text);
        }
    }

    private void updateDisplay() {
        if (expression.length() == 0) {
            tvExpression.setText("0");
            tvExpression.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
            tvPreview.setText("");
            return;
        }

        String text = expression.toString();
        tvExpression.setText(text);

        int len = text.length();
        float size = len <= 10 ? 48 : len <= 14 ? 38 : len <= 18 ? 32 : 28;
        tvExpression.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);

        scrollExpressionToEnd();

        if (justEvaluated) {
            tvPreview.setText("");
            return;
        }

        try {
            String autoClosed = autoCloseParens(text);
            BigDecimal result = Evaluator.evaluate(autoClosed);
            String formatted = Evaluator.format(result);
            tvPreview.setText(formatted.equals(text) ? "" : formatted);
        } catch (RuntimeException e) {
            tvPreview.setText("");
        }
    }

    private void renderHistory() {
        historyContainer.removeAllViews();
        btnClearHistory.setVisibility(history.isEmpty() ? View.INVISIBLE : View.VISIBLE);

        for (final HistoryStore.Entry entry : history) {
            TextView row = new TextView(this);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            row.setGravity(Gravity.END);
            row.setPadding(dp(4), dp(7), dp(4), dp(7));
            row.setText(entry.expression + " = " + entry.result);
            row.setTextColor(getColor(R.color.oled_dim));
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            row.setFontFeatureSettings("tnum");
            row.setClickable(true);
            row.setSoundEffectsEnabled(false);
            row.setOnClickListener(v -> {
                haptic(v);
                reuseResult(entry.result);
            });
            row.setOnLongClickListener(v -> {
                haptic(v);
                copyToClipboard(entry.result);
                return true;
            });
            historyContainer.addView(row);
        }

        historyScroll.post(() -> historyScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void reuseResult(String result) {
        if (justEvaluated || expression.length() == 0) {
            expression.setLength(0);
            expression.append(result);
            justEvaluated = false;
        } else {
            char last = lastChar();
            if (isOperator(last) || last == '(') {
                expression.append(result);
            } else {
                expression.setLength(0);
                expression.append(result);
            }
        }
        updateDisplay();
    }

    private String autoCloseParens(String raw) {
        int open = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '(') open++;
            else if (c == ')') open--;
        }
        if (open <= 0) return raw;
        StringBuilder sb = new StringBuilder(raw);
        for (int i = 0; i < open; i++) {
            sb.append(')');
        }
        return sb.toString();
    }

    private void scrollExpressionToEnd() {
        expressionScroll.post(() -> expressionScroll.fullScroll(View.FOCUS_RIGHT));
    }

    private char lastChar() {
        return expression.charAt(expression.length() - 1);
    }

    private boolean isOperator(char c) {
        return c == '+' || c == '−' || c == '×' || c == '÷';
    }

    private void copyToClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText("Tiny Calc", text));
        Toast.makeText(this, "Copied: " + text, Toast.LENGTH_SHORT).show();
    }

    private void haptic(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
