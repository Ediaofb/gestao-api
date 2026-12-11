package br.com.lydero.gestao_api.caixa.dto;

/** Caixa aberto do usuario logado; turno = null quando nao ha caixa aberto. */
public record TurnoAtualDto(TurnoDto turno) {
}
