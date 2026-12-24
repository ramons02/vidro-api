package br.com.artevidros.business.listacompras.fonte;

import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Ferragens e acessórios com quantidade nos itens do orçamento. Os itens atuais (HU-11 e HU-12) são só de vidro e de
 * esquadria, sem ferragem nem acessório; por isso nada entra na lista por esta fonte. Quando os itens passarem a
 * guardá-los, só esta classe muda.
 */
@Component
public class ItensMaterialAdaptador implements ItensMaterialConsulta {

    @Override
    public List<NecessidadeMaterial> ferragensEAcessorios(long orcamentoId) {
        return List.of();
    }
}
