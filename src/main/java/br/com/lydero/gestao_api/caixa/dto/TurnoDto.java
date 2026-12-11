package br.com.lydero.gestao_api.caixa.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Turno com todos os numeros. Aberto: calculado na hora. Fechado: esperado/contado/diferenca gravados no fechamento. */
public record TurnoDto(
        Long id,
        Long operadorId,
        String operadorNome,
        String status,
        LocalDateTime abertoEm,
        LocalDateTime fechadoEm,
        String fechadoPorNome,
        BigDecimal valorAbertura,
        long qtdVendas,
        BigDecimal totalVendas,
        BigDecimal vendasDinheiro,
        BigDecimal suprimentos,
        BigDecimal sangrias,
        BigDecimal valorEsperado,
        BigDecimal valorContado,
        BigDecimal diferenca,
        String observacao,
        List<FormaTotalDto> porForma,
        List<MovimentoCaixaDto> movimentos) {
}
