package br.com.lydero.gestao_api.estoque;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    List<Produto> findByEmpresaIdOrderByNomeAsc(Long empresaId);

    boolean existsByEmpresaIdAndCodigoIgnoreCase(Long empresaId, String codigo);

    boolean existsByEmpresaIdAndCodigoIgnoreCaseAndIdNot(Long empresaId, String codigo, Long id);

    /**
     * Busca o produto travando a linha no banco ate o fim da transacao. Evita que duas baixas
     * feitas ao mesmo tempo (dois usuarios, dois caixas) se atropelem e "percam" uma delas.
     */
    // SQL simples (e nao a trava do JPA): o JPA gera "for update of <apelido>", que o TiDB nao aceita.
    @Query(value = "SELECT * FROM produto WHERE id = :id AND empresa_id = :empresaId FOR UPDATE", nativeQuery = true)
    Optional<Produto> buscarParaAtualizar(@Param("id") Long id, @Param("empresaId") Long empresaId);

    /**
     * Trava a linha e devolve a quantidade ATUAL do banco. Use quando o produto ja foi carregado antes
     * na mesma transacao (o objeto em memoria pode estar desatualizado).
     */
    @Query(value = "SELECT quantidade FROM produto WHERE id = :id AND empresa_id = :empresaId FOR UPDATE",
            nativeQuery = true)
    Optional<java.math.BigDecimal> travarQuantidade(@Param("id") Long id, @Param("empresaId") Long empresaId);

    @Query("select distinct p.categoria from Produto p "
            + "where p.empresaId = :empresaId and p.categoria is not null and p.categoria <> '' "
            + "order by p.categoria")
    List<String> categorias(@Param("empresaId") Long empresaId);
}
