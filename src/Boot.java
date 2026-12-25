package lan.home.tvlevel;

import android.content.*;

public final class Boot extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) && Level.saved(context) != 0)
            context.startForegroundService(new Intent(context, Level.class));
    }
}
