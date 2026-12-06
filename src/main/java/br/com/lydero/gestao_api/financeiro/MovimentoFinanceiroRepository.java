package br.com.lydero.gestao_api.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovimentoFinanceiroRepository extends JpaRepository<MovimentoFinanceiro, Long> {

    Optional<MovimentoFinanceiro> findByIdAndEmpresaId(Long id, Long empresaId);

    List<MovimentoFinanceiro> findByLancamentoIdAndEmpresaIdOrderByIdAsc(Long lancamentoId, Long empresaId);

    List<MovimentoFinanceiro> findByVendaIdAndEmpresaIdAndEstornadoFalse(Long vendaId, Long empresaId);

    @Query("select m from MovimentoFinanceiro m where m.empresaId = :empresaId and m.data >= :de and m.data <= :ate "
            + "order by m.data desc, m.id desc")
    List<MovimentoFinanceiro> doPeriodo(@Param("empresaId") Long empresaId, @Param("de") LocalDate de,
                                        @Param("ate") LocalDate ate);

    /** Linhas {contaId, tipo, soma} de tudo que nao foi estornado. */
    @Query("select m.contaId, m.tipo, sum(m.valor) from MovimentoFinanceiro m "
            + "where m.empresaId = :empresaId and m.estornado = false group by m.contaId, m.tipo")
    List<Object[]> somasPorConta(@Param("empresaId") Long empresaId);

    /** Total baixado em lancamentos (recebimentos = ENTRADA, pagamentos = SAIDA) no periodo. */
    @Query("select coalesce(sum(m.valor), 0) from MovimentoFinanceiro m where m.empresaId = :empresaId "
            + "and m.tipo = :tipo and m.estornado = false and m.lancamentoId is not null "
            + "and m.data >= :de and m.data <= :ate")
    BigDecimal somaBaixas(@Param("empresaId") Long empresaId, @Param("tipo") String tipo,
                          @Param("de") LocalDate de, @Param("ate") LocalDate ate);
}
