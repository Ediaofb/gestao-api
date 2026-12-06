package br.com.lydero.gestao_api.financeiro;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LancamentoRepository extends JpaRepository<Lancamento, Long> {

    Optional<Lancamento> findByIdAndEmpresaId(Long id, Long empresaId);

    /** Todos os lancamentos em aberto de um tipo (qualquer vencimento). */
    @Query("select l from Lancamento l where l.empresaId = :empresaId and l.tipo = :tipo and l.status = 'ABERTO' "
            + "order by l.vencimento asc, l.id asc")
    List<Lancamento> abertos(@Param("empresaId") Long empresaId, @Param("tipo") String tipo);

    /** Todos os em aberto, dos dois tipos (para o caixa). */
    @Query("select l from Lancamento l where l.empresaId = :empresaId and l.status = 'ABERTO'")
    List<Lancamento> abertosDeTodosOsTipos(@Param("empresaId") Long empresaId);

    /** Os ja quitados de um tipo, a partir de uma data de quitacao. */
    @Query("select l from Lancamento l where l.empresaId = :empresaId and l.tipo = :tipo and l.status = 'PAGO' "
            + "and l.quitadoEm >= :desde order by l.quitadoEm desc, l.id desc")
    List<Lancamento> quitadosDesde(@Param("empresaId") Long empresaId, @Param("tipo") String tipo,
                                   @Param("desde") LocalDate desde);

    /** SQL simples (o JPA gera "for update of <apelido>", que o TiDB nao aceita). */
    @Query(value = "SELECT * FROM lancamento WHERE id = :id AND empresa_id = :empresaId FOR UPDATE", nativeQuery = true)
    Optional<Lancamento> buscarParaAtualizar(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query(value = "SELECT * FROM lancamento WHERE venda_id = :vendaId AND empresa_id = :empresaId "
            + "AND status <> 'CANCELADO' FOR UPDATE", nativeQuery = true)
    List<Lancamento> travarPorVenda(@Param("vendaId") Long vendaId, @Param("empresaId") Long empresaId);

    /** Lancamentos de um cliente (para o perfil financeiro, mais adiante). */
    List<Lancamento> findByEmpresaIdAndClienteId(Long empresaId, Long clienteId);
}
