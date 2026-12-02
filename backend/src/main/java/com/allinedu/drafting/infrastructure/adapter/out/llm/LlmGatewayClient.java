package com.allinedu.drafting.infrastructure.adapter.out.llm;

import java.util.List;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * Contrato del llm-gateway (microservicio anticorrupción). Es el único lugar del
 * core que menciona al gateway; el proveedor real (Gemini) queda detrás de él.
 */
@HttpExchange
public interface LlmGatewayClient {

    @PostExchange("/v1/generate")
    GenerateResponse generate(@RequestBody GenerateRequest request);

    @GetExchange("/v1/status")
    StatusResponse status();

    record GenerateRequest(String system, String prompt, double temperature, Object responseSchema) {
    }

    record GenerateResponse(String text, String model, int attempts, long durationMs) {
    }

    record StatusResponse(boolean available, String provider, List<String> models) {
    }
}
