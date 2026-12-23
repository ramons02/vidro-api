package br.com.artevidros.core.repositories;

import br.com.artevidros.core.domains.BaseModel;

public interface IGenericRepository<T extends BaseModel> extends Repository<T> {}
