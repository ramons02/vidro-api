package br.com.artevidros.privacidade;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.clientes.ClienteRepositoryImpl;
import br.com.artevidros.business.privacidade.ProtecaoDados;
import br.com.artevidros.business.usuarios.UsuarioRepositoryImpl;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-32 (FR-010, SC-004): troca de chave com login e busca funcionando antes, durante e depois; nada fica com a chave antiga. */
class TrocaChaveTest extends BancoLgpdBase {

    @Test
    void loginEBuscaFuncionamAntesDuranteEDepoisDaTroca() throws Exception {
        semearEmClaro();
        semearArquivos();
        protecao(CHAVE_A, "").preencher();
        String idA = cifrador(CHAVE_A, "").idChave();

        // antes: só a chave A
        CifradorCampo antes = cifrador(CHAVE_A, "");
        assertThat(new UsuarioRepositoryImpl(jdbc, antes).buscarPorEmail("sentinela.usuario@exemplo.com")).isPresent();

        // durante: chave B atual e A anterior, valores ainda gravados com A
        CifradorCampo durante = cifrador(CHAVE_B, CHAVE_A);
        assertThat(new UsuarioRepositoryImpl(jdbc, durante).buscarPorEmail("sentinela.usuario@exemplo.com")).isPresent();
        assertThat(new ClienteRepositoryImpl(jdbc, durante).buscar(null,
                durante.indices("cliente.telefone", "31911110001"), List.of(), List.of(), false)).hasSize(1);
        assertThat(protecao(CHAVE_B, CHAVE_A).situacao().valoresPorChave()).containsOnlyKeys(idA);

        ProtecaoDados.Relatorio regravar = protecao(CHAVE_B, CHAVE_A).regravar();
        assertThat(regravar.semDivergencia()).as(regravar.texto()).isTrue();
        assertThat(regravar.linhas().stream().mapToLong(ProtecaoDados.Linha::alterados).sum()).isPositive();

        // depois: só a chave B
        CifradorCampo depois = cifrador(CHAVE_B, "");
        assertThat(new UsuarioRepositoryImpl(jdbc, depois).buscarPorEmail("sentinela.usuario@exemplo.com")).isPresent();
        assertThat(new ClienteRepositoryImpl(jdbc, depois).buscar("sentinela",
                depois.indices("cliente.telefone", "31911110001"), List.of(), List.of(), false)).hasSize(1);
        assertThat(protecao(CHAVE_B, "").verificar().semDivergencia()).isTrue();
        assertThat(protecao(CHAVE_B, "").situacao().valoresPorChave()).containsOnlyKeys(depois.idChave());
        for (String arquivo : List.of("propostas/1.pdf", "propostas/foto.jpg")) {
            byte[] bytes = Files.readAllBytes(pastaArquivos.resolve(arquivo));
            assertThat(new String(bytes, StandardCharsets.ISO_8859_1)).startsWith("AVC1");
        }
        assertThat(new br.com.artevidros.business.propostas.ArmazenamentoArquivos(pastaArquivos.toString(), depois)
                .ler("propostas/1.pdf")).isPresent();
    }

    @Test
    void nenhumValorUsaAChaveAntigaDepoisDaRegravacao() throws Exception {
        semearEmClaro();
        semearArquivos();
        protecao(CHAVE_A, "").preencher();
        protecao(CHAVE_B, CHAVE_A).regravar();
        String idA = cifrador(CHAVE_A, "").idChave();
        List<String> colunas = jdbc.queryForList("SELECT table_name || '.' || column_name FROM information_schema.columns"
                + " WHERE table_schema = 'public' AND (column_name LIKE '%\\_cif' ESCAPE '\\' OR (table_name ="
                + " 'clientes' AND column_name IN ('documento','numero','bairro','cep')) OR table_name = 'dados_vidracaria'"
                + " AND data_type = 'text')", String.class);
        assertThat(colunas).isNotEmpty();
        for (String tc : colunas) {
            String[] partes = tc.split("\\.");
            Long antigos = jdbc.queryForObject("SELECT count(*) FROM " + partes[0] + " WHERE " + partes[1] + " LIKE ?",
                    Long.class, "k" + idA + ":%");
            assertThat(antigos).as(tc).isZero();
        }
    }

    @Test
    void regravarEIdempotenteERetomavel() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        ProtecaoDados p = protecao(CHAVE_B, CHAVE_A);
        p.regravar();
        ProtecaoDados.Relatorio segunda = p.regravar();
        assertThat(segunda.linhas()).allSatisfy(l -> assertThat(l.alterados()).isZero());
        // interrupção no meio: um valor voltou à chave antiga
        jdbc.update("UPDATE fornecedores SET telefone_cif = ?", cifrador(CHAVE_A, "").cifrar("3133334444"));
        ProtecaoDados.Relatorio retomada = p.regravar();
        assertThat(retomada.linhas().stream().mapToLong(ProtecaoDados.Linha::alterados).sum()).isEqualTo(1);
        assertThat(retomada.semDivergencia()).isTrue();
    }

    @Test
    void relatorioDaTrocaTemSoContagens() {
        semearEmClaro();
        protecao(CHAVE_A, "").preencher();
        String texto = protecao(CHAVE_B, CHAVE_A).regravar().texto();
        for (String s : SENTINELAS) {
            assertThat(texto).doesNotContain(s);
        }
    }
}
