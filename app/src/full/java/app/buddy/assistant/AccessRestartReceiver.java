package app.buddy.assistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Restores the accessibility service after a reboot or app update when the user still wants
 * phone control enabled (and has not turned it off manually).
 */
public final class AccessRestartReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }
        if (Prefs.accessWanted(context) && !Aside.active()) {
            BuddyService.restoreAccess(context.getApplicationContext());
        }
        if (Prefs.heroesWakeEnabled(context)) {
            HeroesWakeService.sync(context.getApplicationContext());
        }
    }
}
