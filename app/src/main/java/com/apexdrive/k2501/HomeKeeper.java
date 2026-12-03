package com.apexdrive.k2501;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * Keeps APEX Drive as the HOME app on firmware that resets the launcher.
 * All attempts go through root; firmware with no su genuinely cannot be
 * changed from an ordinary app, so callers must handle a false result.
 */
final class HomeKeeper {
    static final String PREFS = "apex_home";
    static final String WANT = "want_home";

    private HomeKeeper() {}

    static boolean wants(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(PREFS, 0);
            return p.getBoolean(WANT, false);
        } catch (Exception e) {
            return false;
        }
    }

    static void setWant(Context c, boolean v) {
        try {
            c.getSharedPreferences(PREFS, 0).edit().putBoolean(WANT, v).apply();
        } catch (Exception ignored) {}
    }

    static String currentHome(Context c) {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = c.getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null) return ri.activityInfo.packageName;
        } catch (Exception ignored) {}
        return "";
    }

    static boolean isHome(Context c) {
        String nwd = nwdProp();
        if (nwd.length() > 0) return c.getPackageName().equals(nwd);
        return c.getPackageName().equals(currentHome(c));
    }

    static String nwdProp() {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method get = sp.getMethod("get", String.class);
            Object v = get.invoke(null, "persist.nwd.launcher.default");
            return v == null ? "" : String.valueOf(v).trim();
        } catch (Exception e) {
            return "";
        }
    }

    /** Grants the HOME role and/or sets the preferred home activity via su. */
    static boolean applyRoot(Context c) {
        if (isHome(c)) return true;
        String pkg = c.getPackageName();
        String comp = pkg + "/.MainActivity";
        // Role grant is the supported route on Android 10+; set-home-activity
        // covers older trees and is harmless when the command is unknown.
        runSu("cmd role add-role-holder android.app.role.HOME " + pkg);
        runSu("cmd package set-home-activity --user 0 " + comp);
        runSu("setprop persist.nwd.launcher.default " + pkg);
        settle();
        if (!isHome(c)) runSu("cmd package set-home-activity " + comp);
        settle();
        return isHome(c);
    }

    private static void settle() {
        try { Thread.sleep(700); } catch (InterruptedException ignored) {}
    }

    static String runSu(String command) {
        Process p = null;
        try {
            p = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
            if (!p.waitFor(5, TimeUnit.SECONDS)) {
                p.destroy();
                return null;
            }
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            return p.exitValue() == 0 ? sb.toString() : null;
        } catch (Exception e) {
            return null;
        } finally {
            if (p != null) try { p.destroy(); } catch (Exception ignored) {}
        }
    }
}
