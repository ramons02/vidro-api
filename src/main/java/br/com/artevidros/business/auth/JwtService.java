package br.com.artevidros.business.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Emite e valida o token de acesso (JWT HS256, curta duração). */
@Service
public class JwtService {
    public static final String ESCOPO_TROCA_SENHA = "TROCA_SENHA";

    public record Token(String valor, Instant expiraEm) {}

    public record Dados(long usuarioId, String perfil, String escopo) {}

    private final byte[] segredo;
    private final long acessoMinutos;
    private final Clock clock;

    public JwtService(AuthProperties props, Clock clock) {
        this.segredo = props.segredo.getBytes(StandardCharsets.UTF_8);
        this.acessoMinutos = props.acessoMinutos;
        this.clock = clock;
    }

    public Token emitir(long usuarioId, String perfil, boolean senhaProvisoria) {
        try {
            Instant agora = clock.instant();
            Instant expira = agora.plusSeconds(acessoMinutos * 60);
            JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                    .subject(String.valueOf(usuarioId))
                    .claim("perfil", perfil)
                    .jwtID(UUID.randomUUID().toString())
                    .issueTime(Date.from(agora))
                    .expirationTime(Date.from(expira));
            if (senhaProvisoria) {
                claims.claim("escopo", ESCOPO_TROCA_SENHA);
            }
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims.build());
            jwt.sign(new MACSigner(segredo));
            return new Token(jwt.serialize(), expira);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao emitir o token de acesso", e);
        }
    }

    /** Devolve os dados do token ou vazio se for inválido, adulterado ou expirado. */
    public Optional<Dados> validar(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(new MACVerifier(segredo))) {
                return Optional.empty();
            }
            JWTClaimsSet c = jwt.getJWTClaimsSet();
            Date exp = c.getExpirationTime();
            if (exp == null || !exp.toInstant().isAfter(clock.instant())) {
                return Optional.empty();
            }
            return Optional.of(new Dados(Long.parseLong(c.getSubject()), c.getStringClaim("perfil"),
                    c.getStringClaim("escopo")));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
