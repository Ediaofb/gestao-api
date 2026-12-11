package br.com.lydero.gestao_api.pdv;

import br.com.lydero.gestao_api.caixa.CaixaService;
import br.com.lydero.gestao_api.financeiro.FinanceiroService;
import br.com.lydero.gestao_api.financeiro.PagamentoVenda;
import br.com.lydero.gestao_api.auditoria.AuditoriaService;
import br.com.lydero.gestao_api.cliente.Cliente;
import br.com.lydero.gestao_api.cliente.ClienteRepository;
import br.com.lydero.gestao_api.common.UsuarioLogado;
import br.com.lydero.gestao_api.estoque.EstoqueService;
import br.com.lydero.gestao_api.estoque.KitItem;
import br.com.lydero.gestao_api.estoque.KitItemRepository;
import br.com.lydero.gestao_api.estoque.MovimentacaoEstoque;
import br.com.lydero.gestao_api.estoque.MovimentacaoRepository;
import br.com.lydero.gestao_api.estoque.Produto;
import br.com.lydero.gestao_api.estoque.ProdutoRepository;
import br.com.lydero.gestao_api.estoque.dto.ProdutoDto;
import br.com.lydero.gestao_api.pdv.dto.CatalogoItemDto;
import br.com.lydero.gestao_api.pdv.dto.ClienteBuscaDto;
import br.com.lydero.gestao_api.pdv.dto.ItemVendaRequest;
import br.com.lydero.gestao_api.pdv.dto.PagamentoRequest;
import br.com.lydero.gestao_api.pdv.dto.VendaDto;
import br.com.lydero.gestao_api.pdv.dto.VendaItemDto;
import br.com.lydero.gestao_api.pdv.dto.VendaPagamentoDto;
import br.com.lydero.gestao_api.pdv.dto.VendaRequest;
import br.com.lydero.gestao_api.pdv.dto.VendaResumoDto;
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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Regras do PDV.
 *
 *  - O preco vem do cadastro; so quem tem PDV:EDITAR pode praticar outro preco.
 *  - Kit baixa os produtos que o compoem; servico nao baixa nada.
 *  - Venda sem estoque suficiente e recusada (nada e gravado).
 *  - Troco so existe em dinheiro. FIADO exige cliente e fica marcado como "a receber".
 *  - Cancelamento devolve ao estoque exatamente o que saiu (guardado em venda_baixa_estoque).
 *  - As vendas da mesma empresa sao gravadas uma por vez (trava na linha da empresa), o que
 *    garante a numeracao sequencial sem repeticao.
 */
@Service
public class PdvService {

    private static final String MODULO_LOG = "PDV";
    private static final String ENTIDADE_LOG = "Venda";
    private static final BigDecimal CEM = new BigDecimal("100");
    private static final Set<String> FORMAS = Set.of("DINHEIRO", "PIX", "DEBITO", "CREDITO", "FIADO");
    private static final int MAX_ITENS = 200;

    private final VendaRepository vendaRepository;
    private final VendaItemRepository itemRepository;
    private final VendaPagamentoRepository pagamentoRepository;
    private final VendaBaixaEstoqueRepository baixaRepository;
    private final ProdutoRepository produtoRepository;
    private final KitItemRepository kitItemRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final EstoqueService estoqueService;
    private final AuditoriaService auditoria;
    private final FinanceiroService financeiroService;
    private final CaixaService caixaService;
    private final ZoneId fuso;

    public PdvService(VendaRepository vendaRepository,
                      VendaItemRepository itemRepository,
                      VendaPagamentoRepository pagamentoRepository,
                      VendaBaixaEstoqueRepository baixaRepository,
                      ProdutoRepository produtoRepository,
                      KitItemRepository kitItemRepository,
                      MovimentacaoRepository movimentacaoRepository,
                      ClienteRepository clienteRepository,
                      UsuarioRepository usuarioRepository,
                      EstoqueService estoqueService,
                      AuditoriaService auditoria,
                      FinanceiroService financeiroService,
                      CaixaService caixaService,
                      @Value("${app.timezone:America/Sao_Paulo}") String fuso) {
        this.vendaRepository = vendaRepository;
        this.itemRepository = itemRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.baixaRepository = baixaRepository;
        this.produtoRepository = produtoRepository;
        this.kitItemRepository = kitItemRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.estoqueService = estoqueService;
        this.auditoria = auditoria;
        this.financeiroService = financeiroService;
        this.caixaService = caixaService;
        this.fuso = ZoneId.of(fuso);
    }

