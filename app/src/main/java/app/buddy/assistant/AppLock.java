package app.buddy.assistant;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;

/**
 * Optional biometric / device credential lock using Android's built-in BiometricPrompt (zero external dependencies).
 * Disabled by default so existing users are never unexpectedly locked out.
 */
final class AppLock {
    private static final String PREF = "mahdi_security";
    private static final String KEY_ENABLED = "biometric_lock";
    private static final long TIMEOUT_MS = 30_000L;

    private static volatile boolean unlocked;
    private static volatile long lastBackgroundAt;
    private static volatile boolean prompting;

    private AppLock() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    static boolean enabled(Context c) {
        return sp(c).getBoolean(KEY_ENABLED, false);
    }

    static void setEnabled(Context c, boolean on) {
        sp(c).edit().putBoolean(KEY_ENABLED, on).apply();
        if (on) unlocked = true;
    }

    static boolean available(Context c) {
        if (Build.VERSION.SDK_INT < 30 || c == null) return false;
        try {
            BiometricManager bm = c.getSystemService(BiometricManager.class);
            if (bm == null) return false;
            int auth = BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
            return bm.canAuthenticate(auth) == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static void markBackground() {
        lastBackgroundAt = SystemClock.elapsedRealtime();
    }

    static boolean needsPrompt(Context c) {
        if (!enabled(c) || !available(c)) return false;
        if (!unlocked) return true;
        return lastBackgroundAt > 0 && SystemClock.elapsedRealtime() - lastBackgroundAt > TIMEOUT_MS;
    }

    static void promptIfNeeded(Activity a) {
        if (Build.VERSION.SDK_INT < 30 || prompting || !needsPrompt(a)) return;
        prompting = true;
        try {
            CancellationSignal cancel = new CancellationSignal();
            BiometricPrompt prompt = new BiometricPrompt.Builder(a)
                    .setTitle(a.getString(R.string.app_name))
                    .setSubtitle(a.getString(R.string.mahdi_lock_prompt))
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG
                            | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build();
            prompt.authenticate(cancel, a.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    prompting = false;
                    unlocked = true;
                    lastBackgroundAt = 0;
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    prompting = false;
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                            || errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                        a.moveTaskToBack(true);
                    }
                }

                @Override
                public void onAuthenticationFailed() {
                    // Keep prompting; Android displays retry feedback.
                }
            });
        } catch (Throwable ignored) {
            prompting = false;
        }
    }
}
