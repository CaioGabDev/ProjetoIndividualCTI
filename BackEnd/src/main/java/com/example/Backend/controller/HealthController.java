package com.example.Backend.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * GET /api/health - publico. Responde {"status":"ok"} quando a API subiu.
 * E o endereco usado para conferir o deploy na Azure.
 */
@RestController
@Tag(name = "6. Saúde da API", description = "Conferência do deploy")
@SecurityRequirements   // rota publica: sem cadeado no Swagger
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
