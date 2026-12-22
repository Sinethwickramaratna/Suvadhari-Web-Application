package com.suvadhari.adminapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import com.suvadhari.adminapi.common.error.ApiException;

import org.junit.jupiter.api.Test;

class PatientIdGeneratorTest {

    @Test
    void prefixIsInitialsBirthYearAndDaysSinceBirthModThousand() {
        // 1995-06-01 -> 2026-12-14 is 11519 days; 11519 % 1000 = 519
        assertThat(PatientIdGenerator.prefix("Amaya", "Perera", LocalDate.of(1995, 6, 1), LocalDate.of(2026, 12, 14)))
                .isEqualTo("AP1995519");
        assertThat(PatientIdGenerator.format("AP1995519", 1)).isEqualTo("AP1995519001P");
        assertThat(PatientIdGenerator.format("AP1995519", 42)).isEqualTo("AP1995519042P");
    }

    @Test
    void daysArePaddedToThreeDigits() {
        // born the same day: 0 days -> "000"; 1000 days -> "000"; 1007 days -> "007"
        LocalDate born = LocalDate.of(2020, 1, 1);
        assertThat(PatientIdGenerator.prefix("kasun", "silva", born, born)).isEqualTo("KS2020000");
        assertThat(PatientIdGenerator.prefix("kasun", "silva", born, born.plusDays(1000))).isEqualTo("KS2020000");
        assertThat(PatientIdGenerator.prefix("kasun", "silva", born, born.plusDays(1007))).isEqualTo("KS2020007");
    }

    @Test
    void initialsAreUpperCaseAsciiOrX() {
        assertThat(PatientIdGenerator.initial("  émile")).isEqualTo('E');
        assertThat(PatientIdGenerator.initial("ömer")).isEqualTo('O');
        assertThat(PatientIdGenerator.initial("අමාලි")).isEqualTo('X'); // Sinhala script
        assertThat(PatientIdGenerator.initial("கமலா")).isEqualTo('X');  // Tamil script
        assertThat(PatientIdGenerator.initial("1abc")).isEqualTo('X');
        assertThat(PatientIdGenerator.initial(" ")).isEqualTo('X');
    }

    @Test
    void birthDateAfterRegistrationIsRejected() {
        assertThatThrownBy(() -> PatientIdGenerator.prefix("A", "B", LocalDate.of(2030, 1, 1), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(ApiException.class);
    }
}
