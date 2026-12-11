package br.com.lydero.gestao_api.caixa;

import br.com.lydero.gestao_api.auditoria.AuditoriaService;
import br.com.lydero.gestao_api.caixa.dto.FormaTotalDto;
import br.com.lydero.gestao_api.caixa.dto.MovimentoCaixaDto;
import br.com.lydero.gestao_api.caixa.dto.TurnoDto;
import br.com.lydero.gestao_api.caixa.dto.TurnoResumoDto;
import br.com.lydero.gestao_api.common.UsuarioLogado;
import br.com.lydero.gestao_api.financeiro.FinanceiroService;
import br.com.lydero.gestao_api.usuario.Usuario;
import br.com.lydero.gestao_api.usuario.UsuarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Caixa por operador: cada operador tem no maximo um turno aberto. Sem turno aberto nao ha venda.
 * Dinheiro esperado = troco inicial + vendas em dinheiro (ja sem troco) + suprimentos - sangrias.
 * Sangria e suprimento tambem entram no caixa do Financeiro (conta padrao).
 */
@Service
public class CaixaService {

    private static final String MODULO_LOG = "PDV";
    private static final String ENTIDADE_LOG = "CaixaTurno";

    private final CaixaTurnoRepository turnoRepository;
    private final CaixaMovimentoRepository movimentoRepository;
    private final CaixaVendasRepository vendasRepository;
    private final UsuarioRepository usuarioRepository;
    private final FinanceiroService financeiroService;
    private final AuditoriaService auditoria;

    public CaixaService(CaixaTurnoRepository turnoRepository,
                        CaixaMovimentoRepository movimentoRepository,
                        CaixaVendasRepository vendasRepository,
                        UsuarioRepository usuarioRepository,
                        FinanceiroService financeiroService,
                        AuditoriaService auditoria) {
        this.turnoRepository = turnoRepository;
        this.movimentoRepository = movimentoRepository;
        this.vendasRepository = vendasRepository;
        this.usuarioRepository = usuarioRepository;
        this.financeiroService = financeiroService;
        this.auditoria = auditoria;
    }

    // ------------------------------------------------------------------ consulta

    @Transactional(readOnly = true)
    public TurnoDto atual(UsuarioLogado quem) {
        return turnoRepository.findFirstByEmpresaIdAndUsuarioIdAndStatus(quem.empresaId(), quem.id(), CaixaTurno.ABERTO)
                .map(this::detalhar).orElse(null);
    }

