package com.allinedu.gateway.api;

import com.allinedu.gateway.application.GenerationResult;
import com.allinedu.gateway.application.GenerationService;
import com.allinedu.gateway.application.GenerationStatus;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1")
public class GenerateController {

    private static final double DEFAULT_TEMPERATURE = 0.5;

    private final GenerationService service;

    public GenerateController(GenerationService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    public GenerateResponse generate(@Valid @RequestBody GenerateRequest request) {
        double temperature = request.temperature() != null ? request.temperature() : DEFAULT_TEMPERATURE;
        GenerationResult result = service.generate(
                request.system(), request.prompt(), temperature, request.responseSchema());
        return new GenerateResponse(result.text(), result.model(), result.attempts(), result.durationMs());
    }

    @GetMapping("/status")
    public StatusResponse status() {
        GenerationStatus status = service.status();
        return new StatusResponse(status.available(), status.provider(), status.models());
    }
}
