package com.allinedu.identity.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.port.in.LoginUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ADAPTADOR DE ENTRADA: traduce HTTP a una llamada al caso de uso de login. */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación")
class AuthController {

    private final LoginUseCase loginUseCase;

    AuthController(LoginUseCase loginUseCase) {
        this.loginUseCase = loginUseCase;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Iniciar sesión", description = "Devuelve un JWT para enviar como 'Authorization: Bearer <token>'.")
    LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return LoginResponse.from(loginUseCase.login(request.email(), request.password()));
    }
}
