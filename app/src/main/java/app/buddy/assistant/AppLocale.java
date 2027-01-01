package app.buddy.assistant;

import android.app.Activity;
import android.app.LocaleManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;
import android.view.View;

import java.util.Locale;

/**
 * Full in-app language switcher supporting Arabic (RTL), English, French, Spanish, and System default.
 * Uses LocaleManager.setApplicationLocales on Android 13+ (API 33+) and Context configuration wrapping on API 30-32,
 * so strings, layout direction (RTL/LTR), notifications, and BuddyApp static helpers all switch together cleanly.
 */
final class AppLocale {
    private static final String PREF = "mahdi_locale";
    private static final String KEY_CODE = "lang";

    private AppLocale() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    static String code(Context c) {
        try {
            return sp(c).getString(KEY_CODE, "");
        } catch (Throwable ignored) {
            return "";
        }
    }

    static boolean isArabic(Context c) {
        String code = code(c);
        if ("ar".equals(code)) return true;
        if (!code.isEmpty()) return false;
        Locale current = c.getResources().getConfiguration().getLocales().get(0);
        return current != null && "ar".equals(current.getLanguage());
    }

    /** Wraps base Context with the saved app locale and matching RTL/LTR layout direction. */
    static Context wrap(Context base) {
        if (base == null) return null;
        String code = code(base);
        if (code.isEmpty()) return base;
        Locale locale = Locale.forLanguageTag(code);
        Locale.setDefault(locale);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLocales(new LocaleList(locale));
        config.setLayoutDirection(locale);
        return base.createConfigurationContext(config);
    }

    /** Ensures the Activity window decor view uses RTL when Arabic is active. */
    static void applyWindowDirection(Activity a) {
        String code = code(a);
        if (code.isEmpty()) return;
        Locale locale = Locale.forLanguageTag(code);
        int dir = "ar".equals(locale.getLanguage()) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
        a.getWindow().getDecorView().setLayoutDirection(dir);
    }

    /** Persists the selected locale, syncs Android 13+ per-app locale, and recreates the screen cleanly. */
    static void select(Activity a, String code) {
        String normalized = code == null ? "" : code.trim();
        sp(a).edit().putString(KEY_CODE, normalized).apply();
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                LocaleManager lm = a.getSystemService(LocaleManager.class);
                if (lm != null) {
                    LocaleList list = normalized.isEmpty()
                            ? LocaleList.getEmptyLocaleList()
                            : LocaleList.forLanguageTags(normalized);
                    lm.setApplicationLocales(list);
                }
            } catch (Throwable ignored) {
            }
        }
        if (!normalized.isEmpty()) {
            Locale.setDefault(Locale.forLanguageTag(normalized));
        } else {
            Locale.setDefault(LocaleList.getDefault().get(0));
        }
        a.recreate();
    }

    /** Label for the current language option in the user's active language. */
    static String label(Context c) {
        String code = code(c);
        switch (code) {
            case "ar": return c.getString(R.string.mahdi_lang_ar);
            case "en": return c.getString(R.string.mahdi_lang_en);
            case "fr": return c.getString(R.string.mahdi_lang_fr);
            case "es": return c.getString(R.string.mahdi_lang_es);
            default: return c.getString(R.string.mahdi_lang_system);
        }
    }

    static String[][] options(Context c) {
        return new String[][]{
                {"", c.getString(R.string.mahdi_lang_system)},
                {"ar", c.getString(R.string.mahdi_lang_ar)},
                {"en", c.getString(R.string.mahdi_lang_en)},
                {"fr", c.getString(R.string.mahdi_lang_fr)},
                {"es", c.getString(R.string.mahdi_lang_es)},
        };
    }

    static String[][] quickOptions(Context c) {
        return new String[][]{
                {"", c.getString(R.string.mahdi_lang_system)},
                {"ar", c.getString(R.string.mahdi_lang_ar)},
                {"en", c.getString(R.string.mahdi_lang_en)},
        };
    }
}
