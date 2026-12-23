package br.com.artevidros.core.domains;

import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class BaseModel {
    private Long id;
    private OffsetDateTime dataHoraCriacao;
    private boolean ativo = true;
}
