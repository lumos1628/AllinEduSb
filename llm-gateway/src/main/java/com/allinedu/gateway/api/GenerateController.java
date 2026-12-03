package com.allinedu.gateway.api;

import com.allinedu.gateway.application.GenerationResult;
import com.allinedu.gateway.application.GenerationService;
import com.allinedu.gateway.application.GenerationStatus;
import com.allinedu.gateway.provider.LlmTurn;
import jakarta.validation.Valid;
import java.util.List;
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
                request.system(),
                request.prompt(),
                temperature,
                request.responseSchema(),
                toTurns(request.history()));
        return new GenerateResponse(result.text(), result.model(), result.attempts(), result.durationMs());
    }

    /** El contrato usa "user"/"assistant"; el modelo del proveedor usa un enum. */
    private static List<LlmTurn> toTurns(List<TurnRequest> history) {
        if (history == null) {
            return List.of();
        }
        return history.stream()
                .map(turn -> new LlmTurn(
                        "assistant".equals(turn.role()) ? LlmTurn.Role.ASSISTANT : LlmTurn.Role.USER,
                        turn.text()))
                .toList();
    }

    @GetMapping("/status")
    public StatusResponse status() {
        GenerationStatus status = service.status();
        return new StatusResponse(status.available(), status.provider(), status.models());
    }
}
