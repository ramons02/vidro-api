package br.com.artevidros.core.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class BaseDTO {
    private Long id;
    private boolean ativo;
}
