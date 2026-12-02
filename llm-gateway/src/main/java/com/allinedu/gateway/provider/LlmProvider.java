package com.allinedu.gateway.provider;

import java.util.List;

/**
 * Punto único donde se cambia de proveedor de IA. La aplicación solo usa esta
 * interfaz; GeminiProvider es un detalle reemplazable.
 */
public interface LlmProvider {

    String name();

    boolean isConfigured();

    List<String> models();

    LlmResult generate(String model, LlmRequest request);
}
