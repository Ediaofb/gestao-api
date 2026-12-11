-- =====================================================================
-- V6 - Plataforma (super administrador)
--  plataforma_admin : usuarios que administram a plataforma inteira (cadastram empresas clientes,
--                     suspendem, redefinem senhas). Continuam pertencendo a uma empresa e usando-a normalmente.
--  O primeiro usuario do sistema e marcado automaticamente na subida da aplicacao (ver InicializadorPlataforma).
-- =====================================================================

CREATE TABLE plataforma_admin (
    usuario_id BIGINT   NOT NULL,
    criado_em  DATETIME NOT NULL,
    PRIMARY KEY (usuario_id),
    CONSTRAINT fk_plataforma_admin_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
