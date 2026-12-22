package dev.kwlew.playtime.managers.afk;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.SequencedSet;

class ActivityHistory {

    private static final int REMEMBERED = 64;
    private static final int REQUIRED_SIGNALS = 3;
    private static final int LOOK_STEP = 5;

    private record Angle(int yaw, int pitch) {}

    private final SequencedSet<Object> actions = new LinkedHashSet<>();
    private final SequencedSet<Object> looks = new LinkedHashSet<>();
    private final SequencedSet<Object> turns = new LinkedHashSet<>();
    private final Deque<Long> signals = new ArrayDeque<>();

    private boolean hasLook;
    private float lastYaw;
    private float lastPitch;

    ActivityHistory(long now) {
        for (int i = 0; i < REQUIRED_SIGNALS; i++) signals.add(now);
    }

    long lastActive() {
        return signals.getFirst();
    }

    void recordAction(Object action, long now) {
        if (isNew(actions, action)) signal(now);
    }

    void recordLook(float yaw, float pitch, long now) {
        if (!hasLook) {
            setLook(yaw, pitch);
            isNew(looks, angle(yaw, pitch));
            return;
        }

        Angle turn = angle(yaw - lastYaw, pitch - lastPitch);
        if (turn.yaw() == 0 && turn.pitch() == 0) return;

        setLook(yaw, pitch);
        boolean newLook = isNew(looks, angle(yaw, pitch));
        boolean newTurn = isNew(turns, turn);
        if (newLook && newTurn) signal(now);
    }

    void forgetLook() {
        hasLook = false;
    }

    private void setLook(float yaw, float pitch) {
        hasLook = true;
        lastYaw = yaw;
        lastPitch = pitch;
    }

    private void signal(long now) {
        signals.removeFirst();
        signals.addLast(now);
    }

    private static boolean isNew(SequencedSet<Object> seen, Object value) {
        boolean added = !seen.contains(value);
        seen.addLast(value);
        if (seen.size() > REMEMBERED) seen.removeFirst();
        return added;
    }

    private static Angle angle(float yaw, float pitch) {
        int steps = 360 / LOOK_STEP;
        return new Angle(Math.floorMod(Math.round(yaw / LOOK_STEP), steps), Math.round(pitch / LOOK_STEP));
    }

}
