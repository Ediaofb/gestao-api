-- =====================================================================
-- V4 - PDV (vendas)
--  venda            : cabecalho (subtotal = soma dos itens ja com o desconto de cada item;
--                     desconto = desconto dado na venda inteira; total = subtotal - desconto)
--  venda_item       : itens vendidos, com nome/preco/custo "congelados" no momento da venda
--  venda_pagamento  : formas de pagamento usadas (FIADO fica marcado como a receber)
--  venda_baixa_estoque : o que realmente saiu do estoque (kits ja desmembrados), para que o
--                     cancelamento devolva exatamente o que saiu, mesmo que o kit mude depois
-- Datas gravadas em UTC pela aplicacao.
-- =====================================================================

CREATE TABLE venda (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id           BIGINT        NOT NULL,
    numero               BIGINT        NOT NULL COMMENT 'Numero sequencial por empresa',
    cliente_id           BIGINT        NULL,
    usuario_id           BIGINT        NULL     COMMENT 'Vendedor',
    status               VARCHAR(12)   NOT NULL DEFAULT 'CONCLUIDA' COMMENT 'CONCLUIDA ou CANCELADA',
    subtotal             DECIMAL(14,2) NOT NULL,
    desconto             DECIMAL(14,2) NOT NULL DEFAULT 0,
    total                DECIMAL(14,2) NOT NULL,
    troco                DECIMAL(14,2) NOT NULL DEFAULT 0,
    observacao           VARCHAR(255)  NULL,
    criado_em            DATETIME      NOT NULL,
    cancelada_em         DATETIME      NULL,
    cancelada_por        BIGINT        NULL,
    motivo_cancelamento  VARCHAR(255)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_venda_empresa_numero (empresa_id, numero),
    KEY idx_venda_empresa_data (empresa_id, criado_em),
    KEY idx_venda_cliente (cliente_id),
    CONSTRAINT fk_venda_empresa  FOREIGN KEY (empresa_id)    REFERENCES empresa (id),
    CONSTRAINT fk_venda_cliente  FOREIGN KEY (cliente_id)    REFERENCES cliente (id),
    CONSTRAINT fk_venda_usuario  FOREIGN KEY (usuario_id)    REFERENCES usuario (id),
    CONSTRAINT fk_venda_cancelou FOREIGN KEY (cancelada_por) REFERENCES usuario (id),
    CONSTRAINT chk_venda_total CHECK (total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE venda_item (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    venda_id        BIGINT        NOT NULL,
    produto_id      BIGINT        NOT NULL,
    tipo            VARCHAR(10)   NOT NULL,
    codigo          VARCHAR(50)   NULL,
    nome            VARCHAR(150)  NOT NULL,
    unidade         VARCHAR(10)   NOT NULL,
    quantidade      DECIMAL(14,3) NOT NULL,
    preco_tabela    DECIMAL(14,2) NOT NULL COMMENT 'Preco do cadastro no momento da venda',
    preco_unitario  DECIMAL(14,2) NOT NULL COMMENT 'Preco praticado',
    desconto        DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT 'Desconto do item, em R$ (total, nao por unidade)',
    total           DECIMAL(14,2) NOT NULL,
    custo_unitario  DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT 'Custo no momento da venda (base para margem)',
    PRIMARY KEY (id),
    KEY idx_venda_item_venda (venda_id),
    KEY idx_venda_item_produto (produto_id),
    CONSTRAINT fk_vitem_venda   FOREIGN KEY (venda_id)   REFERENCES venda (id) ON DELETE CASCADE,
    CONSTRAINT fk_vitem_produto FOREIGN KEY (produto_id) REFERENCES produto (id),
    CONSTRAINT chk_vitem_quantidade CHECK (quantidade > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE venda_pagamento (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    venda_id    BIGINT        NOT NULL,
    forma       VARCHAR(20)   NOT NULL COMMENT 'DINHEIRO, PIX, DEBITO, CREDITO ou FIADO',
    valor       DECIMAL(14,2) NOT NULL COMMENT 'Valor aplicado na venda (dinheiro ja sem o troco)',
    a_receber   TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '1 = fiado, ainda nao recebido',
    PRIMARY KEY (id),
    KEY idx_vpag_venda (venda_id),
    CONSTRAINT fk_vpag_venda FOREIGN KEY (venda_id) REFERENCES venda (id) ON DELETE CASCADE,
    CONSTRAINT chk_vpag_valor CHECK (valor > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE venda_baixa_estoque (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    venda_id    BIGINT        NOT NULL,
    produto_id  BIGINT        NOT NULL,
    quantidade  DECIMAL(14,3) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_vbaixa_venda (venda_id),
    CONSTRAINT fk_vbaixa_venda   FOREIGN KEY (venda_id)   REFERENCES venda (id) ON DELETE CASCADE,
    CONSTRAINT fk_vbaixa_produto FOREIGN KEY (produto_id) REFERENCES produto (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
