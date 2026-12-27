package com.eldanior.system.config;

public final class EldaniorLogger {

    /** Permission admin centralisee — utiliser partout au lieu de hardcoder la string */
    public static final String ADMIN_PERMISSION = "eldanior.command.setlevel";

    /** Scheduler partage pour les taches differees (remplace new Timer() par fichier) */
    public static final java.util.concurrent.ScheduledExecutorService SCHEDULER =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "EldaniorScheduler");
                t.setDaemon(true);
                return t;
            });

    private static final String PREFIX = "[Eldanior] ";
    private static boolean debugMode = false;

    public static void info(String msg) {
        System.out.println(PREFIX + msg);
    }

    public static void warn(String msg) {
        System.err.println(PREFIX + "WARN: " + msg);
    }

    public static void error(String msg) {
        System.err.println(PREFIX + "ERROR: " + msg);
    }

    /** Erreur avec son type et l'endroit du mod ou elle est nee (2026-12-23 : remplace les e.printStackTrace() du mod). */
    public static void error(String msg, Throwable e) {
        if (e == null) { error(msg); return; }
        StackTraceElement at = null;
        for (StackTraceElement el : e.getStackTrace()) {
            if (el.getClassName().startsWith("com.eldanior.")) { at = el; break; }
        }
        if (at == null && e.getStackTrace().length > 0) at = e.getStackTrace()[0];
        System.err.println(PREFIX + "ERROR: " + msg + " - " + e.getClass().getSimpleName() + ": " + e.getMessage()
                + (at != null ? " (" + at.getClassName().substring(at.getClassName().lastIndexOf('.') + 1) + "." + at.getMethodName()
                + ":" + at.getLineNumber() + ")" : ""));
        if (debugMode) e.printStackTrace();
    }

    public static void debug(String msg) {
        if (debugMode) {
            System.out.println(PREFIX + "DEBUG: " + msg);
        }
    }

    public static void setDebugMode(boolean enabled) {
        debugMode = enabled;
        info("Mode debug: " + (enabled ? "ACTIVE" : "DESACTIVE"));
    }

    public static boolean isDebugMode() {
        return debugMode;
    }

    /**
     * Parse un entier de facon securisee. Retourne defaultValue si la string est null ou non numerique.
     * Evite les NumberFormatException dans les handlers GUI.
     */
    public static int parseSafeInt(String s, int defaultValue) {
        if (s == null || s.isEmpty()) return defaultValue;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            warn("parseSafeInt: valeur invalide '" + s + "', utilisation de " + defaultValue);
            return defaultValue;
        }
    }
}
