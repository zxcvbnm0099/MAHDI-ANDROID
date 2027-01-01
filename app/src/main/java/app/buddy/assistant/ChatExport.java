package app.buddy.assistant;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java export/import helpers for conversations in Markdown and JSON formats.
 */
final class ChatExport {
    static final class Entry {
        final String role;
        final String text;

        Entry(String role, String text) {
            this.role = role;
            this.text = text == null ? "" : text;
        }
    }

    static final class BundleData {
        final String title;
        final String agent;
        final String model;
        final List<Entry> messages;

        BundleData(String title, String agent, String model, List<Entry> messages) {
            this.title = title == null ? "" : title;
            this.agent = agent == null ? "" : agent;
            this.model = model == null ? "" : model;
            this.messages = messages;
        }
    }

    private ChatExport() {
    }

    /** Exports a session conversation to readable Markdown. */
    static String toMarkdown(Sessions.Session s) {
        StringBuilder sb = new StringBuilder();
        String title = s.title == null || s.title.trim().isEmpty() ? s.brainName() : s.title.trim();
        sb.append("# ").append(title).append("\n\n");
        sb.append("- **Agent**: ").append(s.backend).append("\n");
        if (s.model != null && !s.model.isEmpty()) sb.append("- **Model**: ").append(s.model).append("\n");
        sb.append("\n---\n\n");
        for (Sessions.Msg m : s.messages) {
            if (m == null || m.thought != null) continue;
            if (m.text == null || m.text.trim().isEmpty()) continue;
            String heading = m.kind == Kind.USER ? "### User" : m.kind == Kind.BUDDY ? "### Assistant" : "### System";
            sb.append(heading).append("\n\n").append(m.text.trim()).append("\n\n");
        }
        return sb.toString();
    }

    /** Exports a session conversation to structured JSON. */
    static String toJson(Sessions.Session s) {
        JSONObject root = new JSONObject();
        try {
            root.put("format", "mahdi-android-chat");
            root.put("version", 1);
            root.put("title", s.title == null ? "" : s.title);
            root.put("agent", s.backend == null ? "" : s.backend);
            root.put("model", s.model == null ? "" : s.model);
            JSONArray arr = new JSONArray();
            for (Sessions.Msg m : s.messages) {
                if (m == null || m.thought != null || m.text == null || m.text.trim().isEmpty()) continue;
                JSONObject row = new JSONObject();
                row.put("role", m.kind == Kind.USER ? "user" : m.kind == Kind.BUDDY ? "assistant" : "note");
                row.put("text", m.text);
                arr.put(row);
            }
            root.put("messages", arr);
        } catch (Exception ignored) {
        }
        return root.toString();
    }

    /** Parses an exported JSON conversation back into structured entries, or null if invalid. */
    static BundleData fromJson(String json) {
        if (json == null || json.trim().isEmpty()) return null;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("messages");
            if (arr == null) return null;
            List<Entry> msgs = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject row = arr.optJSONObject(i);
                if (row == null) continue;
                String role = row.optString("role", "note");
                String text = row.optString("text", "");
                if (!text.trim().isEmpty()) msgs.add(new Entry(role, text));
            }
            return new BundleData(
                    root.optString("title", ""),
                    root.optString("agent", ""),
                    root.optString("model", ""),
                    msgs);
        } catch (Exception e) {
            return null;
        }
    }
}
