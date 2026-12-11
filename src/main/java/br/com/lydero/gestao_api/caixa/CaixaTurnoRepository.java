package br.com.lydero.gestao_api.caixa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CaixaTurnoRepository extends JpaRepository<CaixaTurno, Long> {

    Optional<CaixaTurno> findByIdAndEmpresaId(Long id, Long empresaId);

    Optional<CaixaTurno> findFirstByEmpresaIdAndUsuarioIdAndStatus(Long empresaId, Long usuarioId, String status);

    List<CaixaTurno> findTop100ByEmpresaIdOrderByIdDesc(Long empresaId);

    List<CaixaTurno> findTop100ByEmpresaIdAndUsuarioIdOrderByIdDesc(Long empresaId, Long usuarioId);

    /** Trava o turno ate o fim da transacao (SQL simples: o TiDB nao aceita o 'for update of' do JPA). */
    @Query(value = "SELECT * FROM caixa_turno WHERE id = :id AND empresa_id = :empresaId FOR UPDATE", nativeQuery = true)
    Optional<CaixaTurno> buscarParaAtualizar(@Param("id") Long id, @Param("empresaId") Long empresaId);

    /** Trava a linha do usuario: duas aberturas ao mesmo tempo para o mesmo operador passam uma por vez. */
    @Query(value = "SELECT id FROM usuario WHERE id = :usuarioId FOR UPDATE", nativeQuery = true)
    Optional<Long> travarUsuario(@Param("usuarioId") Long usuarioId);
}
