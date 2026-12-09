package com.docucare.app.controller;

/**
 * Remembers, while the app process is alive, whether the user has unlocked
 * the app with their PIN. These are static, so they are shared by all
 * Activities. If Android kills the process, they reset -> PIN asked again.
 */
public final class Session {

    /** Auto-lock if the app stayed in the background longer than this. */
    public static final long AUTO_LOCK_MS = 30_000;

    public static boolean unlocked = false;

    /** How many of our Activities are currently started (visible). */
    public static int startedActivities = 0;

    /** When the last visible Activity went to the background. */
    public static long backgroundSince = 0;

    private Session() { }
}
