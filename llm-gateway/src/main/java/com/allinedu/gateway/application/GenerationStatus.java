package com.allinedu.gateway.application;

import java.util.List;

/** Estado que el core consulta para avisar "la generación no está configurada". */
public record GenerationStatus(boolean available, String provider, List<String> models) {
}
