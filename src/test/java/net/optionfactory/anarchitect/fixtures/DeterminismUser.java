package net.optionfactory.anarchitect.fixtures;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneId;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

public class DeterminismUser {

    public String noLocale(String s) {
        return s.toUpperCase();
    }

    public String withLocale(String s) {
        return s.toUpperCase(Locale.ROOT);
    }

    public LocalDate noZone() {
        return LocalDate.now();
    }

    public LocalDate withZone(ZoneId zone) {
        return LocalDate.now(zone);
    }

    public Function<String, String> noLocaleByReference() {
        return String::toLowerCase;
    }

    public Supplier<LocalDate> noZoneByReference() {
        return LocalDate::now;
    }

    public Year noZoneYear() {
        return Year.now();
    }

    public Instant instant() {
        return Instant.now();
    }
}
