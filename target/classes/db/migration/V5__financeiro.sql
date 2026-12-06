-- =====================================================================
-- V5 - Financeiro
--  conta_financeira      : onde o dinheiro fica (caixa, banco...). Saldo = saldo_inicial + movimentos.
--  lancamento            : contas a RECEBER e a PAGAR (valor, vencimento, quanto ja foi baixado)
--  movimento_financeiro  : cada entrada/saida real de dinheiro (baixas de lancamentos, vendas do PDV,
--                          movimentacoes avulsas). Estorno = estornado = 1 (some dos totais, fica o registro)
-- Datas de calendario (vencimento, data do movimento) sao DATE; criado_em e UTC gravado pela aplicacao.
-- =====================================================================

CREATE TABLE conta_financeira (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id     BIGINT        NOT NULL,
    nome           VARCHAR(80)   NOT NULL,
    tipo           VARCHAR(10)   NOT NULL DEFAULT 'BANCO' COMMENT 'CAIXA, BANCO ou OUTRA',
    saldo_inicial  DECIMAL(14,2) NOT NULL DEFAULT 0,
    ativo          TINYINT(1)    NOT NULL DEFAULT 1,
    criado_em      DATETIME      NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_conta_empresa_nome (empresa_id, nome),
    CONSTRAINT fk_conta_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lancamento (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id          BIGINT        NOT NULL,
    tipo                VARCHAR(7)    NOT NULL COMMENT 'RECEBER ou PAGAR',
    descricao           VARCHAR(150)  NOT NULL,
    categoria           VARCHAR(80)   NULL,
    valor               DECIMAL(14,2) NOT NULL,
    valor_pago          DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT 'Soma das baixas nao estornadas',
    vencimento          DATE          NOT NULL,
    status              VARCHAR(10)   NOT NULL DEFAULT 'ABERTO' COMMENT 'ABERTO, PAGO ou CANCELADO',
    quitado_em          DATE          NULL,
    cliente_id          BIGINT        NULL,
    favorecido          VARCHAR(150)  NULL     COMMENT 'Quem recebe (contas a pagar)',
    venda_id            BIGINT        NULL     COMMENT 'Preenchido quando nasce de um fiado do PDV',
    grupo_recorrencia   VARCHAR(36)   NULL,
    parcela             INT           NULL,
    total_parcelas      INT           NULL,
    observacao          VARCHAR(500)  NULL,
    criado_em           DATETIME      NOT NULL,
    criado_por          BIGINT        NULL,
    PRIMARY KEY (id),
    KEY idx_lanc_empresa_tipo_status (empresa_id, tipo, status, vencimento),
    KEY idx_lanc_venda (venda_id),
    KEY idx_lanc_cliente (cliente_id),
    CONSTRAINT fk_lanc_empresa  FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_lanc_cliente  FOREIGN KEY (cliente_id) REFERENCES cliente (id),
    CONSTRAINT fk_lanc_venda    FOREIGN KEY (venda_id)   REFERENCES venda (id),
    CONSTRAINT fk_lanc_usuario  FOREIGN KEY (criado_por) REFERENCES usuario (id),
    CONSTRAINT chk_lanc_valor CHECK (valor > 0 AND valor_pago >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE movimento_financeiro (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id     BIGINT        NOT NULL,
    conta_id       BIGINT        NOT NULL,
    tipo           VARCHAR(7)    NOT NULL COMMENT 'ENTRADA ou SAIDA',
    valor          DECIMAL(14,2) NOT NULL,
    data           DATE          NOT NULL,
    descricao      VARCHAR(150)  NOT NULL,
    forma          VARCHAR(20)   NULL,
    lancamento_id  BIGINT        NULL,
    venda_id       BIGINT        NULL,
    usuario_id     BIGINT        NULL,
    estornado      TINYINT(1)    NOT NULL DEFAULT 0,
    criado_em      DATETIME      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_mov_empresa_data (empresa_id, data),
    KEY idx_mov_conta (conta_id),
    KEY idx_mov_lancamento (lancamento_id),
    KEY idx_mov_venda (venda_id),
    CONSTRAINT fk_mfin_empresa    FOREIGN KEY (empresa_id)    REFERENCES empresa (id),
    CONSTRAINT fk_mfin_conta      FOREIGN KEY (conta_id)      REFERENCES conta_financeira (id),
    CONSTRAINT fk_mfin_lancamento FOREIGN KEY (lancamento_id) REFERENCES lancamento (id),
    CONSTRAINT fk_mfin_venda      FOREIGN KEY (venda_id)      REFERENCES venda (id),
    CONSTRAINT fk_mfin_usuario    FOREIGN KEY (usuario_id)    REFERENCES usuario (id),
    CONSTRAINT chk_mfin_valor CHECK (valor > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
