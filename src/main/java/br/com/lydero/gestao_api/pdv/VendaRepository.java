package br.com.lydero.gestao_api.pdv;

import br.com.lydero.gestao_api.empresa.Empresa;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    Optional<Venda> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Venda> findByEmpresaIdAndCriadoEmGreaterThanEqualAndCriadoEmLessThanOrderByIdDesc(
            Long empresaId, LocalDateTime inicio, LocalDateTime fim);

    /** (SQL simples: o JPA gera 'for update of <apelido>', que o TiDB nao aceita.) Trava a linha da empresa: as vendas da mesma empresa passam uma por vez (numeracao sem repeticao). */
    @Query(value = "SELECT * FROM empresa WHERE id = :empresaId FOR UPDATE", nativeQuery = true)
    Optional<Empresa> travarEmpresa(@Param("empresaId") Long empresaId);

    @Query("select coalesce(max(v.numero), 0) from Venda v where v.empresaId = :empresaId")
    long ultimoNumero(@Param("empresaId") Long empresaId);

    /** Trava a venda ate o fim da transacao (evita cancelar duas vezes ao mesmo tempo). */
    @Query(value = "SELECT * FROM venda WHERE id = :id AND empresa_id = :empresaId FOR UPDATE", nativeQuery = true)
    Optional<Venda> buscarParaAtualizar(@Param("id") Long id, @Param("empresaId") Long empresaId);
}
