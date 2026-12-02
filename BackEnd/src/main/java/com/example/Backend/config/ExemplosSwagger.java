package com.example.Backend.config;

/**
 * Corpos de exemplo que aparecem na lista "Examples" do Swagger.
 *
 * Ficam aqui, e nao espalhados pelos controllers, para o controller continuar
 * mostrando so a rota. Sao constantes porque anotacao Java so aceita valor
 * conhecido na compilacao.
 */
public final class ExemplosSwagger {

    private ExemplosSwagger() {
    }

    // ------------------------------------------------------------ autenticacao

    public static final String CADASTRO = """
            {
              "nome": "Maicon Gamer",
              "email": "maicon@gamer.com",
              "cargo": "Gamer",
              "senha": "gamer1234"
            }""";

    public static final String CADASTRO_INVALIDO = """
            {
              "nome": "",
              "email": "ana-arroba-cti",
              "senha": "123"
            }""";

    public static final String LOGIN = """
            {
              "email": "maicon@gamer.com",
              "senha": "gamer1234"
            }""";

    public static final String LOGIN_SENHA_ERRADA = """
            {
              "email": "maicon@gamer.com",
              "senha": "senhaErrada9"
            }""";

    // ------------------------------------------------------------ planilha

    /** Dois clientes validos, escritos "sujos" de proposito para mostrar a padronizacao. */
    private static final String CLIENTES_VALIDOS = """
              {
                "codigoCliente": "cti001",
                "nomeCliente": "Metalúrgica  Horizonte",
                "consultor": "ANA SOUZA",
                "segmento": "IND.",
                "nivelCliente": "A",
                "faturamentoAnual": 1850000.50,
                "servicosContratados": "Internet Dedicada ; Firewall;",
                "dataContratacao": "2025-01-15",
                "cidade": "Campinas",
                "uf": "sp"
              },
              {
                "codigoCliente": "CTI002",
                "nomeCliente": "Mercado Central",
                "consultor": "carlos lima",
                "segmento": "Comercio",
                "nivelCliente": "B",
                "faturamentoAnual": 420000,
                "servicosContratados": "Backup;Firewall",
                "dataContratacao": "2025-01-30",
                "cidade": "Hortolândia",
                "uf": "SP"
              }""";

    public static final String VALIDAR_OK = "[\n" + CLIENTES_VALIDOS + "\n]";

    public static final String VALIDAR_CAMPOS_INVALIDOS = """
            [
              {
                "codigoCliente": "CTI003",
                "nomeCliente": "Loja Teste",
                "consultor": "",
                "segmento": "Serviços",
                "nivelCliente": "D",
                "faturamentoAnual": -450000,
                "servicosContratados": "Backup",
                "dataContratacao": "2025-03-10",
                "cidade": "Campinas",
                "uf": "SAO"
              }
            ]""";

    public static final String VALIDAR_CODIGO_REPETIDO = """
            [
              {
                "codigoCliente": "CTI005",
                "nomeCliente": "TecSoft Sistemas",
                "consultor": "Bruno Alves",
                "segmento": "TI",
                "nivelCliente": "A",
                "faturamentoAnual": 2300000,
                "servicosContratados": "Cloud;Backup",
                "dataContratacao": "2025-03-03",
                "cidade": "Campinas",
                "uf": "SP"
              },
              {
                "codigoCliente": "cti005",
                "nomeCliente": "TecSoft Sistemas (repetida)",
                "consultor": "Bruno Alves",
                "segmento": "TI",
                "nivelCliente": "A",
                "faturamentoAnual": 2300000,
                "servicosContratados": "Cloud",
                "dataContratacao": "2025-03-03",
                "cidade": "Campinas",
                "uf": "SP"
              }
            ]""";

    public static final String VALIDAR_SEGMENTO_DESCONHECIDO = """
            [
              {
                "codigoCliente": "CTI031",
                "nomeCliente": "Fazenda Boa Terra",
                "consultor": "Ana Souza",
                "segmento": "Agro",
                "nivelCliente": "B",
                "faturamentoAnual": 450000,
                "servicosContratados": "Internet Dedicada",
                "dataContratacao": "2026-04-15",
                "cidade": "Mogi Mirim",
                "uf": "SP"
              }
            ]""";

    public static final String UPLOAD = "{\n"
            + "  \"arquivo\": \"carteira-apresentacao.xlsx\",\n"
            + "  \"recebidas\": 3,\n"
            + "  \"clientes\": [\n" + CLIENTES_VALIDOS + "\n  ]\n"
            + "}";
}
