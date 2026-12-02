<div align="center">

<img src="https://img.shields.io/badge/SENAI-Roberto%20Mange-E31937?style=for-the-badge" alt="SENAI Roberto Mange" />
<img src="https://img.shields.io/badge/Projeto%20Integrador-2%C2%BA%20semestre%2F2026-1D9E75?style=for-the-badge" alt="Projeto Integrador" />
<img src="https://img.shields.io/badge/status-em%20produ%C3%A7%C3%A3o-1D9E75?style=for-the-badge" alt="status" />

# ⚓ CTI Insights · Âncora

**Sistema web que transforma a planilha de clientes da CTI em indicadores e análises.**

[Aplicação](https://projeto-individual-cti.vercel.app/) ·
[API Java](https://patient-compassion-production-93bb.up.railway.app/swagger-ui.html) ·
[API Python](https://projetoindividualcti-production.up.railway.app/docs)

</div>

---

## Sumário

1. [O que é o projeto](#o-que-é-o-projeto)
2. [Papel de cada pasta](#papel-de-cada-pasta)
3. [Arquitetura](#arquitetura)
4. [Caminho de uma planilha](#caminho-de-uma-planilha)
5. [Banco de dados](#banco-de-dados)
6. [Endereços de produção](#endereços-de-produção)
7. [Como rodar no computador](#como-rodar-no-computador)
8. [Variáveis de ambiente](#variáveis-de-ambiente)
9. [Testes rápidos](#testes-rápidos)
10. [Documentação de cada camada](#documentação-de-cada-camada)
11. [Autoria](#autoria)

---

## O que é o projeto

A CTI controla a carteira de clientes em planilhas de Excel preenchidas à mão. O mesmo segmento aparece escrito de vários jeitos (`IND.`, `Industria`, `Indústria`), nomes de consultor chegam em maiúsculas ou com espaços sobrando, e não há como responder rápido perguntas como "qual segmento traz mais faturamento?".

O **CTI Insights** (interface com a marca **Âncora**) resolve isso em três passos:

1. **Enviar:** o usuário escolhe a planilha (`.xlsx`, `.xls` ou `.csv`) e o navegador lê e valida cada linha, mostrando um relatório de erros antes de qualquer gravação.
2. **Validar de novo e processar:** as linhas aprovadas vão para a API em Java, que valida tudo outra vez e repassa ao serviço em Python. O Python padroniza os dados, calcula as estatísticas e grava no PostgreSQL.
3. **Analisar:** o dashboard mostra indicadores, gráficos e frases de análise calculadas para a carteira, e a tela de clientes permite filtrar e exportar a base.

Projeto Integrador do curso técnico em **Desenvolvimento de Sistemas** do **SENAI Roberto Mange**, integrando as unidades curriculares de Front-end, Back-end, Ciência de Dados e Computação em Nuvem.

---

## Papel de cada pasta

```
ProjetoIndividualCTI/
├── FrontEnd/            # interface web: Vue 3, Pinia, Vue Router, Axios, Tailwind, Chart.js
├── BackEnd/             # API REST: Java + Spring Boot, segurança JWT, validação, chamada ao Python
├── analytics-python/    # ETL e estatística: FastAPI, NumPy, SciPy, SQLAlchemy
└── .github/workflows/   # pipelines de build e deploy (GitHub Actions)
```

| Pasta | Responsabilidade | Fala com | Acessa o banco? |
|---|---|---|---|
| [`FrontEnd/`](FrontEnd/README.md) | Telas, login, leitura e 1ª validação da planilha no navegador, dashboard | Somente a API Java | **Não** |
| [`BackEnd/`](BackEnd/README.md) | Autenticação e autorização (JWT), 2ª validação no servidor, controle do lote, leitura dos dados para as telas | Banco e API Python | Sim: usuários, controle de lotes e leitura |
| [`analytics-python/`](analytics-python/README.md) | Limpeza, padronização, estatísticas, frases de análise e gravação dos dados analíticos | Somente o banco | Sim: clientes, contratos e estatísticas |

Cada camada tem uma responsabilidade só: o front cuida da experiência do usuário, o Java cuida de **quem pode fazer o quê** e de **o que pode entrar**, e o Python cuida de **o que os dados dizem**.

---

## Arquitetura

```mermaid
flowchart LR
    U(("Usuário"))

    subgraph Vercel
        F["FrontEnd<br/>Vue 3 + Pinia + Axios"]
    end

    subgraph Railway
        J["BackEnd<br/>Spring Boot · porta 8080"]
        P["analytics-python<br/>FastAPI · porta 8000"]
    end

    DB[("PostgreSQL")]

    U -->|"navegador"| F
    F -->|"HTTPS + JSON<br/>Authorization: Bearer token JWT"| J
    J -->|"POST /etl<br/>X-ETL-Key"| P
    J -->|"Spring Data JPA (JDBC)<br/>usuarios · upload_lote · leituras"| DB
    P -->|"SQLAlchemy (psycopg)<br/>cliente · contrato · estatistica_lote"| DB
```

**Regras da arquitetura**

- O **front nunca acessa o banco** e nunca chama o Python: toda requisição passa pela API Java, que confere o token.
- O **front nunca chama o Python**. A rota que grava (`POST /etl`) exige a chave `X-ETL-Key` combinada com o Java quando `ETL_API_KEY` está preenchida. As rotas de consulta do Python (`/saude`, `/docs` e `/testar`, que calcula sem gravar) são públicas.
- Os dois serviços de back-end usam **o mesmo banco PostgreSQL**. As tabelas são criadas pelo Hibernate quando o Java sobe (`ddl-auto=update`); o Python só lê e grava nelas.
- As senhas, a chave do JWT e a chave do ETL ficam em **variáveis de ambiente**, nunca no Git.

---

## Caminho de uma planilha

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuário
    participant F as FrontEnd (Pinia)
    participant J as BackEnd (Spring)
    participant P as analytics-python
    participant DB as PostgreSQL

    U->>F: escolhe a planilha
    F->>F: lê com SheetJS, padroniza e valida linha a linha
    F-->>U: relatório de validação (erros por linha e coluna)
    U->>F: envia as linhas aprovadas
    F->>J: POST /api/upload {arquivo, recebidas, clientes[]}
    J->>J: Bean Validation + ClienteValidacaoService (valida de novo)
    J->>DB: cria upload_lote com status AGUARDANDO_ETL
    J->>P: POST /etl {loteId, recebidas, linhas[]} + X-ETL-Key
    P->>DB: lote → PROCESSANDO
    P->>P: limpeza.py → analise.py → insights.py
    P->>DB: grava cliente, consultor, servico, contrato, estatistica_lote
    P->>DB: lote → PROCESSADO (ou ERRO com o motivo)
    P-->>J: 200 {ok: true}
    J->>DB: relê o lote
    J-->>F: 201 com o lote PROCESSADO
    U->>F: abre o dashboard
    F->>J: GET /api/dashboard
    J->>DB: último lote PROCESSADO + JSON de estatísticas
    J-->>F: {lote, resultado}
```

A planilha é validada **três vezes**: no navegador (para o usuário corrigir na hora), no Java (porque o navegador pode ser burlado) e no Python (proteção final antes de gravar). Cada camada recusa o que não consegue tratar com segurança.

---

## Banco de dados

```mermaid
erDiagram
    UPLOAD_LOTE ||--o{ CLIENTE : "origina"
    UPLOAD_LOTE ||--o{ ESTATISTICA_LOTE : "gera"
    CONSULTOR ||--o{ CLIENTE : "atende"
    CLIENTE ||--o{ CONTRATO : "possui"
    SERVICO ||--o{ CONTRATO : "compõe"
    CLIENTE ||--o{ INSIGHTS : "recebe"
    CONTRATO ||--o{ INSIGHTS : "recebe"

    USUARIOS {
        bigint id PK
        varchar nome
        varchar email UK
        varchar cargo
        varchar senha "hash BCrypt"
        varchar perfil "USER ou ADMIN"
        timestamp criado_em
    }
    UPLOAD_LOTE {
        bigint id PK
        varchar arquivo
        varchar status "AGUARDANDO_ETL, PROCESSANDO, PROCESSADO, ERRO"
        varchar mensagem
        int linhas_recebidas
        int linhas_validas
        varchar enviado_por
        timestamp enviado_em
    }
    CLIENTE {
        bigint id PK
        bigint lote_id FK
        varchar codigo_cti
        varchar nome
        bigint consultor_id FK
        varchar segmento
        varchar nivel "A, B ou C"
        numeric faturamento_anual
        varchar cidade
        varchar uf
    }
    CONSULTOR {
        bigint id PK
        varchar nome UK
        varchar matricula UK
    }
    SERVICO {
        bigint id PK
        varchar nome UK
        varchar categoria
    }
    CONTRATO {
        bigint id PK
        bigint cliente_id FK
        bigint servico_id FK
        date data_contratacao
        date data_fim
        numeric valor
        boolean ativo
    }
    ESTATISTICA_LOTE {
        bigint id PK
        bigint lote_id FK
        timestamp gerado_em
        text resultado "JSON calculado pelo Python"
    }
    INSIGHTS {
        bigint id PK
        varchar tipo
        varchar descricao
        timestamp gerado_em
        bigint cliente_id FK
        bigint contrato_id FK
    }
    TELEMETRIAS {
        bigint id PK
        varchar evento
        varchar origem
        varchar mensagem
        timestamp data_hora
    }
```

| Tabela | Quem cria a estrutura | Quem grava os dados |
|---|---|---|
| `usuarios` | Hibernate (Java) | Java: cadastro, edição e exclusão de contas |
| `upload_lote` | Hibernate (Java) | Java cria o lote (`AGUARDANDO_ETL`); Python muda para `PROCESSANDO` e `PROCESSADO` ou `ERRO` |
| `cliente`, `contrato`, `estatistica_lote` | Hibernate (Java) | **Python**, a cada planilha processada |
| `consultor`, `servico` | Hibernate (Java) | Python cria quando encontra um nome novo (o Java também expõe um CRUD auxiliar) |
| `telemetrias` | Hibernate (Java) | Java registra cada upload concluído ou com erro |
| `insights` | Hibernate (Java) | CRUD auxiliar do Java (as frases do dashboard ficam no JSON de `estatistica_lote`) |

Cada envio de planilha vira um **lote**. Os clientes ficam ligados ao lote que os trouxe, e o dashboard e a tela de clientes mostram sempre o **último lote processado** (a "base atual").

---

## Endereços de produção

| Serviço | Plataforma | Endereço |
|---|---|---|
| Aplicação (FrontEnd) | Vercel | https://projeto-individual-cti.vercel.app/ |
| API Java · health check | Railway | https://patient-compassion-production-93bb.up.railway.app/api/health |
| API Java · Swagger | Railway | https://patient-compassion-production-93bb.up.railway.app/swagger-ui.html |
| API Python · health check | Railway | https://projetoindividualcti-production.up.railway.app/saude |
| API Python · Swagger | Railway | https://projetoindividualcti-production.up.railway.app/docs |
| API Python · ReDoc | Railway | https://projetoindividualcti-production.up.railway.app/redoc |
| Código-fonte | GitHub | https://github.com/CaioGabDev/ProjetoIndividualCTI |

Os dois health checks respondem `{"status":"ok"}`. No plano gratuito os serviços podem "dormir": a primeira chamada depois de um tempo parado leva alguns segundos a mais.

---

## Como rodar no computador

### Pré-requisitos

| Ferramenta | Versão | Usada por |
|---|---|---|
| Git | qualquer | clonar o repositório |
| JDK | 17 ou superior | BackEnd (o Maven Wrapper `mvnw` baixa o Maven sozinho) |
| Python | 3.10 ou superior | analytics-python |
| Node.js | 20.19 ou superior (com npm; exigência do Vite 8) | FrontEnd |
| PostgreSQL | 14 ou superior, local ou na nuvem (Azure Database for PostgreSQL ou Neon) | Java e Python |

```bash
git clone https://github.com/CaioGabDev/ProjetoIndividualCTI.git
cd ProjetoIndividualCTI
```

### Ordem de execução

Suba **nesta ordem**, cada serviço em um terminal:

```mermaid
flowchart LR
    A["1 · Banco<br/>PostgreSQL"] --> B["2 · Python<br/>:8000"] --> C["3 · Java<br/>:8080"] --> D["4 · Front<br/>:5173"]
```

**1. Banco de dados.** Crie um banco vazio chamado `ctiinsights` e anote servidor, porta, usuário e senha. Não é preciso criar tabelas: o Java cria todas ao subir.

```sql
CREATE DATABASE ctiinsights;
```

**2. Python (ETL)** · porta 8000

```bash
cd analytics-python
python -m venv .venv
.venv\Scripts\activate              # Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env              # Linux/macOS: cp .env.example .env  → preencha DB_* e ETL_API_KEY
uvicorn api:app --port 8000
```

Confira em http://localhost:8000/saude.

**3. Java (API)** · porta 8080

```bash
cd BackEnd
copy src\main\resources\application-local.properties.example src\main\resources\application-local.properties
# preencha DB_*, JWT_SECRET e ETL_KEY (igual ao ETL_API_KEY do Python)

.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"        # Windows
./mvnw spring-boot:run -Dspring-boot.run.profiles=local              # Linux/macOS
```

Espere `Started BackendApplication` e confira em http://localhost:8080/api/health. Na primeira subida o Hibernate cria todas as tabelas.

**4. Front-end** · porta 5173

```bash
cd FrontEnd
npm install
copy .env.example .env              # VITE_API_URL=http://localhost:8080/api
npm run dev
```

Abra http://localhost:5173, crie uma conta em **Criar conta** (a primeira conta do sistema vira administrador) e envie a planilha de exemplo [`analytics-python/amostras/clientes.csv`](analytics-python/amostras/clientes.csv).

> **Por que o Python antes do Java?** O Java chama o Python logo depois de cada upload. Com o Python já no ar, o primeiro envio funciona de primeira. O Python só abre conexão com o banco quando recebe o primeiro lote, então não depende de o Java ter subido antes.

---

## Variáveis de ambiente

| Serviço | Arquivo local | Variáveis |
|---|---|---|
| FrontEnd | `FrontEnd/.env` | `VITE_API_URL` |
| BackEnd | `BackEnd/src/main/resources/application-local.properties` | `DB_URL` **ou** `DB_HOST` + `DB_PORT` + `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `ETL_URL`, `ETL_KEY`, `CORS_ORIGINS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` |
| analytics-python | `analytics-python/.env` | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_SSLMODE`, `ETL_API_KEY` |

Três valores precisam **combinar** entre os serviços:

| Valor | Onde | Deve ser igual a |
|---|---|---|
| Chave do ETL | `ETL_KEY` (Java) | `ETL_API_KEY` (Python) |
| Endereço da API | `VITE_API_URL` (front) | URL pública do Java + `/api` |
| Origem do site | `CORS_ORIGINS` (Java) | URL pública do front, sem `/` no fim |

Os arquivos com valores reais (`.env` e `application-local.properties`) estão no `.gitignore`. No deploy, os mesmos nomes são cadastrados no painel da Vercel e do Railway.

---

## Testes rápidos

```bash
# Os dois serviços estão no ar?
curl http://localhost:8080/api/health          # {"status":"ok"}
curl http://localhost:8000/saude               # {"status":"ok"}

# O Python calcula sem gravar nada no banco
curl -X POST http://localhost:8000/testar -H "Content-Type: application/json" \
     -d @analytics-python/amostras/clientes.json

# O Python conecta no banco?
cd analytics-python && python testar_conexao.py

# O ETL completo, sem banco e sem API, com gráficos (estilo exercício de aula)
cd analytics-python && python estudo.py
```

Com a planilha [`amostras/clientes.csv`](analytics-python/amostras/clientes.csv) (33 linhas) o resultado esperado é **30 clientes válidos e 3 recusados**: segmento `Agro` não reconhecido, código `CTI005` repetido e uma linha com consultor vazio, data vazia, nível `D` e faturamento negativo. Média de faturamento **R$ 1.349.666,67** e mediana **R$ 670.000,00**. As 3 linhas já são barradas no relatório do front, antes do envio; Java e Python aplicariam as mesmas recusas se elas chegassem.

> A lista de segmentos aceitos (Indústria, Comércio, Serviços, Saúde, Educação e Tecnologia, com os mesmos sinônimos) é **idêntica nas três camadas**: `FrontEnd/src/stores/uploadStore.js`, `BackEnd/.../ClienteValidacaoService.java` e `analytics-python/limpeza.py`. Ao mudar uma, mude as três.

---

## Documentação de cada camada

| Camada | README | Conteúdo |
|---|---|---|
| Front-end | [`FrontEnd/README.md`](FrontEnd/README.md) | Telas, rotas, stores Pinia, Axios, validação da planilha, dashboard |
| Back-end | [`BackEnd/README.md`](BackEnd/README.md) | Pacotes, segurança JWT, endpoints, validação, integração com o Python |
| Ciência de dados | [`analytics-python/README.md`](analytics-python/README.md) | Pipeline do ETL, regras de limpeza, estatísticas, gravação no banco |

Material complementar: [`analytics-python/EXPLICACAO.md`](analytics-python/EXPLICACAO.md) relaciona cada trecho do Python com o conteúdo das aulas de Ciência de Dados.

---

## Autoria

| | |
|---|---|
| Desenvolvimento | **Caio Gabriel Lacerda Silva** · [@CaioGabDev](https://github.com/CaioGabDev) |
| Orientação | Ma. Tatiana Aparecida de Almeida |
| Instituição | SENAI Roberto Mange · Projeto Integrador, 2º semestre de 2026 |

Projeto acadêmico, desenvolvido para fins educacionais.
