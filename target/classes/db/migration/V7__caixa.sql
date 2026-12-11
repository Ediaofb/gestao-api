-- =====================================================================
-- V7 - Abertura e fechamento de caixa (turno por operador)
--  caixa_turno     : um turno de caixa de um operador (abre com troco inicial, fecha com contagem do dinheiro)
--  caixa_movimento : sangrias (retiradas) e suprimentos (reforcos) feitos durante o turno
--  venda.turno_id  : em qual turno a venda foi feita (vendas antigas ficam sem turno)
-- Datas/horas: abertura/fechamento em UTC (gravados pela aplicacao).
-- =====================================================================

CREATE TABLE caixa_turno (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id        BIGINT        NOT NULL,
    usuario_id        BIGINT        NOT NULL,
    status            VARCHAR(10)   NOT NULL DEFAULT 'ABERTO' COMMENT 'ABERTO ou FECHADO',
    aberto_em         DATETIME      NOT NULL,
    valor_abertura    DECIMAL(14,2) NOT NULL DEFAULT 0,
    fechado_em        DATETIME      NULL,
    fechado_por       BIGINT        NULL,
    valor_esperado    DECIMAL(14,2) NULL COMMENT 'Dinheiro que deveria haver na gaveta (gravado no fechamento)',
    valor_contado     DECIMAL(14,2) NULL COMMENT 'Dinheiro contado pelo operador',
    diferenca         DECIMAL(14,2) NULL COMMENT 'contado - esperado (negativo = faltou)',
    observacao        VARCHAR(255)  NULL,
    PRIMARY KEY (id),
    KEY idx_turno_empresa (empresa_id, id),
    KEY idx_turno_usuario (usuario_id, status),
    CONSTRAINT fk_turno_empresa     FOREIGN KEY (empresa_id)  REFERENCES empresa (id),
    CONSTRAINT fk_turno_usuario     FOREIGN KEY (usuario_id)  REFERENCES usuario (id),
    CONSTRAINT fk_turno_fechado_por FOREIGN KEY (fechado_por) REFERENCES usuario (id),
    CONSTRAINT chk_turno_valores CHECK (valor_abertura >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE caixa_movimento (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    empresa_id  BIGINT        NOT NULL,
    turno_id    BIGINT        NOT NULL,
    tipo        VARCHAR(10)   NOT NULL COMMENT 'SANGRIA ou SUPRIMENTO',
    valor       DECIMAL(14,2) NOT NULL,
    motivo      VARCHAR(150)  NOT NULL,
    usuario_id  BIGINT        NULL,
    criado_em   DATETIME      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_cxmov_turno (turno_id),
    CONSTRAINT fk_cxmov_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_cxmov_turno   FOREIGN KEY (turno_id)   REFERENCES caixa_turno (id),
    CONSTRAINT fk_cxmov_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
    CONSTRAINT chk_cxmov_valor CHECK (valor > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE venda ADD COLUMN turno_id BIGINT NULL;
ALTER TABLE venda ADD KEY idx_venda_turno (turno_id);
ALTER TABLE venda ADD CONSTRAINT fk_venda_turno FOREIGN KEY (turno_id) REFERENCES caixa_turno (id);
