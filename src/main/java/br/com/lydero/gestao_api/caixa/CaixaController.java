package br.com.lydero.gestao_api.caixa;

import br.com.lydero.gestao_api.caixa.dto.AbrirCaixaRequest;
import br.com.lydero.gestao_api.caixa.dto.FecharCaixaRequest;
import br.com.lydero.gestao_api.caixa.dto.MovimentoCaixaRequest;
import br.com.lydero.gestao_api.caixa.dto.TurnoAtualDto;
import br.com.lydero.gestao_api.caixa.dto.TurnoDto;
import br.com.lydero.gestao_api.caixa.dto.TurnoResumoDto;
import br.com.lydero.gestao_api.common.UsuarioLogado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Caixa do PDV. Abrir, movimentar e fechar o proprio caixa exige PDV:CRIAR (quem pode vender). */
@RestController
@RequestMapping("/api/v1/pdv/caixa")
public class CaixaController {

    private final CaixaService service;

    public CaixaController(CaixaService service) {
        this.service = service;
    }

    @GetMapping("/atual")
    @PreAuthorize("hasAuthority('PDV:VISUALIZAR')")
    public TurnoAtualDto atual(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return new TurnoAtualDto(service.atual(UsuarioLogado.de(jwt, request)));
    }

    @GetMapping("/turnos")
    @PreAuthorize("hasAuthority('PDV:VISUALIZAR')")
    public List<TurnoResumoDto> turnos(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.listar(UsuarioLogado.de(jwt, request));
    }

    @GetMapping("/turnos/{id}")
    @PreAuthorize("hasAuthority('PDV:VISUALIZAR')")
    public TurnoDto turno(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.buscar(UsuarioLogado.de(jwt, request), id);
    }

    @PostMapping("/abrir")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PDV:CRIAR')")
    public TurnoDto abrir(@Valid @RequestBody AbrirCaixaRequest req, @AuthenticationPrincipal Jwt jwt,
                          HttpServletRequest request) {
        return service.abrir(UsuarioLogado.de(jwt, request), req.valorAbertura());
    }

    @PostMapping("/movimentos")
    @PreAuthorize("hasAuthority('PDV:CRIAR')")
    public TurnoDto movimentar(@Valid @RequestBody MovimentoCaixaRequest req, @AuthenticationPrincipal Jwt jwt,
                               HttpServletRequest request) {
        return service.movimentar(UsuarioLogado.de(jwt, request), req.tipo(), req.valor(), req.motivo());
    }

    @PostMapping("/turnos/{id}/fechar")
    @PreAuthorize("hasAuthority('PDV:CRIAR')")
    public TurnoDto fechar(@PathVariable Long id, @Valid @RequestBody FecharCaixaRequest req,
                           @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.fechar(UsuarioLogado.de(jwt, request), id, req.valorContado(), req.observacao());
    }
}
