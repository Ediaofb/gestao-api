package br.com.lydero.gestao_api.pdv.dto;

import java.math.BigDecimal;

/** Item que pode ser vendido. disponivel: estoque (produto) ou kits possiveis; null = sem controle (servico). */
public record CatalogoItemDto(
        Long id,
        String tipo,
        String codigo,
        String nome,
        String categoria,
        String unidade,
        String tamanho,
        String cor,
        BigDecimal valorVenda,
        BigDecimal disponivel) {
}
