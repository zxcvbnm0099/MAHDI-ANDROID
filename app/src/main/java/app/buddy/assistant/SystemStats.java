package app.buddy.assistant;

import android.app.ActivityManager;
import android.content.Context;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Arrays;

/**
 * Lightweight live CPU and RAM sampler with a fixed-size history buffer for the Health Dashboard.
 * Reads /proc/stat (falling back gracefully to 0 when restricted by Android SELinux) and ActivityManager.MemoryInfo.
 */
final class SystemStats {
    static final int HISTORY_SIZE = 30;

    private final float[] cpuHistory = new float[HISTORY_SIZE];
    private final float[] ramHistory = new float[HISTORY_SIZE];
    private int count;
    private long prevTotal;
    private long prevIdle;
    private float lastCpu;
    private float lastRam;
    private long usedRamMb;
    private long totalRamMb;

    /** Captures one sample of CPU % and RAM %. Safe to call off or on a lightweight tick. */
    synchronized void sample(Context c) {
        lastCpu = readCpuPercent();
        readRam(c);
        if (count < HISTORY_SIZE) {
            cpuHistory[count] = lastCpu;
            ramHistory[count] = lastRam;
            count++;
        } else {
            System.arraycopy(cpuHistory, 1, cpuHistory, 0, HISTORY_SIZE - 1);
            System.arraycopy(ramHistory, 1, ramHistory, 0, HISTORY_SIZE - 1);
            cpuHistory[HISTORY_SIZE - 1] = lastCpu;
            ramHistory[HISTORY_SIZE - 1] = lastRam;
        }
    }

    synchronized float cpuPercent() {
        return lastCpu;
    }

    synchronized float ramPercent() {
        return lastRam;
    }

    synchronized long usedRamMb() {
        return usedRamMb;
    }

    synchronized long totalRamMb() {
        return totalRamMb;
    }

    synchronized float[] cpuSamples() {
        return Arrays.copyOf(cpuHistory, count);
    }

    synchronized float[] ramSamples() {
        return Arrays.copyOf(ramHistory, count);
    }

    private float readCpuPercent() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = br.readLine();
            if (line == null || !line.startsWith("cpu ")) return lastCpu;
            String[] p = line.trim().split("\\s+");
            if (p.length < 5) return lastCpu;
            long user = Long.parseLong(p[1]);
            long nice = Long.parseLong(p[2]);
            long sys = Long.parseLong(p[3]);
            long idle = Long.parseLong(p[4]);
            long iowait = p.length > 5 ? Long.parseLong(p[5]) : 0;
            long irq = p.length > 6 ? Long.parseLong(p[6]) : 0;
            long softirq = p.length > 7 ? Long.parseLong(p[7]) : 0;
            long total = user + nice + sys + idle + iowait + irq + softirq;
            long idleAll = idle + iowait;
            if (prevTotal == 0) {
                prevTotal = total;
                prevIdle = idleAll;
                return 0f;
            }
            long dTotal = total - prevTotal;
            long dIdle = idleAll - prevIdle;
            prevTotal = total;
            prevIdle = idleAll;
            if (dTotal <= 0) return lastCpu;
            float pct = (dTotal - dIdle) * 100f / dTotal;
            return Math.max(0f, Math.min(100f, pct));
        } catch (Exception ignored) {
            return 0f;
        }
    }

    private void readRam(Context c) {
        try {
            ActivityManager am = c.getSystemService(ActivityManager.class);
            if (am == null) return;
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            if (mi.totalMem <= 0) return;
            long used = mi.totalMem - mi.availMem;
            totalRamMb = mi.totalMem / (1024L * 1024L);
            usedRamMb = Math.max(0L, used / (1024L * 1024L));
            lastRam = Math.max(0f, Math.min(100f, used * 100f / mi.totalMem));
        } catch (Exception ignored) {
        }
    }
}
