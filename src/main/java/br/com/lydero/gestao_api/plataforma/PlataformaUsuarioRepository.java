package br.com.lydero.gestao_api.plataforma;

import br.com.lydero.gestao_api.usuario.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlataformaUsuarioRepository extends JpaRepository<Usuario, Long> {

    List<Usuario> findByEmpresaIdOrderByNomeAsc(Long empresaId);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);

    boolean existsByEmailIgnoreCase(String email);
}
