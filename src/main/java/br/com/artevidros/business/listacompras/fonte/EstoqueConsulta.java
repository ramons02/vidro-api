package br.com.artevidros.business.listacompras.fonte;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;

/** Saldo atual do estoque (HU-25) por material; só itens ativos, materiais sem item ficam fora do mapa. */
public interface EstoqueConsulta {

    Map<Long, BigDecimal> saldos(Collection<Long> materialIds);
}
