package br.com.lydero.gestao_api.financeiro;

import br.com.lydero.gestao_api.common.UsuarioLogado;
import br.com.lydero.gestao_api.financeiro.dto.BaixaRequest;
import br.com.lydero.gestao_api.financeiro.dto.CaixaDto;
import br.com.lydero.gestao_api.financeiro.dto.ContaDto;
import br.com.lydero.gestao_api.financeiro.dto.ContaRequest;
import br.com.lydero.gestao_api.financeiro.dto.LancamentoDto;
import br.com.lydero.gestao_api.financeiro.dto.LancamentoRequest;
import br.com.lydero.gestao_api.financeiro.dto.LancamentoResumoDto;
import br.com.lydero.gestao_api.financeiro.dto.MovimentoAvulsoRequest;
import br.com.lydero.gestao_api.financeiro.dto.MovimentoDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Modulo Financeiro. Ver = VISUALIZAR; lancar contas, contas bancarias e movimentacoes avulsas = CRIAR;
 * editar, receber/pagar (baixar) = EDITAR; cancelar lancamento e estornar baixa = EXCLUIR.
 */
@RestController
@RequestMapping("/api/v1/financeiro")
public class FinanceiroController {

    private final FinanceiroService service;

    public FinanceiroController(FinanceiroService service) {
        this.service = service;
    }

    // ---- contas

    @GetMapping("/contas")
    @PreAuthorize("hasAuthority('FINANCEIRO:VISUALIZAR')")
    public List<ContaDto> contas(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.listarContas(UsuarioLogado.de(jwt, request));
    }

    @PostMapping("/contas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FINANCEIRO:CRIAR')")
    public ContaDto criarConta(@Valid @RequestBody ContaRequest req, @AuthenticationPrincipal Jwt jwt,
                               HttpServletRequest request) {
        return service.criarConta(UsuarioLogado.de(jwt, request), req);
    }

    @PutMapping("/contas/{id}")
    @PreAuthorize("hasAuthority('FINANCEIRO:EDITAR')")
    public ContaDto atualizarConta(@PathVariable Long id, @Valid @RequestBody ContaRequest req,
                                   @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.atualizarConta(UsuarioLogado.de(jwt, request), id, req);
    }

    // ---- lancamentos (contas a receber / a pagar)

    @GetMapping("/lancamentos")
    @PreAuthorize("hasAuthority('FINANCEIRO:VISUALIZAR')")
    public List<LancamentoDto> lancamentos(@RequestParam String tipo, @AuthenticationPrincipal Jwt jwt,
                                           HttpServletRequest request) {
        return service.listarLancamentos(UsuarioLogado.de(jwt, request), tipo);
    }

    @GetMapping("/lancamentos/resumo")
    @PreAuthorize("hasAuthority('FINANCEIRO:VISUALIZAR')")
    public LancamentoResumoDto resumo(@RequestParam String tipo, @AuthenticationPrincipal Jwt jwt,
                                      HttpServletRequest request) {
        return service.resumo(UsuarioLogado.de(jwt, request), tipo);
    }

    @GetMapping("/lancamentos/{id}")
    @PreAuthorize("hasAuthority('FINANCEIRO:VISUALIZAR')")
    public LancamentoDto lancamento(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                    HttpServletRequest request) {
        return service.buscarLancamento(UsuarioLogado.de(jwt, request), id);
    }

    @PostMapping("/lancamentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FINANCEIRO:CRIAR')")
    public LancamentoDto criarLancamento(@Valid @RequestBody LancamentoRequest req,
                                         @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.criarLancamento(UsuarioLogado.de(jwt, request), req);
    }

    @PutMapping("/lancamentos/{id}")
    @PreAuthorize("hasAuthority('FINANCEIRO:EDITAR')")
    public LancamentoDto atualizarLancamento(@PathVariable Long id, @Valid @RequestBody LancamentoRequest req,
                                             @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.atualizarLancamento(UsuarioLogado.de(jwt, request), id, req);
    }

    @PostMapping("/lancamentos/{id}/baixas")
    @PreAuthorize("hasAuthority('FINANCEIRO:EDITAR')")
    public LancamentoDto baixar(@PathVariable Long id, @Valid @RequestBody BaixaRequest req,
                                @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.baixar(UsuarioLogado.de(jwt, request), id, req);
    }

    @PostMapping("/lancamentos/{id}/cancelar")
    @PreAuthorize("hasAuthority('FINANCEIRO:EXCLUIR')")
    public LancamentoDto cancelarLancamento(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                            HttpServletRequest request) {
        return service.cancelarLancamento(UsuarioLogado.de(jwt, request), id);
    }

    // ---- caixa

    @GetMapping("/caixa")
    @PreAuthorize("hasAuthority('FINANCEIRO:VISUALIZAR')")
    public CaixaDto caixa(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) Long contaId,
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.caixa(UsuarioLogado.de(jwt, request), de, ate, contaId);
    }

    @PostMapping("/caixa/movimentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FINANCEIRO:CRIAR')")
    public MovimentoDto movimentoAvulso(@Valid @RequestBody MovimentoAvulsoRequest req,
                                        @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.criarMovimentoAvulso(UsuarioLogado.de(jwt, request), req);
    }

    @PostMapping("/movimentos/{id}/estornar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('FINANCEIRO:EXCLUIR')")
    public void estornar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        service.estornarMovimento(UsuarioLogado.de(jwt, request), id);
    }
}
