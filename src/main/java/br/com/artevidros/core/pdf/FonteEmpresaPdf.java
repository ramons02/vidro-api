package br.com.artevidros.core.pdf;

/** Quem fornece os dados da empresa para o cabeçalho dos PDFs. */
@FunctionalInterface
public interface FonteEmpresaPdf {
    EmpresaPdf empresa();

    /** Só "Arte Vidros", sem contato: para uso sem cadastro da vidraçaria. */
    static FonteEmpresaPdf padrao() {
        return EmpresaPdf::padrao;
    }
}
