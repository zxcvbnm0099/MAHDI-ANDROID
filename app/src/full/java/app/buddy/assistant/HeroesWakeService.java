package app.buddy.assistant;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Continuous foreground wake-word listener for "هيروس" / "HEROES" (MAHDI-ANDROID).
 * Runs even when the screen is off or the app is closed (using a foreground microphone service + partial wake lock).
 * When it hears "هيروس" or "HEROES":
 *   1. Wakes the screen via WakeActivity (respecting Android lock-screen security).
 *   2. If a command immediately follows the wake word, sends it straight to the active agent to control the phone.
 *   3. Otherwise opens the floating bubble panel and starts listening for the user's voice command.
 */
public final class HeroesWakeService extends Service {
    private static final String CHANNEL = "heroes_wake";
    private static final int NOTICE_ID = 420;
    private static final String ACTION_STOP = "app.mahdi.android.HEROES_WAKE_STOP";
    private static final long RESTART_DELAY_MS = 650L;
    private static final long COOLDOWN_MS = 2800L;

    private static final String[] WAKE_WORDS = {
            "هيروس", "هيروز", "هيرو", "هيروش", "يا هيروس", "يا هيروز", "هاي هيروس", "هي هيروس",
            "heroes", "hero", "hey heroes", "hi heroes", "ok heroes", "hiros", "heros"
    };

    private final Handler main = new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private PowerManager.WakeLock partialLock;
    private boolean running;
    private boolean triggering;
    private long lastTriggerAt;
    private final Runnable restartTask = this::startListening;

    static void sync(Context c) {
        if (c == null) return;
        Context app = c.getApplicationContext();
        Intent i = new Intent(app, HeroesWakeService.class);
        if (Prefs.heroesWakeEnabled(app) && hasMicPermission(app)) {
            try {
                if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(i);
                else app.startService(i);
            } catch (Exception ignored) {
            }
        } else {
            try {
                app.stopService(i);
            } catch (Exception ignored) {
            }
        }
    }

