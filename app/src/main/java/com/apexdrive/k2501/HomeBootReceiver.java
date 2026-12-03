package com.apexdrive.k2501;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Re-applies the saved HOME choice after a boot or app update. */
public class HomeBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context context, Intent intent) {
        if (!HomeKeeper.wants(context)) return;
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                HomeKeeper.applyRoot(app);
            }
        }).start();
    }
}