    // ------------------------------------------------------------------ apoio da tela de venda

    /** Itens ativos que podem ser vendidos (reaproveita o calculo de disponibilidade do Estoque). */
    @Transactional(readOnly = true)
    public List<CatalogoItemDto> catalogo(UsuarioLogado quem) {
        return estoqueService.listar(quem).stream()
                .filter(ProdutoDto::ativo)
                .map(p -> new CatalogoItemDto(p.id(), p.tipo(), p.codigo(), p.nome(), p.categoria(), p.unidade(),
                        p.tamanho(), p.cor(), p.valorVenda(), p.quantidade()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClienteBuscaDto> clientes(UsuarioLogado quem) {
        return clienteRepository.findByEmpresaIdOrderByNomeAsc(quem.empresaId()).stream()
                .filter(Cliente::isAtivo)
                .map(c -> new ClienteBuscaDto(c.getId(), c.getNome(), c.getDocumento(), c.getTelefone()))
                .toList();
    }

    // ------------------------------------------------------------------ consultas

    @Transactional(readOnly = true)
    public List<VendaResumoDto> listar(UsuarioLogado quem, LocalDate de, LocalDate ate) {
        LocalDate fim = ate != null ? ate : LocalDate.now(fuso);
        LocalDate inicio = de != null ? de : fim.minusDays(29);
        if (inicio.isAfter(fim)) {
            throw erro(HttpStatus.BAD_REQUEST, "A data inicial nao pode ser depois da data final");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) > 366) {
            throw erro(HttpStatus.BAD_REQUEST, "Escolha um periodo de no maximo 1 ano");
        }
        List<Venda> vendas = vendaRepository
                .findByEmpresaIdAndCriadoEmGreaterThanEqualAndCriadoEmLessThanOrderByIdDesc(
                        quem.empresaId(), emUtc(inicio), emUtc(fim.plusDays(1)));

        Map<Long, String> clientes = nomesClientes(vendas.stream().map(Venda::getClienteId).toList());
        Map<Long, String> usuarios = nomesUsuarios(vendas.stream().map(Venda::getUsuarioId).toList());
        Map<Long, List<String>> formas = new HashMap<>();
        if (!vendas.isEmpty()) {
            for (VendaPagamento p : pagamentoRepository.findByVendaIdIn(vendas.stream().map(Venda::getId).toList())) {
                List<String> lista = formas.computeIfAbsent(p.getVendaId(), k -> new ArrayList<>());
                if (!lista.contains(p.getForma())) {
                    lista.add(p.getForma());
                }
            }
        }
        return vendas.stream().map(v -> new VendaResumoDto(v.getId(), v.getNumero(), v.getStatus(), v.getCriadoEm(),
                nome(clientes, v.getClienteId()), nome(usuarios, v.getUsuarioId()), v.getTotal(),
                formas.getOrDefault(v.getId(), List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public VendaDto buscar(UsuarioLogado quem, Long id) {
        return detalhar(obter(quem, id));
    }

    // ------------------------------------------------------------------ vender

    @Transactional
    public VendaDto criar(UsuarioLogado quem, VendaRequest req) {
        if (req.itens().size() > MAX_ITENS) {
            throw erro(HttpStatus.BAD_REQUEST, "Uma venda pode ter no maximo " + MAX_ITENS + " itens");
        }
        // Sem caixa aberto nao ha venda (o caixa fica travado ate o fim da venda)
        Long turnoId = caixaService.abertoParaVender(quem);
        // Uma venda por vez na empresa: numeracao sem repeticao e ordem fixa de travas no estoque.
        vendaRepository.travarEmpresa(quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Empresa nao encontrada"));

        Cliente cliente = null;
        if (req.clienteId() != null) {
            cliente = clienteRepository.findByIdAndEmpresaId(req.clienteId(), quem.empresaId())
                    .orElseThrow(() -> erro(HttpStatus.BAD_REQUEST, "Cliente nao encontrado"));
            if (!cliente.isAtivo()) {
                throw erro(HttpStatus.CONFLICT, "O cliente " + cliente.getNome() + " esta inativo");
            }
        }

        Map<Long, Produto> produtos = new HashMap<>();
        for (Produto p : produtoRepository.findByEmpresaIdOrderByNomeAsc(quem.empresaId())) {
            produtos.put(p.getId(), p);
        }
        Map<Long, List<KitItem>> kits = carregarKits(produtos);
        boolean podeAlterarPreco = quem.admin() || quem.possui("PDV:EDITAR");

        List<VendaItem> itens = new ArrayList<>();
        Map<Long, BigDecimal> baixa = new TreeMap<>(); // ordenado por id: travas sempre na mesma ordem
        BigDecimal subtotal = BigDecimal.ZERO;

        for (ItemVendaRequest ir : req.itens()) {
            Produto p = produtos.get(ir.produtoId());
            if (p == null) {
                throw erro(HttpStatus.BAD_REQUEST, "Item nao encontrado no cadastro");
            }
            if (!p.isAtivo()) {
                throw erro(HttpStatus.CONFLICT, "O item " + p.getNome() + " esta inativo");
            }
            BigDecimal qtd = ir.quantidade().setScale(3, RoundingMode.HALF_UP);
            if (qtd.signum() <= 0) {
                throw erro(HttpStatus.BAD_REQUEST, "Quantidade invalida para " + p.getNome());
            }
            BigDecimal tabela = p.getValorVenda();
            BigDecimal preco = tabela;
            if (ir.precoUnitario() != null) {
                BigDecimal pedido = ir.precoUnitario().setScale(2, RoundingMode.HALF_UP);
                if (pedido.compareTo(tabela) != 0) {
                    if (!podeAlterarPreco) {
                        throw erro(HttpStatus.FORBIDDEN,
                                "Voce nao tem permissao para alterar o preco (" + p.getNome() + ")");
                    }
                    preco = pedido;
                }
            }
            BigDecimal bruto = qtd.multiply(preco).setScale(2, RoundingMode.HALF_UP);
            BigDecimal desconto = calcularDesconto(ir.descontoTipo(), ir.descontoValor(), bruto,
                    "do item " + p.getNome());
            BigDecimal totalItem = bruto.subtract(desconto);

            VendaItem vi = new VendaItem();
            vi.setProdutoId(p.getId());
            vi.setTipo(p.getTipo());
            vi.setCodigo(p.getCodigo());
            vi.setNome(p.getNome());
            vi.setUnidade(p.getUnidade());
            vi.setQuantidade(qtd);
            vi.setPrecoTabela(tabela);
            vi.setPrecoUnitario(preco);
            vi.setDesconto(desconto);
            vi.setTotal(totalItem);
            vi.setCustoUnitario(custoUnitario(p, produtos, kits));
            itens.add(vi);
            subtotal = subtotal.add(totalItem);

            // o que sai do estoque: produto = ele mesmo; kit = produtos que o compoem; servico = nada
            if (p.isProduto()) {
                baixa.merge(p.getId(), qtd, BigDecimal::add);
            } else if (p.isKit()) {
                for (KitItem ki : kits.getOrDefault(p.getId(), List.of())) {
                    Produto item = produtos.get(ki.getItemId());
                    if (item != null && item.isProduto()) {
                        baixa.merge(item.getId(), ki.getQuantidade().multiply(qtd).setScale(3, RoundingMode.HALF_UP),
                                BigDecimal::add);
                    }
                }
            }
        }

        BigDecimal descontoVenda = calcularDesconto(req.descontoTipo(), req.descontoValor(), subtotal, "da venda");
        BigDecimal total = subtotal.subtract(descontoVenda);

        // pagamentos
        List<PagamentoRequest> pedidos = req.pagamentos() == null ? List.of() : req.pagamentos();
        BigDecimal pago = BigDecimal.ZERO;
        BigDecimal dinheiro = BigDecimal.ZERO;
        for (PagamentoRequest pr : pedidos) {
            String forma = pr.forma().trim().toUpperCase(Locale.ROOT);
            if (!FORMAS.contains(forma)) {
                throw erro(HttpStatus.BAD_REQUEST, "Forma de pagamento invalida: " + pr.forma());
            }
            if ("FIADO".equals(forma) && cliente == null) {
                throw erro(HttpStatus.BAD_REQUEST, "Venda no fiado precisa de cliente identificado");
            }
            BigDecimal valor = pr.valor().setScale(2, RoundingMode.HALF_UP);
            pago = pago.add(valor);
            if ("DINHEIRO".equals(forma)) {
                dinheiro = dinheiro.add(valor);
            }
        }
        BigDecimal troco = BigDecimal.ZERO;
        if (total.signum() == 0) {
            if (!pedidos.isEmpty()) {
                throw erro(HttpStatus.BAD_REQUEST, "Venda sem valor a pagar nao tem pagamento");
            }
        } else {
            if (pedidos.isEmpty()) {
                throw erro(HttpStatus.BAD_REQUEST, "Informe a forma de pagamento");
            }
            if (pago.compareTo(total) < 0) {
                throw erro(HttpStatus.BAD_REQUEST,
                        "Pagamento insuficiente. Faltam R$ " + total.subtract(pago).toPlainString());
            }
            troco = pago.subtract(total);
            if (troco.compareTo(dinheiro) > 0) {
                throw erro(HttpStatus.BAD_REQUEST, "So e possivel dar troco quando ha pagamento em dinheiro");
            }
        }

        // estoque: trava, confere e baixa
        long numero = vendaRepository.ultimoNumero(quem.empresaId()) + 1;
        List<Object[]> baixas = new ArrayList<>(); // {produto, quantidade, anterior, posterior}
        for (Map.Entry<Long, BigDecimal> e : baixa.entrySet()) {
            // o produto ja foi carregado acima: trava a linha e le a quantidade ATUAL do banco
            Produto p = produtos.get(e.getKey());
            if (p == null) {
                throw erro(HttpStatus.NOT_FOUND, "Item nao encontrado");
            }
            p.setQuantidade(produtoRepository.travarQuantidade(e.getKey(), quem.empresaId())
                    .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Item nao encontrado")));
            BigDecimal anterior = p.getQuantidade();
            if (anterior.compareTo(e.getValue()) < 0) {
                throw erro(HttpStatus.CONFLICT, "Estoque insuficiente de " + p.getNome() + ". Disponivel: "
                        + anterior.stripTrailingZeros().toPlainString() + " " + p.getUnidade()
                        + ", necessario: " + e.getValue().stripTrailingZeros().toPlainString());
            }
            p.setQuantidade(anterior.subtract(e.getValue()));
            baixas.add(new Object[] {p, e.getValue(), anterior, p.getQuantidade()});
        }

        Venda venda = new Venda();
        venda.setEmpresaId(quem.empresaId());
        venda.setNumero(numero);
        venda.setClienteId(cliente == null ? null : cliente.getId());
        venda.setUsuarioId(quem.id());
        venda.setTurnoId(turnoId);
        venda.setStatus(Venda.CONCLUIDA);
        venda.setSubtotal(subtotal);
        venda.setDesconto(descontoVenda);
        venda.setTotal(total);
        venda.setTroco(troco);
        venda.setObservacao(texto(req.observacao()));
        venda.setCriadoEm(LocalDateTime.now(ZoneOffset.UTC));
        vendaRepository.save(venda);

        for (VendaItem vi : itens) {
            vi.setVendaId(venda.getId());
            itemRepository.save(vi);
        }

        // pagamentos gravados: o troco sai do dinheiro (o valor gravado e o que de fato entrou na venda)
        BigDecimal trocoRestante = troco;
        List<PagamentoVenda> paraFinanceiro = new ArrayList<>();
        for (PagamentoRequest pr : pedidos) {
            String forma = pr.forma().trim().toUpperCase(Locale.ROOT);
            BigDecimal valor = pr.valor().setScale(2, RoundingMode.HALF_UP);
            if ("DINHEIRO".equals(forma) && trocoRestante.signum() > 0) {
                BigDecimal abatido = trocoRestante.min(valor);
                valor = valor.subtract(abatido);
                trocoRestante = trocoRestante.subtract(abatido);
            }
            if (valor.signum() > 0) {
                VendaPagamento vp = new VendaPagamento();
                vp.setVendaId(venda.getId());
                vp.setForma(forma);
                vp.setValor(valor);
                vp.setAReceber("FIADO".equals(forma));
                pagamentoRepository.save(vp);
                paraFinanceiro.add(new PagamentoVenda(forma, valor));
            }
        }

        for (Object[] b : baixas) {
            Produto p = (Produto) b[0];
            VendaBaixaEstoque vb = new VendaBaixaEstoque();
            vb.setVendaId(venda.getId());
            vb.setProdutoId(p.getId());
            vb.setQuantidade((BigDecimal) b[1]);
            baixaRepository.save(vb);
            registrarMovimento(quem, p, MovimentacaoEstoque.VENDA, (BigDecimal) b[1], (BigDecimal) b[2],
                    (BigDecimal) b[3], "VENDA", "Venda n. " + numero);
        }

        LocalDate hojeLocal = LocalDate.now(fuso);
        if (req.vencimentoFiado() != null && req.vencimentoFiado().isBefore(hojeLocal)) {
            throw erro(HttpStatus.BAD_REQUEST, "O vencimento do fiado nao pode ser antes de hoje");
        }
        financeiroService.registrarVenda(quem, venda.getId(), numero, venda.getClienteId(), paraFinanceiro,
                req.vencimentoFiado());

        auditoria.registrar(quem, "CRIAR", MODULO_LOG, ENTIDADE_LOG, venda.getId(),
                "Venda n. " + numero + " - total R$ " + total.toPlainString());
        return detalhar(venda);
    }

    // ------------------------------------------------------------------ cancelar

    @Transactional
    public VendaDto cancelar(UsuarioLogado quem, Long id, String motivo) {
        Venda venda = vendaRepository.buscarParaAtualizar(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Venda nao encontrada"));
        if (!Venda.CONCLUIDA.equals(venda.getStatus())) {
            throw erro(HttpStatus.CONFLICT, "Esta venda ja foi cancelada");
        }
        caixaService.validarCancelamento(quem, venda.getTurnoId());
        financeiroService.cancelarVenda(quem, venda.getId());
        Map<Long, BigDecimal> devolver = new TreeMap<>();
        for (VendaBaixaEstoque b : baixaRepository.findByVendaId(venda.getId())) {
            devolver.merge(b.getProdutoId(), b.getQuantidade(), BigDecimal::add);
        }
        for (Map.Entry<Long, BigDecimal> e : devolver.entrySet()) {
            Produto p = produtoRepository.buscarParaAtualizar(e.getKey(), quem.empresaId())
                    .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Item nao encontrado"));
            BigDecimal anterior = p.getQuantidade();
            p.setQuantidade(anterior.add(e.getValue()));
            registrarMovimento(quem, p, MovimentacaoEstoque.ESTORNO_VENDA, e.getValue(), anterior,
                    p.getQuantidade(), "CANCELAMENTO_VENDA", "Cancelamento da venda n. " + venda.getNumero());
        }
        venda.setStatus(Venda.CANCELADA);
        venda.setCanceladaEm(LocalDateTime.now(ZoneOffset.UTC));
        venda.setCanceladaPor(quem.id());
        venda.setMotivoCancelamento(motivo.trim());
        auditoria.registrar(quem, "CANCELAR", MODULO_LOG, ENTIDADE_LOG, venda.getId(),
                "Venda n. " + venda.getNumero() + " cancelada: " + motivo.trim());
        return detalhar(venda);
    }

    // ------------------------------------------------------------------ apoio

    private Venda obter(UsuarioLogado quem, Long id) {
        return vendaRepository.findByIdAndEmpresaId(id, quem.empresaId())
                .orElseThrow(() -> erro(HttpStatus.NOT_FOUND, "Venda nao encontrada"));
    }

    private Map<Long, List<KitItem>> carregarKits(Map<Long, Produto> produtos) {
        List<Long> kitIds = produtos.values().stream().filter(Produto::isKit).map(Produto::getId).toList();
        Map<Long, List<KitItem>> kits = new HashMap<>();
        if (!kitIds.isEmpty()) {
            for (KitItem ki : kitItemRepository.findByKitIdIn(kitIds)) {
                kits.computeIfAbsent(ki.getKitId(), k -> new ArrayList<>()).add(ki);
            }
        }
        return kits;
    }

    /** Custo de uma unidade: o do cadastro; no kit, a soma dos itens. */
    private BigDecimal custoUnitario(Produto p, Map<Long, Produto> produtos, Map<Long, List<KitItem>> kits) {
        if (!p.isKit()) {
            return p.getValorCusto();
        }
        BigDecimal total = BigDecimal.ZERO;
        for (KitItem ki : kits.getOrDefault(p.getId(), List.of())) {
            Produto item = produtos.get(ki.getItemId());
            if (item != null) {
                total = total.add(item.getValorCusto().multiply(ki.getQuantidade()));
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    /** tipo: VALOR (R$) ou PERCENTUAL. Nunca passa do valor-base. */
    private BigDecimal calcularDesconto(String tipo, BigDecimal valor, BigDecimal base, String rotulo) {
        if (valor == null || valor.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        String t = tipo == null || tipo.isBlank() ? "VALOR" : tipo.trim().toUpperCase(Locale.ROOT);
        BigDecimal desconto;
        if ("PERCENTUAL".equals(t)) {
            if (valor.compareTo(CEM) > 0) {
                throw erro(HttpStatus.BAD_REQUEST, "O desconto " + rotulo + " nao pode passar de 100%");
            }
            desconto = base.multiply(valor).divide(CEM, 2, RoundingMode.HALF_UP);
        } else if ("VALOR".equals(t)) {
            desconto = valor.setScale(2, RoundingMode.HALF_UP);
        } else {
            throw erro(HttpStatus.BAD_REQUEST, "Tipo de desconto invalido (use VALOR ou PERCENTUAL)");
        }
        if (desconto.compareTo(base) > 0) {
            throw erro(HttpStatus.BAD_REQUEST, "O desconto " + rotulo + " e maior que o valor");
        }
        return desconto;
    }

    private void registrarMovimento(UsuarioLogado quem, Produto p, String tipo, BigDecimal qtd,
                                    BigDecimal anterior, BigDecimal posterior, String motivo, String obs) {
        MovimentacaoEstoque m = new MovimentacaoEstoque();
        m.setEmpresaId(quem.empresaId());
        m.setProdutoId(p.getId());
        m.setTipo(tipo);
        m.setQuantidade(qtd);
        m.setQuantidadeAnterior(anterior);
        m.setQuantidadePosterior(posterior);
        m.setMotivo(motivo);
        m.setObservacao(obs);
        m.setUsuarioId(quem.id());
        m.setCriadoEm(LocalDateTime.now(ZoneOffset.UTC));
        movimentacaoRepository.save(m);
    }

    private VendaDto detalhar(Venda v) {
        Set<Long> idsUsuarios = new LinkedHashSet<>();
        idsUsuarios.add(v.getUsuarioId());
        idsUsuarios.add(v.getCanceladaPor());
        Map<Long, String> usuarios = nomesUsuarios(idsUsuarios);
        Map<Long, String> clientes = nomesClientes(java.util.Arrays.asList(v.getClienteId()));
        List<VendaItemDto> itens = itemRepository.findByVendaIdOrderByIdAsc(v.getId()).stream()
                .map(i -> new VendaItemDto(i.getProdutoId(), i.getTipo(), i.getCodigo(), i.getNome(), i.getUnidade(),
                        i.getQuantidade(), i.getPrecoTabela(), i.getPrecoUnitario(), i.getDesconto(), i.getTotal()))
                .toList();
        List<VendaPagamentoDto> pagamentos = pagamentoRepository.findByVendaIdOrderByIdAsc(v.getId()).stream()
                .map(p -> new VendaPagamentoDto(p.getForma(), p.getValor(), p.isAReceber()))
                .toList();
        return new VendaDto(v.getId(), v.getNumero(), v.getStatus(), v.getCriadoEm(), v.getClienteId(),
                nome(clientes, v.getClienteId()), nome(usuarios, v.getUsuarioId()), v.getSubtotal(), v.getDesconto(),
                v.getTotal(), v.getTroco(), v.getObservacao(), itens, pagamentos, v.getCanceladaEm(),
                nome(usuarios, v.getCanceladaPor()), v.getMotivoCancelamento());
    }

    private Map<Long, String> nomesClientes(java.util.Collection<Long> ids) {
        Set<Long> limpos = ids.stream().filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> nomes = new HashMap<>();
        if (!limpos.isEmpty()) {
            for (Cliente c : clienteRepository.findAllById(limpos)) {
                nomes.put(c.getId(), c.getNome());
            }
        }
        return nomes;
    }

    private Map<Long, String> nomesUsuarios(java.util.Collection<Long> ids) {
        Set<Long> limpos = ids.stream().filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> nomes = new HashMap<>();
        if (!limpos.isEmpty()) {
            for (Usuario u : usuarioRepository.findAllById(limpos)) {
                nomes.put(u.getId(), u.getNome());
            }
        }
        return nomes;
    }

    private static String nome(Map<Long, String> nomes, Long id) {
        return id == null ? null : nomes.get(id);
    }

    private LocalDateTime emUtc(LocalDate dia) {
        return dia.atStartOfDay(fuso).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private static String texto(String t) {
        if (t == null) {
            return null;
        }
        String s = t.trim();
        return s.isEmpty() ? null : s;
    }

    private ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
