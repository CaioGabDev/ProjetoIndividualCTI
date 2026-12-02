# ============================================================================
# api.py — a "porta de entrada" do Python: transforma o ETL numa API (FastAPI).
# O Spring chama POST /etl mandando o JSON do lote; o Python limpa, calcula e grava no Azure.
# Como ligar:  uvicorn api:app --port 8000   (documentação automática em http://localhost:8000/docs)
#
# Obs: FastAPI e Pydantic não são das aulas de Ciência de Dados. Eles só existem aqui
# p/ o Spring conseguir conversar com o Python pela internet.
# ============================================================================

# Carregamento das bibliotecas
import os                                           # lê a variável ETL_API_KEY
import traceback                                    # mostra o erro completo no log

from fastapi import Body, FastAPI, Header, HTTPException  # cria a API e devolve erros HTTP
from pydantic import BaseModel                      # descreve o formato do JSON que chega

import config                                       # carrega o .env (senha do banco, chave)
import banco                                        # conexão com o Azure
from limpeza import tratar
from analise import calcular
from main import processar_lote

app = FastAPI(title="CTI Insights — ETL em Python")
conexao = None                                      # conexão com o Azure (criada no 1o uso)

# Linhas de exemplo do POST /testar: no Swagger (/docs) elas aparecem na lista
# "Examples" e preenchem o corpo sozinhas, sem precisar digitar a planilha.
LINHA_VALIDA = {                                    # válida, mas escrita "suja" de propósito
    "codigo_cliente": "CTI001",
    "nome_cliente": "Metalúrgica Horizonte",
    "consultor": "ANA SOUZA",                       # -> Ana Souza
    "segmento": "IND.",                             # -> Indústria
    "nivel_cliente": "a",                           # -> A
    "faturamento_anual": "R$ 1.850.000,50",         # -> 1850000.5
    "servicos_contratados": "internet dedicada; Firewall;;backup",  # -> 3 serviços
    "data_contratacao": "15/01/2025",               # -> 2025-01-15
    "cidade": "Campinas",
    "uf": "sp",                                     # -> SP
}
LINHA_INVALIDA = {                                  # 5 motivos de recusa na mesma linha
    "codigo_cliente": "CTI002",
    "nome_cliente": "Fazenda Boa Terra",
    "consultor": "",                                # obrigatório vazio
    "segmento": "Agro",                             # fora da lista de segmentos
    "nivel_cliente": "D",                           # fora de A/B/C
    "faturamento_anual": "-450000",                 # negativo
    "servicos_contratados": "Backup",
    "data_contratacao": "31/02/2025",               # data que não existe
    "cidade": "Mogi Mirim",
    "uf": "SP",
}
EXEMPLOS_TESTAR = {
    "valida": {
        "summary": "Linha válida (com sujeira para limpar)",
        "description": "Passa na validação e mostra a padronização: nome, segmento, nível, valor, serviços, data e UF.",
        "value": [LINHA_VALIDA],
    },
    "invalida": {
        "summary": "Linha inválida",
        "description": "Recusada com 5 motivos. Como não sobra cliente válido, a resposta é 422 com os motivos.",
        "value": [LINHA_INVALIDA],
    },
    "valida_e_invalida": {
        "summary": "Uma válida e uma inválida",
        "description": "Calcula as estatísticas com a válida e lista a inválida em \"rejeitadas\".",
        "value": [LINHA_VALIDA, LINHA_INVALIDA],
    },
}


class Pedido(BaseModel):
    # Formato do JSON que o Spring manda
    loteId: int                                     # id do lote no banco
    recebidas: int                                  # total de linhas que chegaram ao backend
    linhas: list[dict]                              # as linhas válidas (lista de dicionários)


def pegar_conexao():
    # Abre a conexão com o Azure só uma vez e reaproveita depois
    global conexao                                  # usa a variável de fora da função
    if conexao is None:
        conexao = banco.criar_engine()
    return conexao


@app.get("/saude")                                  # GET /saude: confere se a API está ligada
def saude():
    return {"status": "ok"}


@app.post("/etl")                                   # POST /etl: processa o lote e grava no Azure
def etl(pedido: Pedido, x_etl_key: str | None = Header(default=None)):
    chave = os.getenv("ETL_API_KEY", "").strip()    # chave combinada com o Spring
    if chave != "" and x_etl_key != chave:
        raise HTTPException(status_code=401, detail="Chave do ETL inválida.")
    if len(pedido.linhas) == 0:
        raise HTTPException(status_code=422, detail="Nenhuma linha válida foi enviada.")
    try:
        ok = processar_lote(pegar_conexao(), pedido.loteId, pedido.linhas, pedido.recebidas)
    except Exception as erro:                       # ex.: não conectou no banco
        traceback.print_exc()
        raise HTTPException(status_code=500, detail="Erro no ETL: " + str(erro).splitlines()[0][0:300])
    if not ok:
        raise HTTPException(status_code=500,
                            detail="Lote " + str(pedido.loteId) + " não encontrado ou já processado "
                                   "(o Python e o Java estão no mesmo banco?).")
    return {"ok": True, "loteId": pedido.loteId}


@app.post("/testar")                                # POST /testar: calcula sem gravar nada no banco
def testar(linhas: list[dict] = Body(openapi_examples=EXEMPLOS_TESTAR)):
    res = tratar(linhas)
    if len(res["tratado"]["codigo_cliente"]) == 0:  # nenhuma linha passou: não há o que calcular
        raise HTTPException(status_code=422,
                            detail={"mensagem": "Nenhuma linha válida para calcular.",
                                    "rejeitadas": res["rejeitadas"]})
    resultado = calcular(res, len(linhas))
    resultado["rejeitadas"] = res["rejeitadas"]     # linha, código, nome e motivo de cada recusa
    return resultado
