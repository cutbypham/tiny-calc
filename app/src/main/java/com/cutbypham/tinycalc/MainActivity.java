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
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.util.List;

public class MainActivity extends Activity {

    private static final String STATE_EXPR = "expr";
    private static final String STATE_CURSOR = "cursor";
    private static final String STATE_JUST_EVALUATED = "just_eval";

    private HistoryStore historyStore;
    private List<HistoryStore.Entry> history;

    private LinearLayout historyContainer;
    private ScrollView historyScroll;
    private EditText etExpression;
    private TextView tvPreview;
    private TextView btnCopy;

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
        etExpression = findViewById(R.id.et_expression);
        tvPreview = findViewById(R.id.tv_preview);
        btnCopy = findViewById(R.id.btn_copy);

        // Never pop up the system keyboard when tapping inside the expression to move the cursor
        etExpression.setShowSoftInputOnFocus(false);

        int initialCursor = 0;
        if (savedInstanceState != null) {
            String saved = savedInstanceState.getString(STATE_EXPR, "");
            expression.setLength(0);
            expression.append(saved);
            initialCursor = Math.max(0, Math.min(saved.length(), savedInstanceState.getInt(STATE_CURSOR, saved.length())));
            justEvaluated = savedInstanceState.getBoolean(STATE_JUST_EVALUATED, false);
        }

