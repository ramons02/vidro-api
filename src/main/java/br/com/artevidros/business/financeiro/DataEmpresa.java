package br.com.artevidros.business.financeiro;

import java.time.LocalDate;
import java.time.ZoneId;

/** "Hoje" no fuso da empresa (America/Sao_Paulo), usado nas datas e nos vencimentos do financeiro. */
final class DataEmpresa {
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private DataEmpresa() {}

    static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }
}
