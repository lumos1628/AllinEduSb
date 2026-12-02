package com.allinedu.drafting.infrastructure.adapter.in.rest;

import jakarta.validation.constraints.NotNull;

/** "Mi aula": lo que el docente cuenta de su comunidad y sus materiales. Sin datos de estudiantes. */
public record ClassroomRequest(@NotNull String text) {
}
