package com.cutbypham.tinycalc;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight persistent history backed by SharedPreferences (zero extra dependencies).
 */
final class HistoryStore {

    private static final String PREFS_NAME = "tiny_calc_prefs";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_ENTRIES = 100;

    static final class Entry {
        final String expression;
        final String result;

        Entry(String expression, String result) {
            this.expression = expression;
            this.result = result;
        }
    }

    private final SharedPreferences prefs;

    HistoryStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    List<Entry> load() {
        List<Entry> entries = new ArrayList<>();
        String raw = prefs.getString(KEY_HISTORY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                entries.add(new Entry(obj.getString("e"), obj.getString("r")));
            }
        } catch (JSONException ignored) {
            // Corrupt history degrades gracefully to empty.
        }
        return entries;
    }

    void save(List<Entry> entries) {
        int start = Math.max(0, entries.size() - MAX_ENTRIES);
        JSONArray array = new JSONArray();
        try {
            for (int i = start; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                JSONObject obj = new JSONObject();
                obj.put("e", entry.expression);
                obj.put("r", entry.result);
                array.put(obj);
            }
        } catch (JSONException ignored) {
            return;
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply();
    }

    void clear() {
        prefs.edit().remove(KEY_HISTORY).apply();
    }
}