    static boolean hasMicPermission(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            Prefs.setHeroesWakeEnabled(this, false);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Prefs.heroesWakeEnabled(this) || !hasMicPermission(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startAsForeground();
        acquirePartialLock();
        running = true;
        main.removeCallbacks(restartTask);
        main.post(restartTask);
        return START_STICKY;
    }

    private void startAsForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL,
                    getString(R.string.mahdi_heroes_channel),
                    NotificationManager.IMPORTANCE_LOW);
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setShowBadge(false);
            ch.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            nm.createNotificationChannel(ch);
        }
        PendingIntent open = PendingIntent.getActivity(this, 4201,
                new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop = PendingIntent.getService(this, 4202,
                new Intent(this, HeroesWakeService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(getString(R.string.mahdi_heroes_notice_title))
                .setContentText(getString(R.string.mahdi_heroes_notice_text))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(null, getString(R.string.mahdi_heroes_stop), stop).build())
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                startForeground(NOTICE_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            } else {
                startForeground(NOTICE_ID, n);
            }
        } catch (Exception ignored) {
            stopSelf();
        }
    }

    private void acquirePartialLock() {
        try {
            if (partialLock == null) {
                PowerManager pm = getSystemService(PowerManager.class);
                if (pm != null) {
                    partialLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mahdi:heroes_wake");
                    partialLock.setReferenceCounted(false);
                }
            }
            if (partialLock != null && !partialLock.isHeld()) partialLock.acquire();
        } catch (Exception ignored) {
        }
    }

    private void startListening() {
        if (!running || triggering || !Prefs.heroesWakeEnabled(this)) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            main.postDelayed(restartTask, 10_000L);
            return;
        }
        // Pause wake listening while the user is actively dictating in the app/bubble
        if (Voice.listening()) {
            main.postDelayed(restartTask, 1500L);
            return;
        }
        destroyRecognizer();
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                }

                @Override
                public void onError(int error) {
                    scheduleRestart(error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 1800L : RESTART_DELAY_MS);
                }

                @Override
                public void onResults(Bundle results) {
                    handleResults(results, true);
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                    handleResults(partialResults, false);
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
            String lang = AppLocale.isArabic(this) ? "ar-SA" : Locale.getDefault().toLanguageTag();
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
            recognizer.startListening(intent);
        } catch (Exception e) {
            scheduleRestart(2500L);
        }
    }

    private void handleResults(Bundle b, boolean isFinal) {
        if (b == null) {
            if (isFinal) scheduleRestart(RESTART_DELAY_MS);
            return;
        }
        ArrayList<String> list = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null) {
            for (String s : list) {
                String tail = extractCommandAfterWake(s);
                if (tail != null) {
                    long now = System.currentTimeMillis();
                    if (now - lastTriggerAt >= COOLDOWN_MS) {
                        lastTriggerAt = now;
                        onWakeDetected(tail);
                        return;
                    }
                }
            }
        }
        if (isFinal) scheduleRestart(RESTART_DELAY_MS);
    }

    /** Returns trailing command text (possibly empty) if text contains "هيروس"/"HEROES"; null otherwise. */
    static String extractCommandAfterWake(String raw) {
        if (raw == null) return null;
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        if (lower.isEmpty()) return null;
        for (String w : WAKE_WORDS) {
            int idx = lower.indexOf(w);
            if (idx >= 0) {
                String after = raw.substring(Math.min(raw.length(), idx + w.length())).trim();
                after = after.replaceFirst("^[,،.:!?\\-]+", "").trim();
                return after;
            }
        }
        return null;
    }

    private void onWakeDetected(String trailingCommand) {
        triggering = true;
        destroyRecognizer();
        wakeScreenAndLaunch(trailingCommand);
        main.postDelayed(() -> {
            triggering = false;
            scheduleRestart(3500L);
        }, 4500L);
    }

    private void wakeScreenAndLaunch(String trailingCommand) {
        // 1. Briefly wake the screen even if it is off
        try {
            PowerManager pm = getSystemService(PowerManager.class);
            if (pm != null && !pm.isInteractive()) {
                @SuppressWarnings("deprecation")
                PowerManager.WakeLock screenLock = pm.newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                                | PowerManager.ACQUIRE_CAUSES_WAKEUP
                                | PowerManager.ON_AFTER_RELEASE,
                        "mahdi:heroes_screen");
                screenLock.acquire(10_000L);
            }
        } catch (Exception ignored) {
        }
        // 2. Wake over lock screen (respecting PIN/pattern/biometric security)
        try {
            Intent wake = new Intent(this, WakeActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                            | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            startActivity(wake);
        } catch (Exception ignored) {
        }
        // 3. Open the floating bubble IMMEDIATELY (zero lag), and retry once at 250ms if service was connecting
        if (!dispatchWakeAction(trailingCommand)) {
            main.postDelayed(() -> dispatchWakeAction(trailingCommand), 250L);
        }
    }

    private boolean dispatchWakeAction(String trailingCommand) {
        try {
            if (trailingCommand != null && !trailingCommand.isEmpty()) {
                ChatHub hub = ChatHub.get(this);
                String agent = Prefs.backend(this);
                Sessions.Session ses = hub.sessions.current;
                if (ses == null) ses = hub.create(agent, true, Prefs.devMode(this));
                hub.sendFromUser(ses, trailingCommand, null, null, null);
                ScreenLayer screen = BuddyCore.get().screen();
                if (screen != null) screen.expand();
                return true;
            }
            ScreenLayer screen = BuddyCore.get().localScreen();
            if (screen != null) {
                screen.expand();
                screen.assist(false);
                return true;
            }
            Intent chat = new Intent(this, ChatActivity.class)
                    .putExtra(ChatActivity.LISTEN, ChatActivity.TALK)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            Sessions.Session s = ChatHub.get(this).sessions.current;
            if (s == null) s = ChatHub.get(this).create(Prefs.backend(this), true, Prefs.devMode(this));
            chat.putExtra("id", s.id);
            startActivity(chat);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        // Keep always-on wake listening alive when the user swipes the app away from Recents
        if (Prefs.heroesWakeEnabled(this) && hasMicPermission(this)) {
            try {
                Intent restart = new Intent(getApplicationContext(), HeroesWakeService.class);
                android.app.PendingIntent pi = android.app.PendingIntent.getService(
                        getApplicationContext(), 4209, restart,
                        android.app.PendingIntent.FLAG_ONE_SHOT | android.app.PendingIntent.FLAG_IMMUTABLE);
                android.app.AlarmManager am = getSystemService(android.app.AlarmManager.class);
                if (am != null) {
                    am.setAndAllowWhileIdle(android.app.AlarmManager.ELAPSED_REALTIME_WAKEUP,
                            android.os.SystemClock.elapsedRealtime() + 1500L, pi);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void scheduleRestart(long delayMs) {
        main.removeCallbacks(restartTask);
        if (running && !triggering && Prefs.heroesWakeEnabled(this)) {
            main.postDelayed(restartTask, delayMs);
        }
    }

    private void destroyRecognizer() {
        try {
            if (recognizer != null) {
                recognizer.cancel();
                recognizer.destroy();
                recognizer = null;
            }
        } catch (Exception ignored) {
            recognizer = null;
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        main.removeCallbacks(restartTask);
        destroyRecognizer();
        try {
            if (partialLock != null && partialLock.isHeld()) partialLock.release();
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }
}
