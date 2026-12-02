package com.example.Backend.controller;

import com.example.Backend.config.ExemplosSwagger;
import com.example.Backend.dto.CadastroDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.example.Backend.dto.LoginDTO;
import com.example.Backend.dto.TokenDTO;
import com.example.Backend.dto.UsuarioRespostaDTO;
import com.example.Backend.model.Usuario;
import com.example.Backend.service.TokenService;
import com.example.Backend.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Porta de entrada da autenticacao, em /api/auth.
 *
 *   POST /api/auth/register  cria a conta (publica)
 *   POST /api/auth/login     troca e-mail+senha por um token (publica)
 *   GET  /api/auth/me        diz quem esta logado (exige token)
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "1. Autenticação", description = "Cadastro, login e usuário logado")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final UsuarioService usuarioService;

    public AuthController(AuthenticationManager authenticationManager,
                          TokenService tokenService,
                          UsuarioService usuarioService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.usuarioService = usuarioService;
    }

    /** 201 com os dados da conta criada (sem a senha). 409 se o e-mail ja existe. */
    @PostMapping("/register")
    @SecurityRequirements   // rota publica: sem cadeado no Swagger
    @Operation(summary = "Cria uma conta",
            description = "Pública. O primeiro usuário do sistema vira ADMIN. Responde 409 se o e-mail já existir "
                    + "e 400 com os campos inválidos.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {
            @ExampleObject(name = "Cadastro válido", value = ExemplosSwagger.CADASTRO),
            @ExampleObject(name = "Cadastro inválido (400)", value = ExemplosSwagger.CADASTRO_INVALIDO)}))
    public ResponseEntity<UsuarioRespostaDTO> register(@RequestBody @Valid CadastroDTO dto) {
        Usuario usuario = usuarioService.cadastrar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioRespostaDTO.de(usuario));
    }

    /**
     * 200 com o token. 401 se o e-mail nao existe OU a senha esta errada.
     *
     * Nao comparamos senha aqui: entregamos as credenciais ao
     * authenticationManager, que busca o usuario pelo AutenticacaoService e
     * deixa o BCrypt decidir. Se ele recusar, lanca AuthenticationException e
     * o GlobalExceptionHandler transforma no 401 generico.
     */
    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Entra e recebe o token",
            description = "Pública. Copie o campo `token` da resposta e cole no botão **Authorize**. "
                    + "E-mail inexistente e senha errada dão a mesma resposta 401.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {
            @ExampleObject(name = "Login válido", value = ExemplosSwagger.LOGIN),
            @ExampleObject(name = "Senha errada (401)", value = ExemplosSwagger.LOGIN_SENHA_ERRADA)}))
    public ResponseEntity<TokenDTO> login(@RequestBody @Valid LoginDTO dto) {
        var credenciais = new UsernamePasswordAuthenticationToken(
                dto.email().trim().toLowerCase(), dto.senha());

        Authentication auth = authenticationManager.authenticate(credenciais);
        Usuario usuario = (Usuario) auth.getPrincipal();

        return ResponseEntity.ok(TokenDTO.de(
                tokenService.gerarToken(usuario),
                tokenService.getMinutosDeValidade(),
                UsuarioRespostaDTO.de(usuario)));
    }

    /**
     * 200 com os dados de quem esta logado; 401 sem token valido.
     *
     * O @AuthenticationPrincipal pega o Usuario que o SecurityFilter colocou
     * no contexto — nao ha busca extra no banco nem id vindo da URL, entao
     * ninguem consegue pedir o perfil de outra pessoa por aqui.
     */
    @GetMapping("/me")
    @Operation(summary = "Mostra quem está logado", description = "Lê o usuário do token. Sem token: 401.")
    public UsuarioRespostaDTO me(@AuthenticationPrincipal Usuario usuario) {
        return UsuarioRespostaDTO.de(usuario);
    }
}
