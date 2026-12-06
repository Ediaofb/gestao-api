package br.com.lydero.gestao_api.financeiro.dto;

import java.math.BigDecimal;

public record ContaDto(Long id, String nome, String tipo, BigDecimal saldoInicial, BigDecimal saldoAtual, boolean ativo) {
}
