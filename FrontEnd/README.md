# CTI Insights · Front-end (Âncora)

Interface web do CTI Insights, com a marca **Âncora**. Feita em **Vue 3** para que o usuário envie a planilha de clientes com segurança: ele vê os erros de cada linha **antes** de qualquer gravação, entende como corrigir, libera só as linhas aprovadas e depois acompanha os indicadores da carteira no dashboard.

| | Endereço |
|---|---|
| Aplicação em produção (Vercel) | https://projeto-individual-cti.vercel.app/ |
| Local | http://localhost:5173 |
| API consumida | `VITE_API_URL` → https://patient-compassion-production-93bb.up.railway.app/api |

[← Voltar ao README geral](../README.md)

---

## Sumário

1. [Stack](#stack)
2. [Funções da camada](#funções-da-camada)
3. [O front não acessa o banco](#o-front-não-acessa-o-banco)
4. [Por que validar no front (e por que não basta)](#por-que-validar-no-front-e-por-que-não-basta)
5. [Telas e rotas](#telas-e-rotas)
6. [Arquitetura: View → Store → Service → API](#arquitetura-view--store--service--api)
7. [Estrutura de `src/`](#estrutura-de-src)
8. [Mapa de arquivos por domínio](#mapa-de-arquivos-por-domínio)
9. [Pinia](#pinia)
10. [Axios](#axios)
11. [Vue Router](#vue-router)
12. [Dashboard](#dashboard)
13. [Interface](#interface)
14. [Configuração, execução e build](#configuração-execução-e-build)

---

## Stack

| Pacote | Versão | Uso no projeto |
|---|---|---|
| **Vue 3** | 3.5 | Framework da interface, com **Composition API** e `<script setup>` em todos os componentes |
| **Vite** | 8 | Servidor de desenvolvimento e build de produção |
| **Pinia** | 4 | Estado global: sessão (`auth`) e planilha (`upload`) |
| **Vue Router** | 4.6 | Navegação, layout do painel e guarda de rotas |
| **Axios** | 1.x | Cliente HTTP com interceptors (token e sessão vencida) |
| **Tailwind CSS** | 4 | Estilização, integrado ao Vite pelo `@tailwindcss/vite`; cores da marca definidas como tokens em `style.css` |
| **Chart.js** | 4.5 | Gráficos de barra e rosca do dashboard (importado peça por peça) |
| **SheetJS (`xlsx`)** | 0.20.2 | Leitura da planilha no navegador e exportação de `.xlsx` |
| `@fontsource-variable` | 5 | Fontes Hanken Grotesk e JetBrains Mono servidas pelo próprio site, sem CDN |

---

## Funções da camada

| Função | Telas | Chamadas à API |
|---|---|---|
| **Cadastro e login** | `Registrar`, `Login` | `POST /auth/register`, `POST /auth/login` |
| **Sessão** | todas do painel | `GET /auth/me` ao abrir o painel; logout automático no `401` |
| **Leitura e validação da planilha** (`.xlsx`, `.xls`, `.csv`, até 10 MB) | `Upload`, `Relatorio` | nenhuma: tudo acontece no navegador |
| **Validação no servidor sem gravar** (opcional, para conferência) | `Upload` | `POST /clientes/validar` |
| **Envio das linhas válidas** | `Upload` | `POST /upload` |
| **Histórico de envios** | `Upload`, `Dashboard` | `GET /upload` |
| **Dashboard** | `Dashboard` | `GET /dashboard` |
| **Carteira de clientes**: busca, filtros por nível e segmento, paginação, exclusão e exportação `.xlsx` | `Clientes` | `GET /clientes`, `DELETE /clientes/{id}` |
| **Gestão da conta**: nome, e-mail, cargo; preferência de animação | `Configuracoes` | `GET /auth/me`, `PUT /usuarios/{id}` |

> A gestão de contas de **outros** usuários (listar, criar, excluir) está disponível na API e já tem funções prontas em `services/api.js` (`listarUsuarios`, `criarUsuario`, `removerUsuario`), mas ainda não tem uma tela própria no front.

---

## O front não acessa o banco

O navegador **nunca** fala com o PostgreSQL nem com o serviço Python. Toda informação passa pela API Java:

```mermaid
flowchart LR
    B["Navegador<br/>(Vue)"] -->|"HTTPS + JSON<br/>Bearer token"| J["API Java"]
    J --> DB[("PostgreSQL")]
    J --> P["Python"]
    B -.->|"sem acesso"| DB
    B -.->|"sem acesso"| P
```

Motivos: credenciais de banco no navegador ficariam visíveis para qualquer pessoa (basta abrir o DevTools), e sem o Java no meio não haveria como conferir quem está pedindo nem o que pode ser gravado. O front só conhece uma variável, `VITE_API_URL`, e ela é pública.

---

## Por que validar no front (e por que não basta)

**Ajuda na usabilidade.** A planilha é lida e validada no próprio navegador, sem esperar o servidor:

- o usuário vê **todos** os problemas de uma vez, com a **linha do Excel**, a coluna, o valor e o que fazer;
- não há ida e volta pela rede a cada correção, e a planilha não sai do computador antes de estar boa;
- linhas com erro grave nem são enviadas, o que poupa o servidor e o banco;
- uma barra de progresso real acompanha a leitura de planilhas grandes.

**Não substitui a validação do servidor.** Tudo o que roda no navegador pode ser alterado: dá para editar o JavaScript, mudar a requisição no DevTools ou chamar a API direto pelo Postman. Por isso o Java refaz **todas** as validações (Bean Validation + regras do lote) e o Python ainda confere antes de gravar. A validação do front existe para **a pessoa**; a do servidor existe para **o sistema**.

O mesmo vale para o login: a guarda de rotas só esconde as telas. Quem recusa um pedido sem token válido é o Spring Security.

---

## Telas e rotas

```mermaid
flowchart LR
    H["Home /"] --> L["Login"]
    H --> R["Criar conta"]
    R --> D
    L --> D["Dashboard"]
    D --> U["Enviar planilha"]
    U --> V["Relatório de validação"]
    V -->|"corrige e reenvia"| U
    U -->|"envia as válidas"| D
    D -->|"clique no gráfico"| C["Clientes filtrados"]
```

| Tela | Rota | Acesso | O que faz |
|---|---|---|---|
| `Home` | `/` | Público | Página institucional com números ilustrativos (`data/vitrine.js`) |
| `Login` | `/login` | Só visitante | Entrar; avisa quando a sessão expirou (`?expirada=1`) |
| `Registrar` | `/cadastro` | Só visitante | Criar conta e entrar em seguida |
| `Dashboard` | `/app/dashboard` | Logado | Indicadores, gráficos, análises e últimos envios |
| `Clientes` | `/app/clientes` | Logado | Carteira da base atual com filtros vindos da URL (`?nivel=`, `?segmento=`, `?q=`) |
| `Upload` | `/app/upload` | Logado | Escolher, ler, validar e enviar a planilha; histórico |
| `Relatorio` | `/app/relatorio` | Logado | Relatório completo da validação, filtro por tipo de erro, exportação |
| `Configuracoes` | `/app/configuracoes` | Logado | Perfil e preferências |
| `NaoEncontrado` | qualquer outra | Público | Página 404 |

As telas internas ficam dentro do `AppLayout` (barra lateral + barra superior), que no celular vira uma gaveta.

---

## Arquitetura: View → Store → Service → API

```mermaid
flowchart LR
    CMP["components/<br/>Grafico · Sidebar · Topbar..."] --> V
    V["views/<br/>telas"] -->|"ações e getters"| S["stores/ (Pinia)<br/>auth · upload"]
    V -->|"consultas simples"| A
    S --> A["services/api.js<br/>(Axios)"]
    A -->|"Authorization: Bearer token"| B["API Spring Boot"]
    RT["router/index.js"] -.->|"auth.logado"| S
    S -.->|"token salvo"| LS[("localStorage")]
```

- **Views** cuidam só de exibir e reagir a cliques.
- **Stores** guardam o estado compartilhado e as regras do front: sessão, leitura e validação da planilha, envio.
- **`services/api.js`** é a **única** porta para o back-end: base URL, token, tratamento de erro e uma função por endpoint.
- Telas que só listam dados (`Dashboard`, `Clientes`, histórico do `Upload`) chamam `api` diretamente, porque esse estado não é compartilhado com outras telas.

### Princípios usados

| Princípio | Como aparece |
|---|---|
| **Separação de responsabilidades** | Tela não monta URL nem lê token; store não mexe no DOM; `api.js` não conhece telas. Formatação (`formatar.js`), exportação (`exportar.js`) e preferências (`preferencias.js`) ficam em services próprios |
| **Componentização** | `Grafico.vue` encapsula o Chart.js e é reutilizado em todos os gráficos; `Esqueleto.vue` desenha o carregamento; `NumeroAnimado`, `Sparkline`, `AppIcon`, `MarcaAncora` são peças reaproveitadas |
| **Estado centralizado** | Sessão e planilha vivem no Pinia: o relatório lê os mesmos dados que a tela de envio produziu, sem recalcular nem passar props entre rotas |
| **Fonte única de verdade** | Estatísticas vêm prontas do Python: o dashboard só formata e desenha. Chaves do `localStorage` e rotas públicas existem num lugar só (`api.js`) |
| **Carregamento sob demanda** | Telas do painel com `import()` dinâmico; na tela de Clientes, `exportar.js` só é baixado ao clicar em exportar |

---

## Estrutura de `src/`

```
FrontEnd/
├── index.html
├── vite.config.js            # plugins: Vue e Tailwind
├── vercel.json               # todas as rotas → index.html (SPA)
├── .env.example              # VITE_API_URL
└── src/
    ├── main.js               # cria o app, registra Pinia, Router e a diretiva v-revelar
    ├── App.vue               # só o <RouterView>
    ├── style.css             # Tailwind + tokens de cor e fonte da marca
    ├── router/
    │   └── index.js          # rotas, guarda de navegação, títulos, View Transitions
    ├── stores/
    │   ├── auth.js           # sessão: token, usuário, login, cadastro, logout
    │   └── uploadStore.js    # planilha: leitura, padronização, validação, envio
    ├── services/
    │   ├── api.js            # Axios, interceptors, mensagemDeErro e funções da API
    │   ├── formatar.js       # moeda, percentuais, datas e cores de status/nível
    │   ├── exportar.js       # gera .xlsx da carteira e da planilha tratada
    │   └── preferencias.js   # preferência de animação (sistema, ligada, desligada)
    ├── layouts/
    │   └── AppLayout.vue     # casca do painel: Sidebar + Topbar + conteúdo
    ├── views/                # Home, Login, Registrar, Dashboard, Clientes, Upload,
    │                         # Relatorio, Configuracoes, NaoEncontrado
    ├── components/           # Grafico, Sparkline, NumeroAnimado, Esqueleto,
    │                         # Sidebar, Topbar, AppIcon, MarcaAncora
    ├── directives/
    │   └── revelar.js        # v-revelar: anima a entrada dos blocos ao rolar
    └── data/
        └── vitrine.js        # números ilustrativos da Home (página pública)
```

---

## Mapa de arquivos por domínio

| Domínio | Arquivos |
|---|---|
| **Autenticação e sessão** | `stores/auth.js`, `views/Login.vue`, `views/Registrar.vue`, `views/Configuracoes.vue`, guarda em `router/index.js`, interceptors em `services/api.js` |
| **Planilha** | `stores/uploadStore.js`, `views/Upload.vue`, `views/Relatorio.vue`, `services/exportar.js` |
| **Dashboard** | `views/Dashboard.vue`, `components/Grafico.vue`, `components/Sparkline.vue`, `components/NumeroAnimado.vue` |
| **Carteira** | `views/Clientes.vue`, `services/exportar.js` |
| **Layout e navegação** | `layouts/AppLayout.vue`, `components/Sidebar.vue`, `components/Topbar.vue`, `router/index.js` |
| **Comunicação com a API** | `services/api.js` |
| **Apoio visual** | `services/formatar.js`, `services/preferencias.js`, `directives/revelar.js`, `components/Esqueleto.vue`, `components/AppIcon.vue`, `components/MarcaAncora.vue`, `style.css` |
| **Página pública** | `views/Home.vue`, `data/vitrine.js`, `views/NaoEncontrado.vue` |

---

## Pinia

Cada store tem **state** (os dados), **getters** (valores calculados que se atualizam sozinhos) e **actions** (funções que mudam o state e chamam a API).

### `stores/auth.js` · sessão (setup store)

| Tipo | Nome | Descrição |
|---|---|---|
| State | `token`, `usuario` | Token JWT e dados do usuário, iniciados a partir do `localStorage` |
| Getters | `logado` | `true` quando existe token; usado pela guarda de rotas |
| | `ehAdmin`, `perfil`, `nome`, `email`, `cargo`, `iniciais` | Dados derivados para menu e avatar |
| Actions | `entrar(email, senha)` | `POST /auth/login`; guarda token e usuário |
| | `cadastrar(dados)` | `POST /auth/register` e já faz o login |
| | `revalidar()` | `GET /auth/me`: confere com o servidor se a sessão salva ainda vale |
| | `atualizarPerfil(dados)` | `PUT /usuarios/{id}` (senha vazia mantém a atual) |
| | `sair()` | Limpa state e `localStorage` |

O token fica no `localStorage` (chaves `ancora:token` e `ancora:usuario`) para a sessão sobreviver ao recarregar a página. É o modelo simples, adequado ao projeto; a contrapartida é que um ataque XSS conseguiria lê-lo, e em produção real o caminho seria um cookie `HttpOnly`.

### `stores/uploadStore.js` · planilha (options store)

| Tipo | Nome | Descrição |
|---|---|---|
| State | `arquivo`, `nomeArquivo`, `tamanhoArquivo` | Arquivo escolhido |
| | `dadosTratados`, `colunasDetectadas` | Linhas padronizadas e colunas encontradas no cabeçalho |
| | `erros`, `analise`, `errosTruncados` | Erros em detalhe (até 5000) e contagem por tipo (sem limite) |
| | `carregando`, `etapa`, `progresso` | Leitura em andamento e barra de progresso real |
| | `servidor`, `envio` | Resultado do `POST /clientes/validar` e do `POST /upload` |
| Getters | `registrosAprovados` | Linhas sem erro que bloqueia: **é isto que vai para o servidor** |
| | `totalRegistros`, `registrosComErro`, `registrosValidos`, `percentualValidos` | Números do relatório |
| | `errosPorTipo`, `errosPorCampo` | Tabelas "validação realizada" e "campos mais problemáticos" |
| | `resumoPorSegmento`, `faturamentoTotal`, `clientesNivelA` | Prévia da carteira antes do envio |
| Actions | `processarPlanilha()` | Confere extensão e tamanho, lê a 1ª aba, padroniza e valida em lotes de 400 linhas |
| | `validarNoServidor()` | Envia as linhas aprovadas para `POST /clientes/validar` e converte o índice do erro de volta para a linha do Excel |
| | `enviarParaBackend()` | Envia `{arquivo, recebidas, clientes}` para `POST /upload` |
| | `limpar()` | Reinicia para um novo envio |

### Leitura da planilha

- Aceita `.xlsx`, `.xls` e `.csv` de até **10 MB**; lê a **primeira aba**.
- O `.csv` é decodificado como UTF-8 e, se falhar, como Windows-1252 (CSV do Excel antigo), para `Comércio` não virar `ComÃ©rcio`.
- O cabeçalho é reconhecido por sinônimos, sem acento e sem espaço: `Nome do Cliente`, `nome_cliente` e `cliente` caem no mesmo campo.
- Linhas em branco são ignoradas e cada erro mostra o **número real da linha no Excel** (+2, por causa do cabeçalho).
- Datas do Excel (número de dias), `15/01/2025` e `2025-01-15` viram `aaaa-mm-dd`; datas impossíveis como `30/02` são recusadas.
- O processamento é feito em lotes com `setTimeout(0)` entre eles, para a aba não travar em planilhas grandes.

### Regras de validação

| Tipo | Validação | Bloqueia o envio? |
|---|---|---|
| `obrigatorio` | Nome, segmento e nível sempre; código, consultor, serviço, data e faturamento quando a coluna existe | **Sim** |
| `duplicado` | Mesmo código de cliente (ou CNPJ, ou nome) em outra linha | **Sim** |
| `formato` | Segmento não reconhecido; nível fora de A/B/C; faturamento não numérico ou ≤ 0; data inválida; UF sem 2 letras; CNPJ sem 14 dígitos | **Sim** |
| `email` | E-mail inválido (quando a planilha tem a coluna) | **Sim** |
| `espacos` | Espaços sobrando no início, no fim ou entre palavras | Não: já corrigido na leitura |
| `padronizacao` | Nome do cliente todo em maiúsculas ou todo em minúsculas | Não: só alerta |

Segmentos reconhecidos (sem acento, sem pontuação e sem diferenciar maiúsculas): `IND`/`Industria`/`Industrial` → Indústria, `COM`/`Comercio` → Comércio, `SERV`/`Servico`/`Servicos` → Serviços, `Saude` → Saúde, `EDU`/`Educacao` → Educação, `TI`/`TEC`/`Tecnologia` → Tecnologia. A lista é **a mesma do Java e do Python**: um segmento fora dela (como `Agro`) é barrado aqui, no relatório, em vez de passar e ser recusado só depois do envio. O nível aceita `A`, `a`, `Nível A` ou `Classe A`.

---

## Axios

Toda a comunicação com o back-end está em [`src/services/api.js`](src/services/api.js).

**Instância:** `baseURL` vem de `VITE_API_URL` (padrão `http://localhost:8080/api`), com `Content-Type: application/json`. Não há timeout fixo, porque no plano gratuito o Python pode demorar para "acordar" no primeiro envio.

| Interceptor | O que faz |
|---|---|
| Requisição | Lê o token do `localStorage` e adiciona `Authorization: Bearer <token>` em **toda** chamada |
| Resposta | Se a API responder `401` em uma rota que não é login/cadastro e havia token salvo, a sessão venceu: limpa o `localStorage` e recarrega em `/login?expirada=1` |

**`mensagemDeErro(erro)`** traduz qualquer falha em uma frase para a tela: usa a mensagem do campo (`campos`) quando houver, senão a `mensagem` do back-end; sem resposta, avisa que não foi possível falar com o servidor e mostra o endereço tentado.

| Função | Requisição |
|---|---|
| `login(email, senha)` | `POST /auth/login` |
| `registrar(dto)` | `POST /auth/register` |
| `eu()` | `GET /auth/me` |
| `listarUsuarios()` / `criarUsuario(dto)` | `GET` / `POST /usuarios` |
| `atualizarUsuario(id, dto)` / `removerUsuario(id)` | `PUT` / `DELETE /usuarios/{id}` |
| `listarClientes()` / `removerCliente(id)` | `GET /clientes` / `DELETE /clientes/{id}` |
| `validarClientes(clientes)` | `POST /clientes/validar` |
| `enviarCarteira(dto)` | `POST /upload` |
| `listarLotes()` | `GET /upload` |
| `painel()` | `GET /dashboard` |

---

## Vue Router

- `createWebHistory()`: URLs limpas, sem `#`. O `vercel.json` redireciona qualquer caminho para o `index.html`, então abrir `/app/dashboard` direto funciona.
- Home, Login e Cadastro são carregadas de imediato; as telas do painel usam `import()` e só são baixadas quando a pessoa entra.
- A guarda `beforeEach` consulta `auth.logado`:
  - rota com `meta.exigeLogin` sem login → `/login?redirect=<destino>` (depois do login a pessoa volta para onde queria ir);
  - rota com `meta.somenteVisitante` já logado → Dashboard.
- `afterEach` atualiza o título da aba (`meta.titulo`).
- Transição entre telas pela **View Transitions API** do navegador, respeitando a preferência de animação; sem suporte, a troca acontece normalmente.

---

## Dashboard

A tela consulta `GET /api/dashboard` e `GET /api/upload` ao mesmo tempo (`Promise.allSettled`: se o histórico falhar, o painel aparece mesmo assim). **Nada é calculado no front** além de formatar: os números vêm do JSON que o Python gravou.

| Bloco | Origem no JSON | Componente |
|---|---|---|
| 4 cartões: faturamento total (e média), clientes na base (e consultores), faturamento mediano (e outliers), participação do nível A, com sparkline mensal | `resumo`, `porMes`, `porNivel`, `boxplot` | `NumeroAnimado`, `Sparkline` |
| Leitura da carteira (frases) | `insights` | texto |
| Faturamento por segmento (barras) e distribuição por nível (rosca) | `porSegmento`, `porNivel` | `Grafico` |
| Contratações por mês | `porMes` | `Grafico` |
| Distribuição do faturamento: histograma (Sturges) com Q1, mediana, Q3 e outliers do boxplot | `histograma`, `boxplot` | `Grafico` |
| Serviços mais contratados | `porServico` | `Grafico` |
| Envios recentes com status colorido | `GET /upload` | lista |

O JSON traz ainda `porConsultor`, `correlacao`, `intervaloConfianca` e `topClientes`, que entram nas frases de análise; ficam disponíveis para novos gráficos sem mudar o back-end.

**Gráficos clicáveis:** clicar numa barra de segmento, numa fatia de nível ou num serviço abre a tela de Clientes já filtrada (`/app/clientes?segmento=Indústria`). Sem nenhuma planilha processada, o dashboard explica a situação e leva para **Enviar planilha**.

---

## Interface

| Token | Cor | Uso |
|---|---|---|
| Primária (`emerald-500`) | `#1D9E75` | Botões principais, destaques, status `Processado`, nível A |
| Secundária (`violet-500`) | `#7F77D0` | Nível B |
| Neutro (`zinc-950`) | `#0F1115` | Fundo do painel |
| Erro (`red-500`) | `#E5484D` | Erros e status `Erro` |
| Aviso (`amber-500`) | `#D99A2B` | Status `Processando` |

O nível C usa laranja (`orange-400`). O significado das cores é o mesmo em todas as telas: verde é sucesso, âmbar é espera, vermelho é erro.

As escalas `emerald`, `zinc` e `violet` do Tailwind foram **redefinidas** em `style.css` com as cores da marca, então as classes comuns (`bg-zinc-900`, `text-emerald-400`) já saem na identidade visual. Tipografia: **Hanken Grotesk** (textos e títulos) e **JetBrains Mono** (rótulos e números), servidas localmente.

Outros cuidados: layout responsivo (barra lateral vira gaveta no celular), esqueletos de carregamento com a altura do conteúdo real, estados vazios que indicam o próximo passo e preferência de movimento que segue o sistema operacional (pode ser forçada em **Configurações**).

---

## Configuração, execução e build

**Pré-requisito:** Node.js 20.19 ou superior (exigência do Vite 8).

```bash
cd FrontEnd
npm install
copy .env.example .env        # Linux/macOS: cp .env.example .env
npm run dev                   # http://localhost:5173
```

| Variável | Exemplo | Observação |
|---|---|---|
| `VITE_API_URL` | `http://localhost:8080/api` | Endereço da API **terminando em `/api`**, sem barra no fim |

Variáveis `VITE_` são embutidas no momento do build: ao mudar o `.env`, reinicie o `npm run dev`. A API precisa estar no ar para login, envio e dashboard, e precisa liberar a origem do front no CORS (o `localhost:5173` já vem liberado).

| Comando | O que faz |
|---|---|
| `npm run dev` | Servidor de desenvolvimento com recarga automática |
| `npm run build` | Gera a versão de produção em `dist/` |
| `npm run preview` | Serve o `dist/` localmente para conferência |

**Deploy na Vercel:** projeto com *Root Directory* `FrontEnd`, framework Vite (build `npm run build`, saída `dist`) e a variável `VITE_API_URL=https://patient-compassion-production-93bb.up.railway.app/api` cadastrada em *Environment Variables*. No back-end, `CORS_ORIGINS` deve conter `https://projeto-individual-cti.vercel.app`.

---

## Autoria

Desenvolvido por **Caio Gabriel Lacerda Silva** ([@CaioGabDev](https://github.com/CaioGabDev)) · SENAI Roberto Mange · orientação da Ma. Tatiana Aparecida de Almeida.

[← Voltar ao README geral](../README.md)
