package com.example.Backend.controller;

import com.example.Backend.config.ExemplosSwagger;
import com.example.Backend.dto.ClienteDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.example.Backend.service.ClienteValidacaoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Segunda validacao da planilha, agora no servidor.
 *
 *   POST /api/clientes/validar   (exige token, como toda rota fora de /api/auth)
 *
 * Recebe a lista que o Pinia aprovou, valida de novo e devolve a lista
 * padronizada. Sem banco nesta etapa — nao ha Repository nem Entity aqui.
 *
 * Fica num controller separado do ClienteController para deixar claro que
 * este endpoint nao grava nada.
 */
@RestController
@RequestMapping("/api/clientes")
@Tag(name = "2. Envio da planilha", description = "Validação no servidor e envio ao ETL em Python")
public class ClienteValidacaoController {

    private final ClienteValidacaoService service;

    public ClienteValidacaoController(ClienteValidacaoService service) {
        this.service = service;
    }

    /**
     * 200 com a lista padronizada; 400 se algum item reprovar.
     *
     * O @Valid fica DENTRO do List<> para o Spring validar cada cliente. Nesse
     * formato o erro chega como HandlerMethodValidationException (e nao
     * MethodArgumentNotValidException) — o GlobalExceptionHandler trata os dois.
     */
    @PostMapping("/validar")
    @Operation(summary = "Valida a planilha no servidor, sem gravar",
            description = "Refaz as validações do front (never trust the client) e devolve a lista padronizada. "
                    + "Erro em algum item: 400 com o índice da linha, o campo e o motivo.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {
            @ExampleObject(name = "Dois clientes válidos (200)", value = ExemplosSwagger.VALIDAR_OK),
            @ExampleObject(name = "Campos inválidos (400)", value = ExemplosSwagger.VALIDAR_CAMPOS_INVALIDOS),
            @ExampleObject(name = "Código repetido (400)", value = ExemplosSwagger.VALIDAR_CODIGO_REPETIDO),
            @ExampleObject(name = "Segmento não reconhecido (400)", value = ExemplosSwagger.VALIDAR_SEGMENTO_DESCONHECIDO)}))
    public ResponseEntity<List<ClienteDTO>> validar(
            @RequestBody List<@Valid @NotNull ClienteDTO> clientes) {
        return ResponseEntity.ok(service.validarEPreparar(clientes));
    }
}
