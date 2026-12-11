package br.com.lydero.gestao_api.plataforma;

import br.com.lydero.gestao_api.common.UsuarioLogado;
import br.com.lydero.gestao_api.plataforma.dto.EmpresaPlataformaDto;
import br.com.lydero.gestao_api.plataforma.dto.EmpresaRequest;
import br.com.lydero.gestao_api.plataforma.dto.NovaEmpresaRequest;
import br.com.lydero.gestao_api.plataforma.dto.RedefinirSenhaRequest;
import br.com.lydero.gestao_api.plataforma.dto.UsuarioPlataformaDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Painel da plataforma: so super administradores (ver tabela plataforma_admin). */
@RestController
@RequestMapping("/api/v1/plataforma")
public class PlataformaController {

    private static final String SO_SUPER = "@plataforma.superAdmin(authentication)";

    private final PlataformaService service;
    private final PlataformaAcesso acesso;

    public PlataformaController(PlataformaService service, PlataformaAcesso acesso) {
        this.service = service;
        this.acesso = acesso;
    }

    /** Qualquer usuario logado pode perguntar; o menu usa isso para mostrar (ou nao) o painel. */
    @GetMapping("/eu")
    public Map<String, Boolean> eu(Authentication autenticacao) {
        return Map.of("superAdmin", acesso.superAdmin(autenticacao));
    }

    @GetMapping("/empresas")
    @PreAuthorize(SO_SUPER)
    public List<EmpresaPlataformaDto> empresas() {
        return service.listar();
    }

    @PostMapping("/empresas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(SO_SUPER)
    public EmpresaPlataformaDto criar(@Valid @RequestBody NovaEmpresaRequest req, @AuthenticationPrincipal Jwt jwt,
                                      HttpServletRequest request) {
        return service.criar(UsuarioLogado.de(jwt, request), req);
    }

    @PutMapping("/empresas/{id}")
    @PreAuthorize(SO_SUPER)
    public EmpresaPlataformaDto atualizar(@PathVariable Long id, @Valid @RequestBody EmpresaRequest req,
                                          @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.atualizar(UsuarioLogado.de(jwt, request), id, req);
    }

    @PostMapping("/empresas/{id}/suspender")
    @PreAuthorize(SO_SUPER)
    public EmpresaPlataformaDto suspender(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                          HttpServletRequest request) {
        return service.situacao(UsuarioLogado.de(jwt, request), id, false);
    }

    @PostMapping("/empresas/{id}/reativar")
    @PreAuthorize(SO_SUPER)
    public EmpresaPlataformaDto reativar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                         HttpServletRequest request) {
        return service.situacao(UsuarioLogado.de(jwt, request), id, true);
    }

    @GetMapping("/empresas/{id}/usuarios")
    @PreAuthorize(SO_SUPER)
    public List<UsuarioPlataformaDto> usuarios(@PathVariable Long id) {
        return service.usuarios(id);
    }

    @PostMapping("/empresas/{id}/usuarios/{usuarioId}/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(SO_SUPER)
    public void redefinirSenha(@PathVariable Long id, @PathVariable Long usuarioId,
                               @Valid @RequestBody RedefinirSenhaRequest req, @AuthenticationPrincipal Jwt jwt,
                               HttpServletRequest request) {
        service.redefinirSenha(UsuarioLogado.de(jwt, request), id, usuarioId, req.novaSenha());
    }
}
