package br.com.lydero.gestao_api.pdv;

import br.com.lydero.gestao_api.common.UsuarioLogado;
import br.com.lydero.gestao_api.pdv.dto.CancelarVendaRequest;
import br.com.lydero.gestao_api.pdv.dto.CatalogoItemDto;
import br.com.lydero.gestao_api.pdv.dto.ClienteBuscaDto;
import br.com.lydero.gestao_api.pdv.dto.VendaDto;
import br.com.lydero.gestao_api.pdv.dto.VendaRequest;
import br.com.lydero.gestao_api.pdv.dto.VendaResumoDto;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * PDV. Ver vendas = VISUALIZAR; vender (e carregar itens/clientes da tela de venda) = CRIAR;
 * alterar o preco na venda = EDITAR (checado no service); cancelar venda = EXCLUIR.
 */
@RestController
@RequestMapping("/api/v1/pdv")
public class PdvController {

    private final PdvService service;

    public PdvController(PdvService service) {
        this.service = service;
    }

    @GetMapping("/catalogo")
    @PreAuthorize("hasAuthority('PDV:CRIAR')")
    public List<CatalogoItemDto> catalogo(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.catalogo(UsuarioLogado.de(jwt, request));
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasAuthority('PDV:CRIAR')")
    public List<ClienteBuscaDto> clientes(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.clientes(UsuarioLogado.de(jwt, request));
    }

    /** Periodo em datas (aaaa-mm-dd); sem parametros, devolve os ultimos 30 dias. */
    @GetMapping("/vendas")
    @PreAuthorize("hasAuthority('PDV:VISUALIZAR')")
    public List<VendaResumoDto> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.listar(UsuarioLogado.de(jwt, request), de, ate);
    }

    @GetMapping("/vendas/{id}")
    @PreAuthorize("hasAuthority('PDV:VISUALIZAR')")
    public VendaDto buscar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.buscar(UsuarioLogado.de(jwt, request), id);
    }

    @PostMapping("/vendas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PDV:CRIAR')")
    public VendaDto vender(@Valid @RequestBody VendaRequest req,
                           @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.criar(UsuarioLogado.de(jwt, request), req);
    }

    @PostMapping("/vendas/{id}/cancelar")
    @PreAuthorize("hasAuthority('PDV:EXCLUIR')")
    public VendaDto cancelar(@PathVariable Long id, @Valid @RequestBody CancelarVendaRequest req,
                             @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        return service.cancelar(UsuarioLogado.de(jwt, request), id, req.motivo());
    }
}
