package com.house.sensors.sensors.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SensorValueParserTest {

    @Test
    void shouldParsePlainDecimals() {
        assertThat(SensorValueParser.parse("21.5")).isEqualTo(21.5);
        assertThat(SensorValueParser.parse("-3")).isEqualTo(-3.0);
    }

    @Test
    void shouldReturnNull_whenNull() {
        assertThat(SensorValueParser.parse(null)).isNull();
    }

    // Must reject exactly what the aggregated SQL regex rejects
    @ParameterizedTest
    @ValueSource(strings = {
        "nan", "inf", "ovf", "Infinity", "NaN", "1e3", "+21.5",
        " 21.5", "21.", ".5", "", "garbage"})
    void shouldRejectNonPlainDecimals(String value) {
        assertThat(SensorValueParser.parse(value)).isNull();
    }

    @ParameterizedTest
    @CsvSource({"-39.9", "0", "21.5", "79.9"})
    void shouldAcceptTemperatureInRange(String value) {
        assertThat(SensorValueParser.parseTemperature(value))
            .isEqualTo(Double.parseDouble(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-50.00", "-40", "80", "150.00", "nan"})
    void shouldRejectTemperatureOutOfRange(String value) {
        assertThat(SensorValueParser.parseTemperature(value)).isNull();
    }

    @ParameterizedTest
    @CsvSource({"0.1", "53.4", "99.9"})
    void shouldAcceptHumidityInRange(String value) {
        assertThat(SensorValueParser.parseHumidity(value))
            .isEqualTo(Double.parseDouble(value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "100.00", "-1", "101", "nan"})
    void shouldRejectHumidityOutOfRange(String value) {
        assertThat(SensorValueParser.parseHumidity(value)).isNull();
    }

    @Test
    void shouldBuildSqlRangeCheck_withRegexBeforeCast() {
        assertThat(SensorValueParser.sqlTemperature("temperature"))
            .isEqualTo("CASE WHEN temperature ~ '^-?[0-9]+(\\.[0-9]+)?$'"
                + " THEN CASE WHEN CAST(temperature AS DOUBLE PRECISION) > -40.0"
                + " AND CAST(temperature AS DOUBLE PRECISION) < 80.0"
                + " THEN CAST(temperature AS DOUBLE PRECISION) END END");
    }
}
