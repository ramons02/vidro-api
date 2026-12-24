package br.com.artevidros.core.seguranca;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Criptografia por campo dos dados pessoais (LGPD, Princípio V). Cifra com AES-256-GCM (autenticado, IV aleatório por
 * valor) e calcula o índice cego (HMAC-SHA-256) usado em busca e unicidade sem expor o valor.
 *
 * <p>A chave vem do ambiente ({@code ARTE_VIDROS_CHAVE_DADOS}), nunca do git. Dela saem, por derivação, uma chave de
 * cifra e outra, independente, para o índice cego. Cada valor cifrado leva o identificador da chave que o gravou
 * ({@code k<id>:<base64>}); para trocar a chave, a antiga vai em {@code ARTE_VIDROS_CHAVE_DADOS_ANTERIOR} e os valores
 * antigos continuam legíveis. Os índices cegos gravados usam a chave atual; as consultas usam {@link #indices} (atual e
 * anterior) até a regravação terminar.
 *
 * <p>Uso nos repositórios: {@link #cifrar(String)} ao gravar, {@link #decifrar(String)} ao ler e
 * {@link #indice(String, String)} para a coluna de índice. Valor nulo passa como nulo.
 */
@Component
public class CifradorCampo {
    private static final int TAMANHO_IV = 12;
    private static final int BITS_TAG = 128;
    private static final int TAMANHO_MINIMO_CHAVE = 32;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final Chave atual;
    private final Map<String, Chave> porId = new LinkedHashMap<>();

    public CifradorCampo(@Value("${arte-vidros.chave-dados:}") String chave,
            @Value("${arte-vidros.chave-dados-anterior:}") String chaveAnterior) {
        this.atual = new Chave(exigir(chave));
        porId.put(atual.id, atual);
        if (chaveAnterior != null && !chaveAnterior.isBlank()) {
            Chave anterior = new Chave(exigir(chaveAnterior));
            porId.put(anterior.id, anterior);
        }
    }

    /** Cifra o valor; nulo continua nulo. */
    public String cifrar(String valor) {
        if (valor == null) {
            return null;
        }
        try {
            byte[] iv = new byte[TAMANHO_IV];
            ALEATORIO.nextBytes(iv);
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
            cifra.init(Cipher.ENCRYPT_MODE, atual.cifra, new GCMParameterSpec(BITS_TAG, iv));
            byte[] cifrado = cifra.doFinal(valor.getBytes(StandardCharsets.UTF_8));
            byte[] saida = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
            return "k" + atual.id + ":" + Base64.getEncoder().encodeToString(saida);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao proteger o dado.");
        }
    }

    /** Decifra um valor gravado por {@link #cifrar(String)}; nulo continua nulo. Valor adulterado gera exceção sem o conteúdo. */
    public String decifrar(String protegido) {
        if (protegido == null) {
            return null;
        }
        try {
            int separador = protegido.indexOf(':');
            Chave chave = separador < 2 ? null : porId.get(protegido.substring(1, separador));
            if (chave == null) {
                throw new IllegalStateException("Dado protegido com chave desconhecida.");
            }
            byte[] bruto = Base64.getDecoder().decode(protegido.substring(separador + 1));
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
            cifra.init(Cipher.DECRYPT_MODE, chave.cifra, new GCMParameterSpec(BITS_TAG, bruto, 0, TAMANHO_IV));
            return new String(cifra.doFinal(bruto, TAMANHO_IV, bruto.length - TAMANHO_IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Falha ao ler o dado protegido.");
        }
    }

    /**
     * Índice cego: HMAC-SHA-256 em hexadecimal (64 caracteres) do valor, separado por {@code contexto} (por exemplo
     * {@code "cliente.documento"}) para o mesmo valor em campos diferentes não coincidir. Nulo continua nulo. Quem chama
     * normaliza o valor antes (por exemplo, só os dígitos do documento).
     */
    public String indice(String contexto, String valor) {
        if (valor == null) {
            return null;
        }
        return indiceCom(atual, contexto, valor);
    }

    private static String indiceCom(Chave chave, String contexto, String valor) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(chave.indice);
            mac.update(contexto.getBytes(StandardCharsets.UTF_8));
            mac.update((byte) 0);
            return HexFormat.of().formatHex(mac.doFinal(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao calcular o índice.");
        }
    }

    /**
     * Índices cegos para consulta: o da chave atual e, se houver, o da anterior (durante a troca de chave, valores ainda
     * não regravados têm o índice da chave antiga). Nulo gera lista vazia.
     */
    public List<String> indices(String contexto, String valor) {
        List<String> saida = new ArrayList<>();
        if (valor == null) {
            return saida;
        }
        for (Chave chave : porId.values()) {
            saida.add(indiceCom(chave, contexto, valor));
        }
        return saida;
    }

    /** Cifra bytes (arquivos): 4 bytes do identificador da chave, IV e texto cifrado com autenticação. */
    public byte[] cifrarBytes(byte[] conteudo) {
        if (conteudo == null) {
            return null;
        }
        try {
            byte[] iv = new byte[TAMANHO_IV];
            ALEATORIO.nextBytes(iv);
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
            cifra.init(Cipher.ENCRYPT_MODE, atual.cifra, new GCMParameterSpec(BITS_TAG, iv));
            byte[] cifrado = cifra.doFinal(conteudo);
            return ByteBuffer.allocate(4 + iv.length + cifrado.length).put(HexFormat.of().parseHex(atual.id)).put(iv)
                    .put(cifrado).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao proteger o dado.");
        }
    }

    /** Decifra bytes gravados por {@link #cifrarBytes(byte[])}; adulteração ou chave desconhecida geram exceção sem o conteúdo. */
    public byte[] decifrarBytes(byte[] protegido) {
        if (protegido == null) {
            return null;
        }
        try {
            if (protegido.length < 4 + TAMANHO_IV + 16) {
                throw new IllegalStateException("Falha ao ler o dado protegido.");
            }
            Chave chave = porId.get(HexFormat.of().formatHex(protegido, 0, 4));
            if (chave == null) {
                throw new IllegalStateException("Dado protegido com chave desconhecida.");
            }
            Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
            cifra.init(Cipher.DECRYPT_MODE, chave.cifra, new GCMParameterSpec(BITS_TAG, protegido, 4, TAMANHO_IV));
            return cifra.doFinal(protegido, 4 + TAMANHO_IV, protegido.length - 4 - TAMANHO_IV);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao ler o dado protegido.");
        }
    }

    /** Identificador (não secreto) da chave atual, para conferir a guarda e a troca. */
    public String idChave() {
        return atual.id;
    }

    /** Identificador da chave que gravou o valor, ou nulo se o texto não tiver o formato protegido. */
    public String idDoValor(String protegido) {
        if (protegido == null || !protegido.startsWith("k")) {
            return null;
        }
        int separador = protegido.indexOf(':');
        return separador < 2 ? null : protegido.substring(1, separador);
    }

    /** Verdadeiro se o valor é nulo ou foi gravado com a chave atual. */
    public boolean usaChaveAtual(String protegido) {
        return protegido == null || atual.id.equals(idDoValor(protegido));
    }

    /** Leitura na transição: o valor cifrado quando existe, senão o claro (reserva até a contração). */
    public String ler(String cifrado, String claro) {
        return cifrado != null ? decifrar(cifrado) : claro;
    }

    private static String exigir(String chave) {
        if (chave == null || chave.length() < TAMANHO_MINIMO_CHAVE) {
            throw new IllegalStateException(
                    "Defina ARTE_VIDROS_CHAVE_DADOS com ao menos 32 caracteres (chave de proteção dos dados pessoais).");
        }
        return chave;
    }

    /** Par de chaves derivadas de um segredo: uma de cifra e outra do índice cego. */
    private static final class Chave {
        final String id;
        final SecretKeySpec cifra;
        final SecretKeySpec indice;

        Chave(String segredo) {
            byte[] base = segredo.getBytes(StandardCharsets.UTF_8);
            this.cifra = new SecretKeySpec(derivar(base, "cifra"), "AES");
            this.indice = new SecretKeySpec(derivar(base, "indice"), "HmacSHA256");
            this.id = HexFormat.of().formatHex(derivar(base, "id"), 0, 4);
        }

        private static byte[] derivar(byte[] base, String rotulo) {
            try {
                Mac mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(base), "HmacSHA256"));
                return mac.doFinal(("arte-vidros|" + rotulo).getBytes(StandardCharsets.UTF_8));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException("Falha ao derivar a chave.");
            }
        }
    }
}
