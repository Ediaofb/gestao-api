package br.com.lydero.gestao_api.plataforma;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Marca um usuario como super administrador da plataforma. */
@Entity
@Table(name = "plataforma_admin")
@Getter
@Setter
@NoArgsConstructor
public class PlataformaAdmin {

    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;
}
