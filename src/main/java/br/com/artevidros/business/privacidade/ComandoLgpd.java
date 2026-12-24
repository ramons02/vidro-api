package br.com.artevidros.business.privacidade;

import java.io.PrintStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Comandos de linha da HU-32: {@code --arte-vidros.lgpd.comando=preencher|verificar|regravar}. Imprime só contagens e
 * sai com código 0 apenas se não houver divergência. A API não sobe como servidor nesse modo
 * ({@code --spring.main.web-application-type=none}); o roteiro está em {@code vidro-infra/producao/lgpd.sh}.
 *
 * <p>Só para bancos legados, que ainda têm dado pessoal em claro. A produção nasce com banco vazio e a versão final
 * (contração {@code V34_6} aplicada pelo Flyway) nunca grava o claro, então nela não há o que preencher. Em banco legado,
 * {@code preencher} e {@code verificar} rodam com a versão anterior à final, porque a {@code V34_6} se recusa a rodar com
 * dado em claro fora da fase VERIFICADO. {@code regravar} (troca de chave) segue valendo em qualquer banco.
 */
@Component
@Order(10)
@ConditionalOnExpression("!'${arte-vidros.lgpd.comando:}'.isEmpty()")
public class ComandoLgpd implements ApplicationRunner, ExitCodeGenerator {
    private final ProtecaoDados protecao;
    private final ApplicationContext contexto;
    private final String comando;
    private final boolean sair;
    private int codigo;

    public ComandoLgpd(ProtecaoDados protecao, ApplicationContext contexto,
            @Value("${arte-vidros.lgpd.comando:}") String comando, @Value("${arte-vidros.lgpd.sair:true}") boolean sair) {
        this.protecao = protecao;
        this.contexto = contexto;
        this.comando = comando.trim();
        this.sair = sair;
    }

    @Override
    public void run(ApplicationArguments args) {
        codigo = executar(comando, System.out);
        if (sair) {
            System.exit(SpringApplication.exit(contexto, this));
        }
    }

    /** Executa o comando e devolve o código de saída: 0 sem divergência, 1 com divergência, 2 comando inválido ou falha. */
    public int executar(String nome, PrintStream saida) {
        try {
            ProtecaoDados.Relatorio r = switch (nome) {
                case "preencher" -> protecao.preencher();
                case "verificar" -> protecao.verificar();
                case "regravar" -> protecao.regravar();
                default -> null;
            };
            if (r == null) {
                saida.println("Comando desconhecido. Use preencher, verificar ou regravar.");
                return 2;
            }
            saida.println(r.texto());
            return r.semDivergencia() ? 0 : 1;
        } catch (RuntimeException e) {
            saida.println("Falha: " + e.getMessage());
            return 2;
        }
    }

    @Override
    public int getExitCode() {
        return codigo;
    }
}
