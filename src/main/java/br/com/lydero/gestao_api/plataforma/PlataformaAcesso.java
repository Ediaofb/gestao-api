package br.com.lydero.gestao_api.plataforma;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Usado nos @PreAuthorize do painel: {@code @PreAuthorize("@plataforma.superAdmin(authentication)")}.
 * Consulta o banco a cada chamada, entao revogar o acesso vale na hora (sem esperar o token vencer).
 */
@Component("plataforma")
public class PlataformaAcesso {

    private final PlataformaAdminRepository repository;

    public PlataformaAcesso(PlataformaAdminRepository repository) {
        this.repository = repository;
    }

    public boolean superAdmin(Authentication autenticacao) {
        if (autenticacao == null || !(autenticacao.getPrincipal() instanceof Jwt jwt)) {
            return false;
        }
        try {
            return repository.existsById(Long.parseLong(jwt.getSubject()));
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
