package dev.smparsenal.ability;

import dev.smparsenal.SmpArsenal;

import java.util.ArrayList;
import java.util.List;

/** Runs long abilities across server ticks with a shared per-tick TNT budget. */
public final class TaskScheduler {
    public interface Task {
        /** @return true when finished (task is then removed). */
        boolean tick(Budget budget);
    }

    public static final class Budget {
        public int tnt;
        Budget(int tnt) { this.tnt = tnt; }
    }

    private final SmpArsenal plugin;
    private final List<Task> tasks = new ArrayList<>();

    public TaskScheduler(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    public void add(Task t) { tasks.add(t); }

    public void tick(int tntPerTick) {
        if (tasks.isEmpty()) return;
        Budget budget = new Budget(tntPerTick);
        for (int i = 0; i < tasks.size(); i++) {
            boolean done;
            try {
                done = tasks.get(i).tick(budget);
            } catch (RuntimeException e) {
                plugin.getLogger().severe("Ability task failed and was removed: " + e);
                done = true;
            }
            if (done) { tasks.remove(i); i--; }
        }
    }

    public int active() { return tasks.size(); }

    public int clear() { int n = tasks.size(); tasks.clear(); return n; }
}