    @Transactional(readOnly = true)
    public TurnoDto buscar(UsuarioLogado quem, Long id) {
        CaixaTurno t = turnoRepository.findByIdAndEmpresaId(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Caixa nao encontrado"));
        if (!enxergaTodos(quem) && !t.getUsuarioId().equals(quem.id())) {
            throw erro(HttpStatus.FORBIDDEN, "Voce so pode ver os seus proprios caixas");
        }
        return detalhar(t);
    }

    @Transactional(readOnly = true)
    public List<TurnoResumoDto> listar(UsuarioLogado quem) {
        List<CaixaTurno> turnos = enxergaTodos(quem)
                ? turnoRepository.findTop100ByEmpresaIdOrderByIdDesc(quem.empresaId())
                : turnoRepository.findTop100ByEmpresaIdAndUsuarioIdOrderByIdDesc(quem.empresaId(), quem.id());
        Map<Long, String> nomes = nomes(turnos.stream().map(CaixaTurno::getUsuarioId).toList());
        return turnos.stream().map(t -> new TurnoResumoDto(t.getId(), nomes.get(t.getUsuarioId()), t.getStatus(),
                t.getAbertoEm(), t.getFechadoEm(), t.getValorEsperado(), t.getValorContado(), t.getDiferenca())).toList();
    }

    // ------------------------------------------------------------------ abrir / movimentar / fechar

    @Transactional
    public TurnoDto abrir(UsuarioLogado quem, BigDecimal valorAbertura) {
        turnoRepository.travarUsuario(quem.id()).orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Usuario nao encontrado"));
        if (turnoRepository.findFirstByEmpresaIdAndUsuarioIdAndStatus(quem.empresaId(), quem.id(), CaixaTurno.ABERTO).isPresent()) {
            throw erro(HttpStatus.CONFLICT, "Voce ja tem um caixa aberto");
        }
        CaixaTurno t = new CaixaTurno();
        t.setEmpresaId(quem.empresaId());
        t.setUsuarioId(quem.id());
        t.setAbertoEm(agora());
        t.setValorAbertura(dinheiro(valorAbertura));
        turnoRepository.save(t);
        auditoria.registrar(quem, "ABRIR_CAIXA", MODULO_LOG, ENTIDADE_LOG, t.getId(),
                "Caixa aberto com troco inicial de R$ " + t.getValorAbertura().toPlainString());
        return detalhar(t);
    }

    @Transactional
    public TurnoDto movimentar(UsuarioLogado quem, String tipoPedido, BigDecimal valor, String motivo) {
        String tipo = tipoPedido == null ? "" : tipoPedido.trim().toUpperCase(Locale.ROOT);
        if (!CaixaMovimento.SANGRIA.equals(tipo) && !CaixaMovimento.SUPRIMENTO.equals(tipo)) {
            throw erro(HttpStatus.BAD_REQUEST, "Tipo invalido (use SANGRIA ou SUPRIMENTO)");
        }
        CaixaTurno t = turnoAbertoTravado(quem);
        BigDecimal v = dinheiro(valor);
        if (CaixaMovimento.SANGRIA.equals(tipo) && v.compareTo(calcular(t).esperado()) > 0) {
            throw erro(HttpStatus.BAD_REQUEST, "A sangria e maior que o dinheiro que deveria haver no caixa (R$ "
                    + calcular(t).esperado().toPlainString() + ")");
        }
        CaixaMovimento m = new CaixaMovimento();
        m.setEmpresaId(quem.empresaId());
        m.setTurnoId(t.getId());
        m.setTipo(tipo);
        m.setValor(v);
        m.setMotivo(motivo.trim());
        m.setUsuarioId(quem.id());
        m.setCriadoEm(agora());
        movimentoRepository.save(m);

        boolean sangria = CaixaMovimento.SANGRIA.equals(tipo);
        financeiroService.registrarMovimentoDeCaixa(quem, sangria, v,
                (sangria ? "Sangria do caixa: " : "Suprimento do caixa: ") + m.getMotivo());
        auditoria.registrar(quem, tipo, MODULO_LOG, ENTIDADE_LOG, t.getId(),
                (sangria ? "Sangria de R$ " : "Suprimento de R$ ") + v.toPlainString() + ": " + m.getMotivo());
        return detalhar(t);
    }

    @Transactional
    public TurnoDto fechar(UsuarioLogado quem, Long id, BigDecimal valorContado, String observacao) {
        CaixaTurno t = turnoRepository.buscarParaAtualizar(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Caixa nao encontrado"));
        if (!t.isAberto()) {
            throw erro(HttpStatus.CONFLICT, "Este caixa ja foi fechado");
        }
        if (!t.getUsuarioId().equals(quem.id()) && !quem.admin()) {
            throw erro(HttpStatus.FORBIDDEN, "So o operador (ou um administrador) pode fechar este caixa");
        }
        Calculo c = calcular(t);
        BigDecimal contado = dinheiro(valorContado);
        t.setStatus(CaixaTurno.FECHADO);
        t.setFechadoEm(agora());
        t.setFechadoPor(quem.id());
        t.setValorEsperado(c.esperado());
        t.setValorContado(contado);
        t.setDiferenca(contado.subtract(c.esperado()));
        t.setObservacao(observacao == null || observacao.isBlank() ? null : observacao.trim());
        auditoria.registrar(quem, "FECHAR_CAIXA", MODULO_LOG, ENTIDADE_LOG, t.getId(),
                "Caixa fechado: esperado R$ " + c.esperado().toPlainString() + ", contado R$ " + contado.toPlainString()
                        + ", diferenca R$ " + t.getDiferenca().toPlainString());
        return detalhar(t);
    }

    // ------------------------------------------------------------------ integracao com o PDV

    /** Venda: exige caixa aberto do operador e o trava ate o fim da venda (fechar espera a venda terminar). */
    @Transactional
    public Long abertoParaVender(UsuarioLogado quem) {
        return turnoAbertoTravado(quem).getId();
    }

    /** Cancelamento: nao se cancela venda de um caixa ja fechado (os totais do fechamento ficariam errados). */
    @Transactional(readOnly = true)
    public void validarCancelamento(UsuarioLogado quem, Long turnoId) {
        if (turnoId == null) {
            return; // venda anterior ao controle de caixa
        }
        CaixaTurno t = turnoRepository.findByIdAndEmpresaId(turnoId, quem.empresaId()).orElse(null);
        if (t != null && !t.isAberto()) {
            throw erro(HttpStatus.CONFLICT, "O caixa desta venda ja foi fechado, entao ela nao pode ser cancelada");
        }
    }

    // ------------------------------------------------------------------ apoio

    private CaixaTurno turnoAbertoTravado(UsuarioLogado quem) {
        CaixaTurno aberto = turnoRepository
                .findFirstByEmpresaIdAndUsuarioIdAndStatus(quem.empresaId(), quem.id(), CaixaTurno.ABERTO)
                .orElseThrow(() -> erro(HttpStatus.CONFLICT, "Abra o caixa antes de vender (PDV > Caixa)"));
        return turnoRepository.buscarParaAtualizar(aberto.getId(), quem.empresaId())
                .filter(CaixaTurno::isAberto)
                .orElseThrow(() -> erro(HttpStatus.CONFLICT, "Abra o caixa antes de vender (PDV > Caixa)"));
    }

    private boolean enxergaTodos(UsuarioLogado quem) {
        return quem.admin() || quem.possui("PDV:EDITAR");
    }

    private record Calculo(BigDecimal vendasDinheiro, BigDecimal suprimentos, BigDecimal sangrias, BigDecimal esperado,
                           long qtdVendas, BigDecimal totalVendas, List<FormaTotalDto> porForma,
                           List<CaixaMovimento> movimentos) {
    }

    private Calculo calcular(CaixaTurno t) {
        BigDecimal dinheiro = BigDecimal.ZERO;
        List<FormaTotalDto> porForma = new java.util.ArrayList<>();
        for (Object[] linha : vendasRepository.totaisPorForma(t.getId())) {
            String forma = (String) linha[0];
            BigDecimal soma = (BigDecimal) linha[1];
            porForma.add(new FormaTotalDto(forma, soma));
            if ("DINHEIRO".equals(forma)) {
                dinheiro = dinheiro.add(soma);
            }
        }
        porForma.sort((a, b) -> a.forma().compareTo(b.forma()));
        long qtd = 0;
        BigDecimal total = BigDecimal.ZERO;
        List<Object[]> linhas = vendasRepository.totalDeVendas(t.getId());
        if (!linhas.isEmpty()) {
            qtd = ((Number) linhas.get(0)[0]).longValue();
            total = (BigDecimal) linhas.get(0)[1];
        }
        List<CaixaMovimento> movimentos = movimentoRepository.findByTurnoIdOrderByIdAsc(t.getId());
        BigDecimal supr = BigDecimal.ZERO;
        BigDecimal sang = BigDecimal.ZERO;
        for (CaixaMovimento m : movimentos) {
            if (CaixaMovimento.SUPRIMENTO.equals(m.getTipo())) {
                supr = supr.add(m.getValor());
            } else {
                sang = sang.add(m.getValor());
            }
        }
        BigDecimal esperado = t.getValorAbertura().add(dinheiro).add(supr).subtract(sang);
        return new Calculo(dinheiro, supr, sang, esperado, qtd, total, porForma, movimentos);
    }

    private TurnoDto detalhar(CaixaTurno t) {
        Calculo c = calcular(t);
        Set<Long> ids = new HashSet<>();
        ids.add(t.getUsuarioId());
        if (t.getFechadoPor() != null) {
            ids.add(t.getFechadoPor());
        }
        c.movimentos().forEach(m -> {
            if (m.getUsuarioId() != null) {
                ids.add(m.getUsuarioId());
            }
        });
        Map<Long, String> nomes = nomes(ids);
        List<MovimentoCaixaDto> movs = c.movimentos().stream()
                .map(m -> new MovimentoCaixaDto(m.getId(), m.getTipo(), m.getValor(), m.getMotivo(),
                        m.getUsuarioId() == null ? null : nomes.get(m.getUsuarioId()), m.getCriadoEm()))
                .toList();
        boolean aberto = t.isAberto();
        return new TurnoDto(t.getId(), t.getUsuarioId(), nomes.get(t.getUsuarioId()), t.getStatus(), t.getAbertoEm(),
                t.getFechadoEm(), t.getFechadoPor() == null ? null : nomes.get(t.getFechadoPor()), t.getValorAbertura(),
                c.qtdVendas(), c.totalVendas(), c.vendasDinheiro(), c.suprimentos(), c.sangrias(),
                aberto ? c.esperado() : t.getValorEsperado(), t.getValorContado(), t.getDiferenca(), t.getObservacao(),
                c.porForma(), movs);
    }

    private Map<Long, String> nomes(java.util.Collection<Long> ids) {
        Map<Long, String> nomes = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Usuario u : usuarioRepository.findAllById(new HashSet<>(ids))) {
                nomes.put(u.getId(), u.getNome());
            }
        }
        return nomes;
    }

    private static BigDecimal dinheiro(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
