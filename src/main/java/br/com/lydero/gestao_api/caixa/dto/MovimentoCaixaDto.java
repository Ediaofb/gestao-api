package br.com.lydero.gestao_api.caixa.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimentoCaixaDto(Long id, String tipo, BigDecimal valor, String motivo, String usuarioNome, LocalDateTime criadoEm) {
}
