package dev.kwlew.playtime.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class PlaytimeTracker {

    private final Map<UUID, Long> sessions =  new HashMap<>();
    private final Map<UUID, Long> playtimes =  new HashMap<>();

    public void putSession(UUID uuid, long time) {
        sessions.put(uuid, time);
    }

    public void removeSession(UUID uuid) {
        Long sessionTime = sessions.remove(uuid);
        if (sessionTime == null) return;

        long elapsed = System.nanoTime() - sessionTime;

        playtimes.merge(uuid, elapsed, Long::sum);
    }

    public long getSessionTime(UUID uuid) {
        Long sessionTime = sessions.get(uuid);

        return sessionTime == null ? 0 : System.nanoTime() - sessionTime;
    }

    public long getPlaytime(UUID uuid) {
        return playtimes.getOrDefault(uuid, 0L) + getSessionTime(uuid);
    }

    public long getPlaytimeSeconds(UUID uuid) {
        return TimeUnit.NANOSECONDS.toSeconds(getPlaytime(uuid));
    }

}
