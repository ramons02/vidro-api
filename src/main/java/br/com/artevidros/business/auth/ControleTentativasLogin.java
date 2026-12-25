package br.com.artevidros.business.auth;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.Clock;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Controle das falhas de login, só em memória e com expiração curta (janela fixa). Três contagens: por IP de origem,
 * por par conta mais IP e por conta (todas as origens). O IP e o e-mail nunca são guardados em claro: as chaves são
 * HMAC com a chave do índice cego (LGPD), e nada vai ao banco nem ao log. Reiniciar a API zera as contagens, o que só
 * libera tentativas e nunca bloqueia ninguém.
 *
 * <ul>
 * <li>Par conta mais IP: depois de {@code app.auth.max-tentativas} falhas, essa origem fica sem poder tentar essa conta
 * até a janela vencer; quem entra de outro IP não é afetado.</li>
 * <li>IP: muitas falhas de uma origem (qualquer conta) devolvem 429 com Retry-After.</li>
 * <li>Conta: teto global bem mais alto e atraso progressivo conforme as falhas somam.</li>
 * </ul>
 */
@Component
public class ControleTentativasLogin {
    private static final int LIMITE_ENTRADAS = 100_000;

    private static final class Contador {
        int falhas;
        long expiraEm;
        final Set<String> pares = new HashSet<>();
    }

    private final CifradorCampo cifrador;
    private final Clock clock;
    private final long janelaMs;
    private final int maxPar;
    private final int maxIp;
    private final int maxConta;
    private final long passoMs;
    private final long atrasoMaxMs;
    private final Map<String, Contador> porIp = new ConcurrentHashMap<>();
    private final Map<String, Contador> porPar = new ConcurrentHashMap<>();
    private final Map<String, Contador> porConta = new ConcurrentHashMap<>();
    private long proximaLimpeza;

    public ControleTentativasLogin(CifradorCampo cifrador, Clock clock,
            @Value("${app.auth.max-tentativas}") int maxPar, @Value("${app.auth.bloqueio-minutos}") long janelaMin,
            @Value("${app.auth.max-tentativas-ip:30}") int maxIp,
            @Value("${app.auth.max-tentativas-conta:100}") int maxConta,
            @Value("${app.auth.atraso-passo-ms:250}") long passoMs,
            @Value("${app.auth.atraso-max-ms:3000}") long atrasoMaxMs) {
        this.cifrador = cifrador;
        this.clock = clock;
        this.maxPar = maxPar;
        this.janelaMs = janelaMin * 60_000L;
        this.maxIp = maxIp;
        this.maxConta = maxConta;
        this.passoMs = passoMs;
        this.atrasoMaxMs = atrasoMaxMs;
    }

    private String chaveIp(String ip) {
        return cifrador.indice("login.ip", ip);
    }

    private String chavePar(String email, String ip) {
        return cifrador.indice("login.par", email + "\n" + ip);
    }

    private String chaveConta(String email) {
        return cifrador.indice("login.conta", email);
    }

    private int falhas(Map<String, Contador> mapa, String chave) {
        Contador c = mapa.get(chave);
        if (c == null) {
            return 0;
        }
        synchronized (c) {
            return c.expiraEm > agora() ? c.falhas : 0;
        }
    }

    private long agora() {
        return clock.millis();
    }

    /** Segundos até a origem poder tentar de novo, ou 0 se o IP não está limitado. */
    public long segundosBloqueioIp(String ip) {
        String k = chaveIp(ip);
        if (falhas(porIp, k) < maxIp) {
            return 0;
        }
        Contador c = porIp.get(k);
        if (c == null) {
            return 0;
        }
        return Math.max(1, (c.expiraEm - agora() + 999) / 1000);
    }

    /** Par conta mais IP no limite, ou teto global da conta atingido. */
    public boolean contaBloqueada(String email, String ip) {
        return falhas(porPar, chavePar(email, ip)) >= maxPar || falhas(porConta, chaveConta(email)) >= maxConta;
    }

    /** Atraso progressivo (em ms) conforme as falhas da conta em todas as origens; até o máximo configurado. */
    public long atrasoMs(String email) {
        int f = falhas(porConta, chaveConta(email));
        return Math.min(atrasoMaxMs, Math.max(0, f - 1) * passoMs);
    }

    public void registrarFalhaIp(String ip) {
        somar(porIp, chaveIp(ip), null);
    }

    public void registrarFalha(String email, String ip) {
        String par = chavePar(email, ip);
        somar(porIp, chaveIp(ip), null);
        somar(porPar, par, null);
        somar(porConta, chaveConta(email), par);
    }

    /**
     * Login correto: zera o par dessa origem e desconta da conta as falhas que ele tinha somado. As falhas de outras
     * origens continuam valendo, então um login legítimo não apaga o que um atacante acumulou.
     */
    public void registrarSucesso(String email, String ip) {
        String par = chavePar(email, ip);
        Contador feitas = porPar.remove(par);
        Contador conta = porConta.get(chaveConta(email));
        if (conta == null) {
            return;
        }
        synchronized (conta) {
            conta.pares.remove(par);
            if (feitas != null) {
                conta.falhas = Math.max(0, conta.falhas - feitas.falhas);
            }
        }
    }

    /** Desbloqueio total da conta (recuperação de senha, reativação): zera a conta e todos os seus pares. */
    public void limparConta(String email) {
        Contador c = porConta.remove(chaveConta(email));
        if (c != null) {
            synchronized (c) {
                c.pares.forEach(porPar::remove);
            }
        }
    }

    /** Uso em testes: esquece tudo. */
    public void limparTudo() {
        porIp.clear();
        porPar.clear();
        porConta.clear();
    }

    private void somar(Map<String, Contador> mapa, String chave, String par) {
        long agora = agora();
        limparVencidos(agora);
        Contador c = mapa.get(chave);
        if (c == null) {
            if (mapa.size() >= LIMITE_ENTRADAS) {
                return;
            }
            c = mapa.computeIfAbsent(chave, k -> new Contador());
        }
        synchronized (c) {
            if (c.expiraEm <= agora) {
                c.falhas = 0;
                c.pares.clear();
                c.expiraEm = agora + janelaMs;
            }
            c.falhas++;
            if (par != null && c.pares.size() < LIMITE_ENTRADAS) {
                c.pares.add(par);
            }
        }
    }

    private synchronized void limparVencidos(long agora) {
        if (agora < proximaLimpeza) {
            return;
        }
        proximaLimpeza = agora + 60_000L;
        for (Map<String, Contador> m : java.util.List.of(porIp, porPar, porConta)) {
            m.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().expiraEm <= agora;
                }
            });
        }
    }
}
