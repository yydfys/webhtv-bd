package com.fongmi.android.tv.ui.helper;

public final class SeekProgressState {
    public static final long SHOW_DELAY_MS = 200;
    public static final long PENDING_TIMEOUT_MS = 5000;
    private long generation;
    private long startedAtMs;
    private long beginWallMs;
    private boolean pending;
    private boolean sawBuffering;

    public long begin(long nowMs, boolean buffering) {
        generation++;
        startedAtMs = nowMs;
        beginWallMs = System.currentTimeMillis();
        pending = true;
        sawBuffering = buffering;
        return generation;
    }

    public boolean update(long request, boolean buffering, boolean ready, boolean terminal) {
        if (!pending || request != generation) return false;
        sawBuffering |= buffering;
        if (!terminal && !(sawBuffering && ready)) return false;
        pending = false;
        return true;
    }

    public boolean shouldShow(long request, long nowMs) {
        return pending && request == generation && nowMs - startedAtMs >= SHOW_DELAY_MS;
    }

    public boolean isPending() {
        // 超时自动解除：seek 后引擎未经过 BUFFERING 直接 READY 时屏障永不解除，
        // 会堵死所有收圈路径。startedAtMs 是 elapsedRealtime 基准（供 shouldShow），
        // 超时判断另用 begin 时记录的墙钟，避免基准混用。
        if (pending && System.currentTimeMillis() - beginWallMs >= PENDING_TIMEOUT_MS) {
            pending = false;
            sawBuffering = false;
        }
        return pending;
    }

    public void cancel() {
        generation++;
        pending = false;
        sawBuffering = false;
    }
}
