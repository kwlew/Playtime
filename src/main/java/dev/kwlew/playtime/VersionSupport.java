package dev.kwlew.playtime;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VersionSupport {

    private static final Pattern VERSION = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?.*");

    private VersionSupport() {}

    public static boolean supports(String version) {
        return isAtLeast(version, 26, 4, 0);
    }

    private static boolean isAtLeast(String version, int reqMajor, int reqMinor, int reqPatch) {
        Matcher matcher = VERSION.matcher(version);

        if (!matcher.matches()) {
            return false;
        }

        int major =  Integer.parseInt(matcher.group(1));
        int minor = Integer.parseInt(matcher.group(2));
        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));

        return major > reqMajor || (major == reqMajor && (minor > reqMinor || (minor == reqMinor && patch >= reqPatch)));
    }

}
