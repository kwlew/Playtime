package dev.kwlew.playtime.command.executables;

import java.time.Duration;

final class DurationFormat {

    private DurationFormat() {
    }

    static String format(Duration time) {
        StringBuilder text = new StringBuilder();
        if (time.toDays() > 0) text.append(time.toDays()).append("d ");
        if (time.toHours() > 0) text.append(time.toHoursPart()).append("h ");
        if (time.toMinutes() > 0) text.append(time.toMinutesPart()).append("m ");
        return text.append(time.toSecondsPart()).append('s').toString();
    }

}
