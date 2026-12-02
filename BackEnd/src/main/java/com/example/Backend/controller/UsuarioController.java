package com.example.Backend.controller;

import com.example.Backend.dto.AtualizarUsuarioDTO;
import com.example.Backend.dto.CadastroDTO;
import com.example.Backend.dto.UsuarioRespostaDTO;
import com.example.Backend.model.Perfil;
import com.example.Backend.model.Usuario;
import com.example.Backend.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * CRUD de Usuario em /api/usuarios. Todas as rotas exigem token
 * (ver SecurityConfig); o DELETE exige perfil ADMIN.
 *
 * Entra e sai DTO, nunca a entidade: na entrada isso impede que alguem mande
 * "id" ou "perfil" no JSON; na saida, garante que o hash da senha nao vaze.
 */
@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "4. Usuários", description = "Contas de acesso ao painel")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /** 200 com a lista completa. */
    @GetMapping
    public List<UsuarioRespostaDTO> listar() {
        return service.listar().stream().map(UsuarioRespostaDTO::de).toList();
    }

    /** 200 com o registro, ou 404 se o id nao existir. */
    @GetMapping("/{id}")
    public UsuarioRespostaDTO buscar(@PathVariable Long id) {
        return UsuarioRespostaDTO.de(service.buscar(id));
    }

    /** 201 com o header Location apontando para o novo registro. */
    @PostMapping
    public ResponseEntity<UsuarioRespostaDTO> criar(@RequestBody @Valid CadastroDTO corpo) {
        Usuario salvo = service.cadastrar(corpo);
        return ResponseEntity.created(URI.create("/api/usuarios/" + salvo.getId()))
                .body(UsuarioRespostaDTO.de(salvo));
    }

    /**
     * 200 com o registro atualizado. Senha em branco mantem a atual.
     *
     * So o DONO da conta ou um ADMIN pode alterar: sem esta trava, qualquer
     * usuario logado trocaria o e-mail e a senha de outra pessoa (inclusive
     * do ADMIN) so mudando o id na URL. Quem pede vem do token, nunca do corpo.
     */
    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma conta",
            description = "Só o próprio dono da conta ou um ADMIN. Outro usuário recebe 403.")
    public UsuarioRespostaDTO atualizar(@PathVariable Long id,
                                        @RequestBody @Valid AtualizarUsuarioDTO corpo,
                                        @AuthenticationPrincipal Usuario quemPede) {
        if (quemPede == null || (quemPede.getPerfil() != Perfil.ADMIN && !quemPede.getId().equals(id))) {
            throw new AccessDeniedException("Voce so pode alterar a propria conta.");
        }
        return UsuarioRespostaDTO.de(service.atualizar(id, corpo));
    }

    /** 204 sem corpo. Exige perfil ADMIN. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
