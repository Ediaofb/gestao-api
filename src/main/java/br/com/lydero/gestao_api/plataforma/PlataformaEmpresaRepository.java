package br.com.lydero.gestao_api.plataforma;

import br.com.lydero.gestao_api.empresa.Empresa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Consultas de empresas que atravessam todos os clientes: so o painel da plataforma usa. */
public interface PlataformaEmpresaRepository extends JpaRepository<Empresa, Long> {

    List<Empresa> findAllByOrderByRazaoSocialAsc();

    boolean existsByDocumento(String documento);

    boolean existsByDocumentoAndIdNot(String documento, Long id);
}
