package app.buddy.assistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/**
 * Handles callbacks from Android's in-app PackageInstaller.Session so updates stay inside MAHDI-ANDROID
 * and show a clear status message (including signature mismatch guidance if replacing a differently-signed build).
 */
public final class UpdateInstallReceiver extends BroadcastReceiver {
    static final String ACTION_STATUS = "app.mahdi.android.UPDATE_INSTALL_STATUS";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !ACTION_STATUS.equals(intent.getAction())) return;
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(confirm);
                } catch (Exception e) {
                    showToast(context, context.getString(R.string.mahdi_update_install_failed, String.valueOf(e.getMessage())));
                }
            }
            return;
        }
        if (status == PackageInstaller.STATUS_SUCCESS) {
            Updates.cancel(context);
            return;
        }
        String raw = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        if (status == PackageInstaller.STATUS_FAILURE_CONFLICT) {
            showToast(context, context.getString(R.string.mahdi_update_signature_mismatch));
        } else if (status != PackageInstaller.STATUS_FAILURE_ABORTED) {
            showToast(context, context.getString(R.string.mahdi_update_install_failed,
                    raw == null || raw.isEmpty() ? "status " + status : raw));
        }
    }

    private static void showToast(Context c, String msg) {
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(c, msg, Toast.LENGTH_LONG).show());
    }
}
