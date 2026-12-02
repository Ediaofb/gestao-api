package br.com.lydero.gestao_api.pdv;

import br.com.lydero.gestao_api.empresa.Empresa;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    Optional<Venda> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Venda> findByEmpresaIdAndCriadoEmGreaterThanEqualAndCriadoEmLessThanOrderByIdDesc(
            Long empresaId, LocalDateTime inicio, LocalDateTime fim);

    /** Trava a linha da empresa: as vendas da mesma empresa passam uma por vez (numeracao sem repeticao). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Empresa e where e.id = :empresaId")
    Optional<Empresa> travarEmpresa(@Param("empresaId") Long empresaId);

    @Query("select coalesce(max(v.numero), 0) from Venda v where v.empresaId = :empresaId")
    long ultimoNumero(@Param("empresaId") Long empresaId);

    /** Trava a venda ate o fim da transacao (evita cancelar duas vezes ao mesmo tempo). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Venda v where v.id = :id and v.empresaId = :empresaId")
    Optional<Venda> buscarParaAtualizar(@Param("id") Long id, @Param("empresaId") Long empresaId);
}
