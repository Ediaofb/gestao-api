package br.com.lydero.gestao_api.financeiro;

import br.com.lydero.gestao_api.auditoria.AuditoriaService;
import br.com.lydero.gestao_api.cliente.Cliente;
import br.com.lydero.gestao_api.cliente.ClienteRepository;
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
import br.com.lydero.gestao_api.usuario.Usuario;
import br.com.lydero.gestao_api.usuario.UsuarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Regras do Financeiro.
 *
 *  - Lancamento = conta a receber/pagar. So muda de situacao por baixas (recebimento/pagamento, total ou parcial).
 *  - Toda baixa vira um movimento de caixa numa conta; estornar marca o movimento (nao apaga).
 *  - Vendas do PDV: pagamentos que nao sao fiado entram direto no caixa (conta padrao); o fiado vira um
 *    lancamento a receber ligado a venda.
 *  - Cancelar venda estorna as entradas e cancela o fiado (se o fiado ja recebeu algo, o cancelamento e barrado).
 *  - Nada futuro entra no caixa: datas de baixa/movimento nao podem ser depois de hoje.
 */
@Service
public class FinanceiroService {

    private static final String MODULO_LOG = "FINANCEIRO";
    private static final String FORMA_SANGRIA = "SANGRIA";
    private static final String FORMA_SUPRIMENTO = "SUPRIMENTO";
    private static final int DIAS_QUITADOS_VISIVEIS = 180;
    private static final int MAX_MOVIMENTOS = 1000;
    private static final int MAX_REPETICOES = 60;
    private static final Set<String> TIPOS_CONTA = Set.of(ContaFinanceira.CAIXA, ContaFinanceira.BANCO, ContaFinanceira.OUTRA);
    private static final Set<String> FORMAS = Set.of("DINHEIRO", "PIX", "DEBITO", "CREDITO", "BOLETO", "TRANSFERENCIA", "OUTRA");

    private final ContaFinanceiraRepository contaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final MovimentoFinanceiroRepository movimentoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoria;
    private final ZoneId fuso;

    public FinanceiroService(ContaFinanceiraRepository contaRepository,
                             LancamentoRepository lancamentoRepository,
                             MovimentoFinanceiroRepository movimentoRepository,
                             ClienteRepository clienteRepository,
                             UsuarioRepository usuarioRepository,
                             AuditoriaService auditoria,
                             @Value("${app.timezone:America/Sao_Paulo}") String fuso) {
        this.contaRepository = contaRepository;
        this.lancamentoRepository = lancamentoRepository;
        this.movimentoRepository = movimentoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoria = auditoria;
        this.fuso = ZoneId.of(fuso);
    }

    // ================================================================== contas

    @Transactional(readOnly = true)
    public List<ContaDto> listarContas(UsuarioLogado quem) {
        Map<Long, BigDecimal> saldos = saldosPorConta(quem.empresaId());
        return contaRepository.findByEmpresaIdOrderByNomeAsc(quem.empresaId()).stream()
                .map(c -> paraDto(c, saldos)).toList();
    }

    @Transactional
    public ContaDto criarConta(UsuarioLogado quem, ContaRequest req) {
        String nome = req.nome().trim();
        if (contaRepository.existsByEmpresaIdAndNomeIgnoreCase(quem.empresaId(), nome)) {
            throw erro(HttpStatus.CONFLICT, "Ja existe uma conta com o nome " + nome);
        }
        ContaFinanceira c = new ContaFinanceira();
        c.setEmpresaId(quem.empresaId());
        c.setNome(nome);
        c.setTipo(tipoConta(req.tipo()));
        c.setSaldoInicial(dinheiro(req.saldoInicial() == null ? BigDecimal.ZERO : req.saldoInicial()));
        c.setCriadoEm(agora());
        contaRepository.save(c);
        auditoria.registrar(quem, "CRIAR", MODULO_LOG, "ContaFinanceira", c.getId(), "Conta criada: " + nome);
        return paraDto(c, Map.of());
    }

