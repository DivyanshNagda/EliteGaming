package com.dnagda.elite;

import android.content.pm.PackageManager;
import android.util.Log;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

import rikka.shizuku.Shizuku;

public class ExecuteADBCommands {
    public static boolean canRunRootCommands() {
        // Safe check for Shizuku availability and granted state
        boolean available;
        try {
            available = Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
        if (!available) return false;
        try {
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void execute(String command, boolean ignoredIsSuperUser){
        execute(new ArrayList<>(Collections.singletonList(command)), ignoredIsSuperUser);
    }

    public static boolean execute(ArrayList<String> commands, boolean ignoredIsSuperUser) {
        if (commands == null || commands.isEmpty()) return false;

        try {
            if (!Shizuku.pingBinder()) {
                Log.w("SHIZUKU", "Service not available");
                return false;
            }
        } catch (Throwable t) {
            Log.w("SHIZUKU", "Binder not received yet", t);
            return false;
        }
        try {
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Log.w("SHIZUKU", "Permission not granted");
                return false;
            }
        } catch (Throwable t) {
            Log.w("SHIZUKU", "Permission check failed (binder not ready)", t);
            return false;
        }

        DataOutputStream os = null;
        Process process = null;
        try {
            process = Shizuku.newProcess(new String[]{"sh"}, null, null);
            os = new DataOutputStream(process.getOutputStream());

            for (String currCommand : commands) {
                os.writeBytes(currCommand + "\n");
                os.flush();
            }

            os.writeBytes("exit\n");
            os.flush();

            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (IOException e) {
            Log.e("SHIZUKU", "IO while executing commands", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.e("SHIZUKU", "Interrupted while waiting", e);
        } catch (Throwable t) {
            Log.e("SHIZUKU", "Unexpected error", t);
        } finally {
            if (os != null) {
                try { os.close(); } catch (IOException ignore) {}
            }
            if (process != null) {
                try { process.destroyForcibly(); } catch (Throwable ignore) {}
            }
        }
        return false;
    }
}


