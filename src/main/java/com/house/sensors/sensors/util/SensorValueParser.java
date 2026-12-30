package com.house.sensors.sensors.util;

import java.util.regex.Pattern;

/**
 * Single definition of what counts as a valid sensor reading, shared by
 * the Java RAW tier and the SQL aggregated tiers so both accept the same
 * rows. A reading must be a plain decimal and fall strictly inside its
 * plausible range; the sensor's limit values (e.g. -50/150 °C, 0/100 %)
 * are error sentinels, not measurements.
 */
public final class SensorValueParser {

    /** Plain decimal, valid as both a Java and a PostgreSQL POSIX regex. */
    public static final String NUMERIC_REGEX = "^-?[0-9]+(\\.[0-9]+)?$";

    /** Exclusive bounds. */
    public static final double TEMPERATURE_MIN = -40.0;
    public static final double TEMPERATURE_MAX = 80.0;
    public static final double HUMIDITY_MIN = 0.0;
    public static final double HUMIDITY_MAX = 100.0;

    private static final Pattern NUMERIC_PATTERN =
        Pattern.compile(NUMERIC_REGEX);

    private SensorValueParser() {
    }

    public static Double parse(String value) {
        if (value == null || !NUMERIC_PATTERN.matcher(value).matches()) {
            return null;
        }
        return Double.parseDouble(value);
    }

    public static Double parseTemperature(String value) {
        return parseInRange(value, TEMPERATURE_MIN, TEMPERATURE_MAX);
    }

    public static Double parseHumidity(String value) {
        return parseInRange(value, HUMIDITY_MIN, HUMIDITY_MAX);
    }

    /**
     * SQL expression yielding the column as DOUBLE PRECISION, or NULL when
     * it is non-numeric or outside (min, max). Nested CASE guarantees the
     * regex check runs before the cast.
     */
    public static String sqlTemperature(String column) {
        return sqlInRange(column, TEMPERATURE_MIN, TEMPERATURE_MAX);
    }

    public static String sqlHumidity(String column) {
        return sqlInRange(column, HUMIDITY_MIN, HUMIDITY_MAX);
    }

    private static Double parseInRange(String value, double min, double max) {
        Double parsed = parse(value);
        if (parsed == null || parsed <= min || parsed >= max) {
            return null;
        }
        return parsed;
    }

    private static String sqlInRange(String column, double min, double max) {
        String cast = "CAST(%s AS DOUBLE PRECISION)".formatted(column);
        return ("CASE WHEN %1$s ~ '%2$s' THEN CASE WHEN %3$s > %4$s"
            + " AND %3$s < %5$s THEN %3$s END END")
            .formatted(column, NUMERIC_REGEX, cast, min, max);
    }
}
