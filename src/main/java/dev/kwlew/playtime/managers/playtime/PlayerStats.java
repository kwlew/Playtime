package dev.kwlew.playtime.managers.playtime;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

public record PlayerStats(Map<LocalDate, Long> savedDays, long sessionStartTime) {

    public static final PlayerStats EMPTY = new PlayerStats(Map.of());

    public PlayerStats {
        savedDays = Map.copyOf(savedDays);
    }

    public PlayerStats(Map<LocalDate, Long> savedDays) {
        this(savedDays, 0L);
    }

    public boolean isOnline() {
        return sessionStartTime != 0;
    }

    public long getSessionTime() {
        return isOnline() ? System.nanoTime() - sessionStartTime : 0L;
    }

    public long getTotalPlaytime() {
        return getPlaytimeSince(LocalDate.MIN);
    }

    public long getPlaytimeSince(LocalDate firstDay) {
        return getDays().entrySet().stream()
                .filter(entry -> !entry.getKey().isBefore(firstDay))
                .mapToLong(Map.Entry::getValue)
                .sum();
    }

    public Map<LocalDate, Long> getDays() {
        return isOnline() ? addSession(savedDays, getSessionTime(), ZonedDateTime.now()) : savedDays;
    }

    public PlayerStats startSession() {
        if (isOnline()) return this;

        return new PlayerStats(savedDays, System.nanoTime());
    }

    public PlayerStats endSession(long endTime) {
        if (!isOnline()) return this;

        ZonedDateTime end = ZonedDateTime.now().minusNanos(System.nanoTime() - endTime);
        long elapsed = Math.max(0, endTime - sessionStartTime);
        return new PlayerStats(addSession(savedDays, elapsed, end), 0L);
    }

    static Map<LocalDate, Long> addSession(Map<LocalDate, Long> days, long elapsed, ZonedDateTime end) {
        Map<LocalDate, Long> result = new HashMap<>(days);
        ZonedDateTime cursor = end.minusNanos(elapsed);

        while (cursor.toLocalDate().isBefore(end.toLocalDate())) {
            ZonedDateTime midnight = cursor.toLocalDate().plusDays(1).atStartOfDay(end.getZone());
            result.merge(cursor.toLocalDate(), ChronoUnit.NANOS.between(cursor, midnight), Long::sum);
            cursor = midnight;
        }
        result.merge(end.toLocalDate(), ChronoUnit.NANOS.between(cursor, end), Long::sum);
        return result;
    }

}
