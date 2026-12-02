package br.com.lydero.gestao_api.pdv.dto;

import java.math.BigDecimal;

public record VendaPagamentoDto(String forma, BigDecimal valor, boolean aReceber) {
}
