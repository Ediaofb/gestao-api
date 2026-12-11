package br.com.lydero.gestao_api.caixa.dto;

import java.math.BigDecimal;

public record FormaTotalDto(String forma, BigDecimal valor) {
}
