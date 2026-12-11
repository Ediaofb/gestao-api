package br.com.lydero.gestao_api.plataforma.dto;

import java.time.LocalDateTime;

public record UsuarioPlataformaDto(Long id, String nome, String email, String tipo, boolean ativo, LocalDateTime ultimoAcesso) {
}
