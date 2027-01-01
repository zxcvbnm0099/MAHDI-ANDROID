package app.buddy.assistant;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * Home screen widget showing MAHDI-ANDROID's active agent and profile with quick launch buttons
 * for opening the app, starting a new chat, and opening the Health Dashboard.
 */
public final class MahdiWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        if (context == null || manager == null || appWidgetIds == null) return;
        for (int id : appWidgetIds) {
            updateOne(context, manager, id);
        }
    }

    static void refreshAll(Context context) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            if (mgr == null) return;
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, MahdiWidgetProvider.class));
            if (ids != null && ids.length > 0) {
                for (int id : ids) updateOne(context, mgr, id);
            }
        } catch (Exception ignored) {
        }
    }

    private static void updateOne(Context c, AppWidgetManager mgr, int widgetId) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.mahdi_widget);
        String agent = Account.nameOf(Prefs.backend(c));
        AgentProfiles.Profile profile = AgentProfiles.active(c);
        String status = profile != null ? profile.name + " · " + agent : agent;
        rv.setTextViewText(R.id.mahdi_widget_title, c.getString(R.string.app_name));
        rv.setTextViewText(R.id.mahdi_widget_status, status);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        Intent openIntent = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(R.id.mahdi_widget_root, PendingIntent.getActivity(c, 100, openIntent, flags));

        Intent newChatIntent = new Intent(c, MainActivity.class)
                .putExtra("newChat", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(R.id.mahdi_widget_chat, PendingIntent.getActivity(c, 101, newChatIntent, flags));

        Intent checkIntent = new Intent(c, CheckActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(R.id.mahdi_widget_check, PendingIntent.getActivity(c, 102, checkIntent, flags));

        mgr.updateAppWidget(widgetId, rv);
    }
}
