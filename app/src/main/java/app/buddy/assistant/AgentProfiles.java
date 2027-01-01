package app.buddy.assistant;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages named agent profiles (e.g. "Work", "Home") storing a preferred agent, model, and developer mode flag.
 * Stored locally in SharedPreferences("mahdi_profiles") as JSON so users can quickly switch setups.
 */
final class AgentProfiles {
    private static final String PREF = "mahdi_profiles";
    private static final String KEY_LIST = "profiles";
    private static final String KEY_ACTIVE = "active_id";

    static final class Profile {
        final String id;
        final String name;
        final String agent;
        final String model;
        final boolean devMode;

        Profile(String id, String name, String agent, String model, boolean devMode) {
            this.id = id;
            this.name = name;
            this.agent = agent;
            this.model = model == null ? "" : model;
            this.devMode = devMode;
        }

        JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id);
                o.put("name", name);
                o.put("agent", agent);
                o.put("model", model);
                o.put("devMode", devMode);
            } catch (Exception ignored) {
            }
            return o;
        }

        static Profile fromJson(JSONObject o) {
            if (o == null) return null;
            String id = o.optString("id", "");
            String name = o.optString("name", "").trim();
            String agent = o.optString("agent", "").trim();
            if (id.isEmpty() || name.isEmpty() || agent.isEmpty()) return null;
            return new Profile(id, name, agent, o.optString("model", ""), o.optBoolean("devMode", false));
        }
    }

    private AgentProfiles() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    static List<Profile> list(Context c) {
        List<Profile> out = new ArrayList<>();
        String raw = sp(c).getString(KEY_LIST, null);
        if (raw != null && !raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    Profile p = Profile.fromJson(arr.optJSONObject(i));
                    if (p != null) out.add(p);
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static void saveAll(Context c, List<Profile> profiles) {
        JSONArray arr = new JSONArray();
        for (Profile p : profiles) arr.put(p.toJson());
        sp(c).edit().putString(KEY_LIST, arr.toString()).apply();
    }

    static Profile add(Context c, String name, String agent, String model, boolean devMode) {
        List<Profile> all = list(c);
        Profile p = new Profile(UUID.randomUUID().toString().substring(0, 8), name.trim(), agent, model, devMode);
        all.add(p);
        saveAll(c, all);
        return p;
    }

    static void remove(Context c, String id) {
        List<Profile> all = list(c);
        all.removeIf(p -> p.id.equals(id));
        saveAll(c, all);
        if (id.equals(activeId(c))) {
            sp(c).edit().remove(KEY_ACTIVE).apply();
        }
    }

    static String activeId(Context c) {
        return sp(c).getString(KEY_ACTIVE, "");
    }

    static Profile active(Context c) {
        String id = activeId(c);
        if (id.isEmpty()) return null;
        for (Profile p : list(c)) {
            if (p.id.equals(id)) return p;
        }
        return null;
    }

    /** Applies the selected profile to app preferences (default agent, model, and developer mode). */
    static void apply(Context c, Profile p) {
        if (p == null) return;
        Prefs.setBackend(c, p.agent);
        Prefs.setDevMode(c, p.devMode);
        sp(c).edit().putString(KEY_ACTIVE, p.id).apply();
        MahdiWidgetProvider.refreshAll(c);
    }
}
