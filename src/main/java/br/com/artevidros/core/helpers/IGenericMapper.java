package br.com.artevidros.core.helpers;

import br.com.artevidros.core.domains.BaseModel;
import br.com.artevidros.core.dtos.BaseDTO;

public interface IGenericMapper<T extends BaseModel, D extends BaseDTO> {
    D toDto(T model);

    T toEntity(D dto);
}