    @Transactional
    public ContaDto atualizarConta(UsuarioLogado quem, Long id, ContaRequest req) {
        ContaFinanceira c = contaRepository.findByIdAndEmpresaId(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Conta nao encontrada"));
        String nome = req.nome().trim();
        if (contaRepository.existsByEmpresaIdAndNomeIgnoreCaseAndIdNot(quem.empresaId(), nome, c.getId())) {
            throw erro(HttpStatus.CONFLICT, "Ja existe uma conta com o nome " + nome);
        }
        c.setNome(nome);
        c.setTipo(tipoConta(req.tipo()));
        if (req.saldoInicial() != null) {
            c.setSaldoInicial(dinheiro(req.saldoInicial()));
        }
        if (req.ativo() != null) {
            c.setAtivo(req.ativo());
        }
        auditoria.registrar(quem, "EDITAR", MODULO_LOG, "ContaFinanceira", c.getId(), "Conta editada: " + nome);
        return paraDto(c, saldosPorConta(quem.empresaId()));
    }

    // ================================================================== lancamentos

    @Transactional
    public LancamentoDto criarLancamento(UsuarioLogado quem, LancamentoRequest req) {
        String tipo = tipoLancamento(req.tipo());
        int repeticoes = req.repeticoes() == null ? 1 : req.repeticoes();
        if (repeticoes < 1 || repeticoes > MAX_REPETICOES) {
            throw erro(HttpStatus.BAD_REQUEST, "A repeticao deve ser de 1 a " + MAX_REPETICOES + " meses");
        }
        Cliente cliente = clienteDoLancamento(quem, req.clienteId());
        BigDecimal valor = dinheiro(req.valor());
        String grupo = repeticoes > 1 ? UUID.randomUUID().toString() : null;

        Lancamento primeiro = null;
        for (int i = 0; i < repeticoes; i++) {
            Lancamento l = new Lancamento();
            l.setEmpresaId(quem.empresaId());
            l.setTipo(tipo);
            l.setDescricao(req.descricao().trim());
            l.setCategoria(texto(req.categoria()));
            l.setValor(valor);
            l.setVencimento(req.vencimento().plusMonths(i));
            l.setClienteId(cliente == null ? null : cliente.getId());
            l.setFavorecido(texto(req.favorecido()));
            l.setObservacao(texto(req.observacao()));
            l.setCriadoEm(agora());
            l.setCriadoPor(quem.id());
            if (grupo != null) {
                l.setGrupoRecorrencia(grupo);
                l.setParcela(i + 1);
                l.setTotalParcelas(repeticoes);
            }
            lancamentoRepository.save(l);
            if (primeiro == null) {
                primeiro = l;
            }
        }
        auditoria.registrar(quem, "CRIAR", MODULO_LOG, "Lancamento", primeiro.getId(),
                "Conta a " + (Lancamento.RECEBER.equals(tipo) ? "receber" : "pagar") + " criada: "
                        + primeiro.getDescricao() + " - R$ " + valor.toPlainString()
                        + (repeticoes > 1 ? " (x" + repeticoes + " meses)" : ""));
        return paraDto(primeiro, nomesClientes(List.of(primeiro)), hoje(), List.of());
    }

    /** Todos os em aberto + os quitados nos ultimos 180 dias. Os filtros finos ficam na tela. */
    @Transactional(readOnly = true)
    public List<LancamentoDto> listarLancamentos(UsuarioLogado quem, String tipoPedido) {
        String tipo = tipoLancamento(tipoPedido);
        LocalDate hoje = hoje();
        List<Lancamento> lista = new ArrayList<>(lancamentoRepository.abertos(quem.empresaId(), tipo));
        lista.addAll(lancamentoRepository.quitadosDesde(quem.empresaId(), tipo, hoje.minusDays(DIAS_QUITADOS_VISIVEIS)));
        Map<Long, String> clientes = nomesClientes(lista);
        return lista.stream().map(l -> paraDto(l, clientes, hoje, null)).toList();
    }

    @Transactional(readOnly = true)
    public LancamentoDto buscarLancamento(UsuarioLogado quem, Long id) {
        Lancamento l = obterLancamento(quem, id);
        return paraDto(l, nomesClientes(List.of(l)), hoje(), baixasDe(quem, l));
    }

    @Transactional(readOnly = true)
    public LancamentoResumoDto resumo(UsuarioLogado quem, String tipoPedido) {
        String tipo = tipoLancamento(tipoPedido);
        LocalDate hoje = hoje();
        BigDecimal vencido = BigDecimal.ZERO;
        BigDecimal vence7 = BigDecimal.ZERO;
        BigDecimal vence30 = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        long qtdVencidos = 0;
        for (Lancamento l : lancamentoRepository.abertos(quem.empresaId(), tipo)) {
            BigDecimal saldo = l.getSaldo();
            total = total.add(saldo);
            if (l.getVencimento().isBefore(hoje)) {
                vencido = vencido.add(saldo);
                qtdVencidos++;
            } else {
                if (!l.getVencimento().isAfter(hoje.plusDays(7))) {
                    vence7 = vence7.add(saldo);
                }
                if (!l.getVencimento().isAfter(hoje.plusDays(30))) {
                    vence30 = vence30.add(saldo);
                }
            }
        }
        BigDecimal baixado = movimentoRepository.somaBaixas(quem.empresaId(),
                Lancamento.RECEBER.equals(tipo) ? MovimentoFinanceiro.ENTRADA : MovimentoFinanceiro.SAIDA,
                hoje.withDayOfMonth(1), hoje.withDayOfMonth(hoje.lengthOfMonth()));
        return new LancamentoResumoDto(vencido, qtdVencidos, vence7, vence30, total, baixado);
    }

    @Transactional
    public LancamentoDto atualizarLancamento(UsuarioLogado quem, Long id, LancamentoRequest req) {
        Lancamento l = lancamentoRepository.buscarParaAtualizar(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Lancamento nao encontrado"));
        if (!Lancamento.ABERTO.equals(l.getStatus())) {
            throw erro(HttpStatus.CONFLICT, "So e possivel editar lancamentos em aberto");
        }
        if (!l.getTipo().equals(tipoLancamento(req.tipo()))) {
            throw erro(HttpStatus.BAD_REQUEST, "Nao e possivel mudar o tipo do lancamento");
        }
        BigDecimal valor = dinheiro(req.valor());
        if (l.getVendaId() != null && valor.compareTo(l.getValor()) != 0) {
            throw erro(HttpStatus.BAD_REQUEST, "O valor de um fiado de venda nao pode ser alterado");
        }
        if (valor.compareTo(l.getValorPago()) < 0) {
            throw erro(HttpStatus.BAD_REQUEST, "O valor nao pode ser menor que o ja baixado (R$ "
                    + l.getValorPago().toPlainString() + ")");
        }
        Cliente cliente = clienteDoLancamento(quem, req.clienteId());
        l.setDescricao(req.descricao().trim());
        l.setCategoria(texto(req.categoria()));
        l.setValor(valor);
        l.setVencimento(req.vencimento());
        l.setClienteId(cliente == null ? null : cliente.getId());
        l.setFavorecido(texto(req.favorecido()));
        l.setObservacao(texto(req.observacao()));
        if (l.getValorPago().signum() > 0 && l.getValorPago().compareTo(l.getValor()) == 0) {
            l.setStatus(Lancamento.PAGO);
            l.setQuitadoEm(hoje());
        }
        auditoria.registrar(quem, "EDITAR", MODULO_LOG, "Lancamento", l.getId(), "Lancamento editado: " + l.getDescricao());
        return paraDto(l, nomesClientes(List.of(l)), hoje(), baixasDe(quem, l));
    }

    @Transactional
    public LancamentoDto baixar(UsuarioLogado quem, Long id, BaixaRequest req) {
        Lancamento l = lancamentoRepository.buscarParaAtualizar(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Lancamento nao encontrado"));
        if (!Lancamento.ABERTO.equals(l.getStatus())) {
            throw erro(HttpStatus.CONFLICT, "Este lancamento nao esta em aberto");
        }
        BigDecimal valor = dinheiro(req.valor());
        if (valor.compareTo(l.getSaldo()) > 0) {
            throw erro(HttpStatus.BAD_REQUEST, "O valor e maior que o saldo em aberto (R$ " + l.getSaldo().toPlainString() + ")");
        }
        validarDataNaoFutura(req.data());
        ContaFinanceira conta = contaAtiva(quem, req.contaId());
        boolean receber = Lancamento.RECEBER.equals(l.getTipo());

        MovimentoFinanceiro m = novoMovimento(quem, conta, receber ? MovimentoFinanceiro.ENTRADA : MovimentoFinanceiro.SAIDA,
                valor, req.data(), l.getDescricao(), forma(req.forma()));
        m.setLancamentoId(l.getId());
        movimentoRepository.save(m);

        l.setValorPago(l.getValorPago().add(valor));
        if (l.getValorPago().compareTo(l.getValor()) >= 0) {
            l.setStatus(Lancamento.PAGO);
            l.setQuitadoEm(req.data());
        }
        auditoria.registrar(quem, receber ? "RECEBER" : "PAGAR", MODULO_LOG, "Lancamento", l.getId(),
                (receber ? "Recebimento de R$ " : "Pagamento de R$ ") + valor.toPlainString() + " em " + l.getDescricao()
                        + " (conta " + conta.getNome() + ")");
        return paraDto(l, nomesClientes(List.of(l)), hoje(), baixasDe(quem, l));
    }

    /** Desfaz uma baixa (ou uma movimentacao avulsa). Movimentos de venda so se desfazem cancelando a venda. */
    @Transactional
    public void estornarMovimento(UsuarioLogado quem, Long movimentoId) {
        MovimentoFinanceiro m = movimentoRepository.findByIdAndEmpresaId(movimentoId, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Movimentacao nao encontrada"));
        if (m.isEstornado()) {
            throw erro(HttpStatus.CONFLICT, "Esta movimentacao ja foi estornada");
        }
        if (m.getVendaId() != null) {
            throw erro(HttpStatus.CONFLICT, "Movimentacao de venda: para desfazer, cancele a venda no PDV");
        }
        if (FORMA_SANGRIA.equals(m.getForma()) || FORMA_SUPRIMENTO.equals(m.getForma())) {
            throw erro(HttpStatus.CONFLICT, "Sangria e suprimento sao do caixa do PDV e nao podem ser estornados aqui");
        }
        if (m.getLancamentoId() != null) {
            Lancamento l = lancamentoRepository.buscarParaAtualizar(m.getLancamentoId(), quem.empresaId())
                    .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Lancamento nao encontrado"));
            l.setValorPago(l.getValorPago().subtract(m.getValor()).max(BigDecimal.ZERO));
            if (Lancamento.PAGO.equals(l.getStatus())) {
                l.setStatus(Lancamento.ABERTO);
                l.setQuitadoEm(null);
            }
        }
        m.setEstornado(true);
        auditoria.registrar(quem, "ESTORNAR", MODULO_LOG, "MovimentoFinanceiro", m.getId(),
                "Estorno de " + m.getTipo().toLowerCase(Locale.ROOT) + " de R$ " + m.getValor().toPlainString()
                        + ": " + m.getDescricao());
    }

    @Transactional
    public LancamentoDto cancelarLancamento(UsuarioLogado quem, Long id) {
        Lancamento l = lancamentoRepository.buscarParaAtualizar(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Lancamento nao encontrado"));
        if (!Lancamento.ABERTO.equals(l.getStatus())) {
            throw erro(HttpStatus.CONFLICT, "So e possivel cancelar lancamentos em aberto");
        }
        if (l.getVendaId() != null) {
            throw erro(HttpStatus.CONFLICT, "Este lancamento vem de uma venda: para cancelar, cancele a venda no PDV");
        }
        if (l.getValorPago().signum() > 0) {
            throw erro(HttpStatus.CONFLICT, "Ja houve baixa neste lancamento. Estorne as baixas antes de cancelar.");
        }
        l.setStatus(Lancamento.CANCELADO);
        auditoria.registrar(quem, "CANCELAR", MODULO_LOG, "Lancamento", l.getId(), "Lancamento cancelado: " + l.getDescricao());
        return paraDto(l, nomesClientes(List.of(l)), hoje(), baixasDe(quem, l));
    }

    // ================================================================== caixa

    @Transactional(readOnly = true)
    public CaixaDto caixa(UsuarioLogado quem, LocalDate de, LocalDate ate, Long contaId) {
        LocalDate hoje = hoje();
        LocalDate fim = ate != null ? ate : hoje;
        LocalDate inicio = de != null ? de : hoje.withDayOfMonth(1);
        if (inicio.isAfter(fim)) {
            throw erro(HttpStatus.BAD_REQUEST, "A data inicial nao pode ser depois da data final");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) > 366) {
            throw erro(HttpStatus.BAD_REQUEST, "Escolha um periodo de no maximo 1 ano");
        }
        List<ContaFinanceira> contas = contaRepository.findByEmpresaIdOrderByNomeAsc(quem.empresaId());
        if (contaId != null && contas.stream().noneMatch(c -> c.getId().equals(contaId))) {
            throw erro(HttpStatus.NOT_FOUND, "Conta nao encontrada");
        }
        Map<Long, BigDecimal> saldos = saldosPorConta(quem.empresaId());

        List<MovimentoFinanceiro> doPeriodo = movimentoRepository.doPeriodo(quem.empresaId(), inicio, fim).stream()
                .filter(m -> contaId == null || m.getContaId().equals(contaId)).toList();
        BigDecimal entradas = BigDecimal.ZERO;
        BigDecimal saidas = BigDecimal.ZERO;
        for (MovimentoFinanceiro m : doPeriodo) {
            if (m.isEstornado()) {
                continue;
            }
            if (MovimentoFinanceiro.ENTRADA.equals(m.getTipo())) {
                entradas = entradas.add(m.getValor());
            } else {
                saidas = saidas.add(m.getValor());
            }
        }

        BigDecimal saldoAtual = BigDecimal.ZERO;
        for (ContaFinanceira c : contas) {
            if (contaId == null || c.getId().equals(contaId)) {
                saldoAtual = saldoAtual.add(c.getSaldoInicial()).add(saldos.getOrDefault(c.getId(), BigDecimal.ZERO));
            }
        }

        BigDecimal entFut = BigDecimal.ZERO;
        BigDecimal saiFut = BigDecimal.ZERO;
        BigDecimal entRec = BigDecimal.ZERO;
        BigDecimal saiRec = BigDecimal.ZERO;
        for (Lancamento l : lancamentoRepository.abertosDeTodosOsTipos(quem.empresaId())) {
            if (l.getVencimento().isBefore(hoje)) {
                continue;
            }
            boolean receber = Lancamento.RECEBER.equals(l.getTipo());
            boolean recorrente = l.getGrupoRecorrencia() != null;
            if (receber) {
                entFut = entFut.add(l.getSaldo());
                if (recorrente) {
                    entRec = entRec.add(l.getSaldo());
                }
            } else {
                saiFut = saiFut.add(l.getSaldo());
                if (recorrente) {
                    saiRec = saiRec.add(l.getSaldo());
                }
            }
        }

        boolean truncado = doPeriodo.size() > MAX_MOVIMENTOS;
        List<MovimentoFinanceiro> exibidos = truncado ? doPeriodo.subList(0, MAX_MOVIMENTOS) : doPeriodo;
        return new CaixaDto(saldoAtual, entradas, saidas, entFut, saiFut, entRec, saiRec, truncado,
                paraDtos(exibidos, contas));
    }

    @Transactional
    public MovimentoDto criarMovimentoAvulso(UsuarioLogado quem, MovimentoAvulsoRequest req) {
        String tipo = req.tipo().trim().toUpperCase(Locale.ROOT);
        if (!MovimentoFinanceiro.ENTRADA.equals(tipo) && !MovimentoFinanceiro.SAIDA.equals(tipo)) {
            throw erro(HttpStatus.BAD_REQUEST, "Tipo invalido (use ENTRADA ou SAIDA)");
        }
        validarDataNaoFutura(req.data());
        ContaFinanceira conta = contaAtiva(quem, req.contaId());
        MovimentoFinanceiro m = novoMovimento(quem, conta, tipo, dinheiro(req.valor()), req.data(),
                req.descricao().trim(), forma(req.forma()));
        movimentoRepository.save(m);
        auditoria.registrar(quem, "CRIAR", MODULO_LOG, "MovimentoFinanceiro", m.getId(),
                (MovimentoFinanceiro.ENTRADA.equals(tipo) ? "Entrada" : "Saida") + " avulsa de R$ "
                        + m.getValor().toPlainString() + ": " + m.getDescricao() + " (conta " + conta.getNome() + ")");
        return paraDtos(List.of(m), List.of(conta)).get(0);
    }

    // ================================================================== integracao com o PDV

    /**
     * Chamado pelo PDV ao concluir uma venda (na mesma transacao): pagamentos que nao sao fiado entram no caixa
     * da conta padrao; o fiado vira uma conta a receber ligada a venda.
     */
    @Transactional
    public void registrarVenda(UsuarioLogado quem, Long vendaId, Long numero, Long clienteId,
                               List<PagamentoVenda> pagamentos, LocalDate vencimentoFiado) {
        ContaFinanceira conta = null;
        BigDecimal fiado = BigDecimal.ZERO;
        for (PagamentoVenda p : pagamentos) {
            if ("FIADO".equals(p.forma())) {
                fiado = fiado.add(p.valor());
                continue;
            }
            if (conta == null) {
                conta = contaPadrao(quem.empresaId());
            }
            MovimentoFinanceiro m = novoMovimento(quem, conta, MovimentoFinanceiro.ENTRADA, p.valor(), hoje(),
                    "Venda n. " + numero, p.forma());
            m.setVendaId(vendaId);
            movimentoRepository.save(m);
        }
        if (fiado.signum() > 0) {
            Lancamento l = new Lancamento();
            l.setEmpresaId(quem.empresaId());
            l.setTipo(Lancamento.RECEBER);
            l.setDescricao("Venda n. " + numero + " (fiado)");
            l.setCategoria("Vendas");
            l.setValor(fiado);
            l.setVencimento(vencimentoFiado != null ? vencimentoFiado : hoje().plusDays(30));
            l.setClienteId(clienteId);
            l.setVendaId(vendaId);
            l.setCriadoEm(agora());
            l.setCriadoPor(quem.id());
            lancamentoRepository.save(l);
        }
    }

    /** Sangria (saida) ou suprimento (entrada) do caixa do PDV, na conta padrao. Nao se estorna pelo Financeiro. */
    @Transactional
    public void registrarMovimentoDeCaixa(UsuarioLogado quem, boolean sangria, BigDecimal valor, String descricao) {
        ContaFinanceira conta = contaPadrao(quem.empresaId());
        MovimentoFinanceiro m = novoMovimento(quem, conta,
                sangria ? MovimentoFinanceiro.SAIDA : MovimentoFinanceiro.ENTRADA, valor, hoje(),
                descricao.length() > 150 ? descricao.substring(0, 150) : descricao,
                sangria ? FORMA_SANGRIA : FORMA_SUPRIMENTO);
        movimentoRepository.save(m);
    }

    /** Chamado pelo PDV ao cancelar uma venda: estorna as entradas e cancela o fiado (se nada foi recebido dele). */
    @Transactional
    public void cancelarVenda(UsuarioLogado quem, Long vendaId) {
        List<Lancamento> fiados = lancamentoRepository.travarPorVenda(vendaId, quem.empresaId());
        for (Lancamento l : fiados) {
            if (l.getValorPago().signum() > 0) {
                throw erro(HttpStatus.CONFLICT, "O fiado desta venda ja teve recebimento (R$ "
                        + l.getValorPago().toPlainString() + "). Estorne os recebimentos em Financeiro > Contas a receber "
                        + "antes de cancelar a venda.");
            }
        }
        for (Lancamento l : fiados) {
            l.setStatus(Lancamento.CANCELADO);
        }
        for (MovimentoFinanceiro m : movimentoRepository.findByVendaIdAndEmpresaIdAndEstornadoFalse(vendaId, quem.empresaId())) {
            m.setEstornado(true);
        }
    }

    // ================================================================== apoio

    /** Conta que recebe as vendas: a primeira ativa do tipo CAIXA; senao a primeira ativa; senao cria "Caixa". */
    private ContaFinanceira contaPadrao(Long empresaId) {
        List<ContaFinanceira> ativas = contaRepository.findByEmpresaIdAndAtivoTrueOrderByIdAsc(empresaId);
        for (ContaFinanceira c : ativas) {
            if (ContaFinanceira.CAIXA.equals(c.getTipo())) {
                return c;
            }
        }
        if (!ativas.isEmpty()) {
            return ativas.get(0);
        }
        for (ContaFinanceira c : contaRepository.findByEmpresaIdOrderByNomeAsc(empresaId)) {
            if ("Caixa".equalsIgnoreCase(c.getNome())) {
                c.setAtivo(true);
                return c;
            }
        }
        ContaFinanceira c = new ContaFinanceira();
        c.setEmpresaId(empresaId);
        c.setNome("Caixa");
        c.setTipo(ContaFinanceira.CAIXA);
        c.setCriadoEm(agora());
        return contaRepository.save(c);
    }

    private ContaFinanceira contaAtiva(UsuarioLogado quem, Long contaId) {
        ContaFinanceira c = contaRepository.findByIdAndEmpresaId(contaId, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.BAD_REQUEST, "Conta nao encontrada"));
        if (!c.isAtivo()) {
            throw erro(HttpStatus.CONFLICT, "A conta " + c.getNome() + " esta inativa");
        }
        return c;
    }

    private MovimentoFinanceiro novoMovimento(UsuarioLogado quem, ContaFinanceira conta, String tipo, BigDecimal valor,
                                              LocalDate data, String descricao, String forma) {
        MovimentoFinanceiro m = new MovimentoFinanceiro();
        m.setEmpresaId(quem.empresaId());
        m.setContaId(conta.getId());
        m.setTipo(tipo);
        m.setValor(valor);
        m.setData(data);
        m.setDescricao(descricao);
        m.setForma(forma);
        m.setUsuarioId(quem.id());
        m.setCriadoEm(agora());
        return m;
    }

    private Cliente clienteDoLancamento(UsuarioLogado quem, Long clienteId) {
        if (clienteId == null) {
            return null;
        }
        return clienteRepository.findByIdAndEmpresaId(clienteId, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.BAD_REQUEST, "Cliente nao encontrado"));
    }

    private Lancamento obterLancamento(UsuarioLogado quem, Long id) {
        return lancamentoRepository.findByIdAndEmpresaId(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Lancamento nao encontrado"));
    }

    private Map<Long, BigDecimal> saldosPorConta(Long empresaId) {
        Map<Long, BigDecimal> saldos = new HashMap<>();
        for (Object[] linha : movimentoRepository.somasPorConta(empresaId)) {
            Long contaId = (Long) linha[0];
            BigDecimal soma = (BigDecimal) linha[2];
            boolean entrada = MovimentoFinanceiro.ENTRADA.equals(linha[1]);
            saldos.merge(contaId, entrada ? soma : soma.negate(), BigDecimal::add);
        }
        return saldos;
    }

    private ContaDto paraDto(ContaFinanceira c, Map<Long, BigDecimal> saldos) {
        BigDecimal atual = c.getSaldoInicial().add(saldos.getOrDefault(c.getId(), BigDecimal.ZERO));
        return new ContaDto(c.getId(), c.getNome(), c.getTipo(), c.getSaldoInicial(), atual, c.isAtivo());
    }

    private List<MovimentoDto> baixasDe(UsuarioLogado quem, Lancamento l) {
        List<MovimentoFinanceiro> movs = movimentoRepository
                .findByLancamentoIdAndEmpresaIdOrderByIdAsc(l.getId(), quem.empresaId());
        return paraDtos(movs, contaRepository.findByEmpresaIdOrderByNomeAsc(quem.empresaId()));
    }

    private List<MovimentoDto> paraDtos(List<MovimentoFinanceiro> movs, List<ContaFinanceira> contas) {
        Map<Long, String> nomesContas = contas.stream().collect(Collectors.toMap(ContaFinanceira::getId, ContaFinanceira::getNome));
        Set<Long> idsUsuarios = movs.stream().map(MovimentoFinanceiro::getUsuarioId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> nomesUsuarios = new HashMap<>();
        if (!idsUsuarios.isEmpty()) {
            for (Usuario u : usuarioRepository.findAllById(idsUsuarios)) {
                nomesUsuarios.put(u.getId(), u.getNome());
            }
        }
        return movs.stream().map(m -> new MovimentoDto(m.getId(), m.getContaId(), nomesContas.get(m.getContaId()),
                m.getTipo(), m.getValor(), m.getData(), m.getDescricao(), m.getForma(), m.getLancamentoId(),
                m.getVendaId(), m.getUsuarioId() == null ? null : nomesUsuarios.get(m.getUsuarioId()),
                m.isEstornado(), m.getCriadoEm())).toList();
    }

    private Map<Long, String> nomesClientes(Collection<Lancamento> lancamentos) {
        Set<Long> ids = lancamentos.stream().map(Lancamento::getClienteId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> nomes = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Cliente c : clienteRepository.findAllById(ids)) {
                nomes.put(c.getId(), c.getNome());
            }
        }
        return nomes;
    }

    private LancamentoDto paraDto(Lancamento l, Map<Long, String> clientes, LocalDate hoje, List<MovimentoDto> baixas) {
        boolean vencida = Lancamento.ABERTO.equals(l.getStatus()) && l.getVencimento().isBefore(hoje);
        return new LancamentoDto(l.getId(), l.getTipo(), l.getDescricao(), l.getCategoria(), l.getValor(),
                l.getValorPago(), l.getSaldo(), l.getVencimento(), l.getStatus(), vencida, l.getQuitadoEm(),
                l.getClienteId(), l.getClienteId() == null ? null : clientes.get(l.getClienteId()), l.getFavorecido(),
                l.getVendaId(), l.getGrupoRecorrencia() != null, l.getParcela(), l.getTotalParcelas(),
                l.getObservacao(), baixas);
    }

    private void validarDataNaoFutura(LocalDate data) {
        if (data.isAfter(hoje())) {
            throw erro(HttpStatus.BAD_REQUEST, "A data nao pode ser depois de hoje");
        }
    }

    private String tipoLancamento(String tipo) {
        String t = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        if (!Lancamento.RECEBER.equals(t) && !Lancamento.PAGAR.equals(t)) {
            throw erro(HttpStatus.BAD_REQUEST, "Tipo invalido (use RECEBER ou PAGAR)");
        }
        return t;
    }

    private String tipoConta(String tipo) {
        String t = tipo == null || tipo.isBlank() ? ContaFinanceira.BANCO : tipo.trim().toUpperCase(Locale.ROOT);
        if (!TIPOS_CONTA.contains(t)) {
            throw erro(HttpStatus.BAD_REQUEST, "Tipo de conta invalido (use CAIXA, BANCO ou OUTRA)");
        }
        return t;
    }

    private String forma(String forma) {
        if (forma == null || forma.isBlank()) {
            return null;
        }
        String f = forma.trim().toUpperCase(Locale.ROOT);
        if (!FORMAS.contains(f)) {
            throw erro(HttpStatus.BAD_REQUEST, "Forma de pagamento invalida: " + forma);
        }
        return f;
    }

    private static BigDecimal dinheiro(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private static String texto(String t) {
        if (t == null) {
            return null;
        }
        String s = t.trim();
        return s.isEmpty() ? null : s;
    }

    private LocalDate hoje() {
        return LocalDate.now(fuso);
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
