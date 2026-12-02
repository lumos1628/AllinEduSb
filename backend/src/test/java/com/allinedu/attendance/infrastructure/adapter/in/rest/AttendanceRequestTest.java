package com.allinedu.attendance.infrastructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.attendance.domain.model.EstadoAsistencia;
import org.junit.jupiter.api.Test;

class AttendanceRequestTest {

    @Test
    void status_manda_sobre_present() {
        var entrada = new AttendanceRequest.AttendanceEntry(1L, true, "AUSENTE");

        assertThat(entrada.toMark().status()).isEqualTo(EstadoAsistencia.AUSENTE);
    }

    @Test
    void present_se_usa_cuando_no_llega_status() {
        assertThat(new AttendanceRequest.AttendanceEntry(1L, true, null).toMark().status())
                .isEqualTo(EstadoAsistencia.PRESENTE);
        assertThat(new AttendanceRequest.AttendanceEntry(1L, false, null).toMark().status())
                .isEqualTo(EstadoAsistencia.AUSENTE);
    }
}
