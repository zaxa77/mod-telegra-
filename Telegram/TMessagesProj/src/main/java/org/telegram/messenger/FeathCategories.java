package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/**
 * Discord-like categories for the topics of a forum group. Stored only on this device:
 * Telegram has no such thing on the server.
 */
public class FeathCategories {

    public static class Category {
        public long id;
        public String name;
        public boolean collapsed;
        public final ArrayList<Integer> topics = new ArrayList<>();
    }

    private static final String PREFS = "feathcategories";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(int account, long chatId) {
        return "c_" + account + "_" + chatId;
    }

    public static ArrayList<Category> get(int account, long chatId) {
        final ArrayList<Category> result = new ArrayList<>();
        final String json = prefs().getString(key(account, chatId), null);
        if (json == null) {
            return result;
        }
        try {
            final JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                final JSONObject o = array.getJSONObject(i);
                final Category c = new Category();
                c.id = o.getLong("id");
                c.name = o.getString("name");
                c.collapsed = o.optBoolean("collapsed");
                final JSONArray t = o.optJSONArray("topics");
                if (t != null) {
                    for (int j = 0; j < t.length(); j++) {
                        c.topics.add(t.getInt(j));
                    }
                }
                result.add(c);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return result;
    }

    public static void save(int account, long chatId, ArrayList<Category> list) {
        try {
            final JSONArray array = new JSONArray();
            for (Category c : list) {
                final JSONObject o = new JSONObject();
                o.put("id", c.id);
                o.put("name", c.name);
                o.put("collapsed", c.collapsed);
                final JSONArray t = new JSONArray();
                for (int id : c.topics) {
                    t.put(id);
                }
                o.put("topics", t);
                array.put(o);
            }
            prefs().edit().putString(key(account, chatId), array.toString()).apply();
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static Category create(int account, long chatId, String name) {
        final ArrayList<Category> list = get(account, chatId);
        final Category c = new Category();
        c.id = System.currentTimeMillis();
        c.name = name;
        list.add(c);
        save(account, chatId, list);
        return c;
    }

    public static void rename(int account, long chatId, long categoryId, String name) {
        final ArrayList<Category> list = get(account, chatId);
        for (Category c : list) {
            if (c.id == categoryId) {
                c.name = name;
            }
        }
        save(account, chatId, list);
    }

    public static void delete(int account, long chatId, long categoryId) {
        final ArrayList<Category> list = get(account, chatId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == categoryId) {
                list.remove(i);
                break;
            }
        }
        save(account, chatId, list);
    }

    public static void toggleCollapsed(int account, long chatId, long categoryId) {
        final ArrayList<Category> list = get(account, chatId);
        for (Category c : list) {
            if (c.id == categoryId) {
                c.collapsed = !c.collapsed;
            }
        }
        save(account, chatId, list);
    }

    /** Puts the topic into the category (a topic lives in one category only); categoryId 0 removes it from all. */
    public static void assign(int account, long chatId, int topicId, long categoryId, boolean in) {
        final ArrayList<Category> list = get(account, chatId);
        for (Category c : list) {
            c.topics.remove((Integer) topicId);
            if (in && c.id == categoryId) {
                c.topics.add(topicId);
            }
        }
        save(account, chatId, list);
    }
}
