package com.zvicraft.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Runs tasks on the server thread after a delay, counted in server ticks.
 *
 * Use this instead of Thread.sleep: sleeping inside server.execute() blocks the
 * main server thread and freezes the whole server.
 */
public final class ServerScheduler {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private ServerScheduler() {}

    /** Run {@code action} on the server thread after {@code delayTicks} ticks (20 ticks = 1 second). */
    public static void runLater(int delayTicks, Runnable action) {
        synchronized (PENDING) {
            PENDING.add(new Task(Math.max(1, delayTicks), action));
        }
    }

    /** Call once per server tick (from END_SERVER_TICK). */
    public static void tick() {
        synchronized (PENDING) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task task = it.next();
            if (--task.ticksLeft <= 0) {
                it.remove();
                try {
                    task.action.run();
                } catch (Exception e) {
                    System.err.println("Scheduled task failed: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }

    /** Drop all pending tasks (call when the server stops). */
    public static void clear() {
        synchronized (PENDING) {
            PENDING.clear();
        }
        TASKS.clear();
    }

    private static final class Task {
        int ticksLeft;
        final Runnable action;

        Task(int ticksLeft, Runnable action) {
            this.ticksLeft = ticksLeft;
            this.action = action;
        }
    }
}