        bindButtons();
        renderHistory();
        updateDisplay(initialCursor);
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
                int padH = dp(6);
                v.setPadding(padH, top + dp(6), padH, bottom + dp(8));
                return insets;
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_EXPR, expression.toString());
        outState.putInt(STATE_CURSOR, getCursor());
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

        findViewById(R.id.btn_0).setOnLongClickListener(v -> {
            haptic(v);
            toggleSign();
            return true;
        });

        findViewById(R.id.btn_c).setOnClickListener(v -> {
            haptic(v);
            expression.setLength(0);
            justEvaluated = false;
            updateDisplay(0);
        });
        findViewById(R.id.btn_c).setOnLongClickListener(v -> {
            if (!history.isEmpty()) {
                haptic(v);
                history.clear();
                historyStore.clear();
                renderHistory();
                Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        findViewById(R.id.btn_del).setOnClickListener(v -> {
            haptic(v);
            deleteAtCursor();
        });

        findViewById(R.id.btn_eq).setOnClickListener(v -> {
            haptic(v);
            evaluateFinal();
        });

        btnCopy.setOnClickListener(v -> {
            String preview = tvPreview.getText().toString();
            String value = (!preview.isEmpty() && !preview.equals(getString(R.string.error_text)))
                    ? preview
                    : expression.toString();
            if (!value.isEmpty()) {
                haptic(v);
                copyToClipboard(value);
            }
        });

        // Tapping inside the expression enters edit mode at the tapped position
        etExpression.setOnClickListener(v -> justEvaluated = false);

        // Long-press the expression or tap the live preview to copy straight to clipboard
        etExpression.setOnLongClickListener(v -> {
            String text = expression.toString();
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

    private int getCursor() {
        int sel = etExpression.getSelectionStart();
        if (sel < 0) return expression.length();
        return Math.min(sel, expression.length());
    }

    private void appendDigit(String digit) {
        if (justEvaluated && getCursor() == expression.length()) {
            expression.setLength(0);
            justEvaluated = false;
        } else {
            justEvaluated = false;
        }
        int cursor = getCursor();
        expression.insert(cursor, digit);
        updateDisplay(cursor + digit.length());
    }

    private void appendDot() {
        if (justEvaluated && getCursor() == expression.length()) {
            expression.setLength(0);
        }
        justEvaluated = false;
        int cursor = getCursor();

        // Prevent multiple dots inside the same number segment around the cursor
        for (int i = cursor - 1; i >= 0; i--) {
            char c = expression.charAt(i);
            if (c == '.') return;
            if (isOperator(c) || c == '(' || c == ')' || c == '%') break;
        }
        for (int i = cursor; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c == '.') return;
            if (isOperator(c) || c == '(' || c == ')' || c == '%') break;
        }

        boolean needsZero = (cursor == 0 || isOperator(expression.charAt(cursor - 1)) || expression.charAt(cursor - 1) == '(');
        String insert = needsZero ? "0." : ".";
        expression.insert(cursor, insert);
        updateDisplay(cursor + insert.length());
    }

    private void appendOperator(String op) {
        justEvaluated = false;
        int cursor = getCursor();
        if (cursor == 0) {
            if ("−".equals(op) && (expression.length() == 0 || expression.charAt(0) != '−')) {
                expression.insert(0, op);
                updateDisplay(1);
            }
            return;
        }
        char prev = expression.charAt(cursor - 1);
        if (isOperator(prev)) {
            if ("−".equals(op) && (prev == '×' || prev == '÷')) {
                expression.insert(cursor, op);
                updateDisplay(cursor + 1);
            } else {
                expression.setCharAt(cursor - 1, op.charAt(0));
                updateDisplay(cursor);
            }
        } else if (prev == '(' && !"−".equals(op)) {
            return;
        } else if (prev == '.') {
            expression.deleteCharAt(cursor - 1);
            cursor--;
            if (cursor > 0) {
                expression.insert(cursor, op);
                cursor++;
            }
            updateDisplay(cursor);
        } else {
            expression.insert(cursor, op);
            updateDisplay(cursor + 1);
        }
    }

    private void appendPercent() {
        justEvaluated = false;
        int cursor = getCursor();
        if (cursor == 0) return;
        char prev = expression.charAt(cursor - 1);
        if (Character.isDigit(prev) || prev == ')') {
            expression.insert(cursor, '%');
            updateDisplay(cursor + 1);
        }
    }

    private void toggleSign() {
        justEvaluated = false;
        int cursor = getCursor();
        if (expression.length() == 0) {
            expression.append('−');
            updateDisplay(1);
            return;
        }

        // Find start of the number segment at or before the cursor
        int start = cursor;
        while (start > 0) {
            char c = expression.charAt(start - 1);
            if (Character.isDigit(c) || c == '.') {
                start--;
            } else {
                break;
            }
        }

        // If preceded by a unary minus, remove it
        if (start > 0 && expression.charAt(start - 1) == '−') {
            boolean isUnary = (start - 1 == 0)
                    || isOperator(expression.charAt(start - 2))
                    || expression.charAt(start - 2) == '(';
            if (isUnary) {
                expression.deleteCharAt(start - 1);
                updateDisplay(Math.max(0, cursor - 1));
                return;
            }
            // Binary minus (e.g. 10−5): wrap/replace with +−? Easier: convert to +
            expression.setCharAt(start - 1, '+');
            updateDisplay(cursor);
            return;
        }

        // If preceded by +, flip to −
        if (start > 0 && expression.charAt(start - 1) == '+') {
            expression.setCharAt(start - 1, '−');
            updateDisplay(cursor);
            return;
        }

        // Otherwise insert unary − before the current number segment
        expression.insert(start, '−');
        updateDisplay(cursor + 1);
    }

    private void deleteAtCursor() {
        if (justEvaluated && getCursor() == expression.length()) {
            expression.setLength(0);
            justEvaluated = false;
            updateDisplay(0);
            return;
        }
        justEvaluated = false;
        int cursor = getCursor();
        if (cursor > 0) {
            expression.deleteCharAt(cursor - 1);
            updateDisplay(cursor - 1);
        }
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
            applyDisplaySize(formatted);
            etExpression.setText(formatted);
            etExpression.setSelection(formatted.length());
            tvPreview.setText("");
        } catch (RuntimeException e) {
            tvPreview.setText(R.string.error_text);
        }
    }

    private void updateDisplay(int targetCursor) {
        if (expression.length() == 0) {
            etExpression.setText("");
            etExpression.setTextSize(TypedValue.COMPLEX_UNIT_SP, 76);
            etExpression.setSelection(0);
            tvPreview.setText("");
            return;
        }

        String text = expression.toString();
        applyDisplaySize(text);
        etExpression.setText(text);
        int clamped = Math.max(0, Math.min(text.length(), targetCursor));
        etExpression.setSelection(clamped);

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

        for (final HistoryStore.Entry entry : history) {
            TextView row = new TextView(this);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            row.setGravity(Gravity.END);
            row.setPadding(dp(4), dp(6), dp(4), dp(6));
            row.setText(entry.expression + " = " + entry.result);
            row.setTextColor(getColor(R.color.oled_dim));
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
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

        historyScroll.post(() -> historyScroll.scrollTo(0, historyContainer.getHeight()));
    }

    private void reuseResult(String result) {
        if (justEvaluated || expression.length() == 0) {
            expression.setLength(0);
            expression.append(result);
            justEvaluated = false;
            updateDisplay(result.length());
            return;
        }
        int cursor = getCursor();
        if (cursor > 0 && (isOperator(expression.charAt(cursor - 1)) || expression.charAt(cursor - 1) == '(')) {
            expression.insert(cursor, result);
            updateDisplay(cursor + result.length());
        } else {
            expression.setLength(0);
            expression.append(result);
            updateDisplay(result.length());
        }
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

    private void applyDisplaySize(String text) {
        int len = text.length();
        float size = len <= 7 ? 76 : len <= 10 ? 60 : len <= 14 ? 46 : len <= 18 ? 36 : 28;
        etExpression.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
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

    private boolean isOperator(char c) {
        return c == '+' || c == '−' || c == '×' || c == '÷';
    }
}
