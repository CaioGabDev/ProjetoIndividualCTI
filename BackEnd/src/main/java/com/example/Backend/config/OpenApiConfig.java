package com.example.Backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Documentacao interativa da API (Swagger UI), em /swagger-ui.html.
 *
 * O springdoc le os controllers e monta a especificacao sozinho. Aqui so
 * entram tres coisas que ele nao adivinha:
 *
 *   - titulo e descricao da API;
 *   - o esquema "bearerAuth": e ele que faz aparecer o botao "Authorize", onde
 *     se cola o token do login uma vez e todas as chamadas seguintes ja vao
 *     com o header Authorization: Bearer <token>;
 *   - o servidor "/" (relativo): a pagina chama a API no mesmo endereco em que
 *     foi aberta. Na nuvem o HTTPS termina no proxy, e um endereco absoluto
 *     montado pelo Spring sairia "http://" e o navegador bloquearia.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_TOKEN = "bearerAuth";

    @Bean
    public OpenAPI documentacao() {
        return new OpenAPI()
                .info(new Info()
                        .title("CTI Insights — API Java")
                        .version("1.0")
                        .description("""
                                API REST do CTI Insights: autenticação JWT, validação da planilha no \
                                servidor e envio das linhas ao serviço Python.

                                **Como testar as rotas protegidas**
                                1. Em *1. Autenticação*, rode **POST /api/auth/register** (só na primeira vez) e \
                                **POST /api/auth/login** usando os exemplos prontos.
                                2. Copie o valor de `token` da resposta.
                                3. Clique em **Authorize** (cadeado no topo), cole o token e confirme.

                                Rotas com cadeado exigem o token; sem ele a resposta é **401**."""))
                .servers(List.of(new Server().url("/").description("Este servidor")))
                .components(new Components().addSecuritySchemes(ESQUEMA_TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Cole só o token, sem a palavra Bearer.")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_TOKEN));
    }
}
