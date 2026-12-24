package br.com.artevidros.business.propostas;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Grava e lê os arquivos (PDFs de proposta, fotos do 3D) na pasta configurada (HU-13, FR-009). Caminhos sempre relativos
 * a essa pasta. Desde a HU-32 os arquivos ficam cifrados em repouso: cabeçalho {@code AVC1} e o conteúdo cifrado com
 * {@link CifradorCampo}. A leitura aceita o formato antigo (em claro) até a migração terminar.
 */
@Component
public class ArmazenamentoArquivos {
    private static final byte[] CABECALHO = {'A', 'V', 'C', '1'};

    /** Contagem de arquivos para a situação da migração: nunca traz nome nem conteúdo. */
    public record Situacao(int total, int emClaro, int comOutraChave) {}

    private final Path base;
    private final CifradorCampo cifrador;

    public ArmazenamentoArquivos(@Value("${arte-vidros.arquivos.diretorio}") String diretorio, CifradorCampo cifrador) {
        this.base = Path.of(diretorio).toAbsolutePath().normalize();
        this.cifrador = cifrador;
    }

    /** Grava por inteiro (arquivo temporário e troca atômica), criando as pastas. */
    public void gravar(String caminho, byte[] bytes) throws IOException {
        Path destino = resolver(caminho);
        Files.createDirectories(destino.getParent());
        Path temporario = Files.createTempFile(destino.getParent(), "gravando-", ".tmp");
        try {
            Files.write(temporario, proteger(bytes));
            Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    /** Vazio quando o arquivo não existe. */
    public Optional<byte[]> ler(String caminho) throws IOException {
        Path origem = resolver(caminho);
        return Files.isRegularFile(origem) ? Optional.of(abrir(Files.readAllBytes(origem))) : Optional.empty();
    }

    private byte[] proteger(byte[] conteudo) {
        byte[] cifrado = cifrador.cifrarBytes(conteudo);
        byte[] saida = Arrays.copyOf(CABECALHO, CABECALHO.length + cifrado.length);
        System.arraycopy(cifrado, 0, saida, CABECALHO.length, cifrado.length);
        return saida;
    }

    private static boolean cifrado(byte[] bytes) {
        return bytes.length > CABECALHO.length && Arrays.equals(bytes, 0, CABECALHO.length, CABECALHO, 0, CABECALHO.length);
    }

    private byte[] abrir(byte[] bytes) {
        return cifrado(bytes) ? cifrador.decifrarBytes(Arrays.copyOfRange(bytes, CABECALHO.length, bytes.length)) : bytes;
    }

    /** Conta os arquivos em claro e os cifrados com chave diferente da atual. */
    public Situacao situacao() throws IOException {
        if (!Files.isDirectory(base)) {
            return new Situacao(0, 0, 0);
        }
        int total = 0;
        int claro = 0;
        int outra = 0;
        try (Stream<Path> arquivos = Files.walk(base)) {
            for (Path p : (Iterable<Path>) arquivos.filter(Files::isRegularFile).filter(a -> !nomeTemporario(a))::iterator) {
                byte[] bytes = Files.readAllBytes(p);
                total++;
                if (!cifrado(bytes)) {
                    claro++;
                } else if (!cifrador.idChave().equals(java.util.HexFormat.of().formatHex(bytes, CABECALHO.length,
                        CABECALHO.length + 4))) {
                    outra++;
                }
            }
        }
        return new Situacao(total, claro, outra);
    }

    /** Cifra os arquivos em claro e regrava com a chave atual os de outra chave; idempotente. Devolve quantos mudaram. */
    public int migrar() throws IOException {
        int mudados = 0;
        if (!Files.isDirectory(base)) {
            return 0;
        }
        try (Stream<Path> arquivos = Files.walk(base)) {
            for (Path p : (Iterable<Path>) arquivos.filter(Files::isRegularFile).filter(a -> !nomeTemporario(a))::iterator) {
                byte[] bytes = Files.readAllBytes(p);
                boolean atual = cifrado(bytes) && cifrador.idChave().equals(
                        java.util.HexFormat.of().formatHex(bytes, CABECALHO.length, CABECALHO.length + 4));
                if (!atual) {
                    gravar(base.relativize(p).toString().replace('\\', '/'), abrir(bytes));
                    mudados++;
                }
            }
        }
        return mudados;
    }

    private static boolean nomeTemporario(Path p) {
        String nome = p.getFileName().toString();
        return nome.startsWith("gravando-") && nome.endsWith(".tmp");
    }

    public boolean existe(String caminho) {
        return Files.isRegularFile(resolver(caminho));
    }

    /** Apaga o arquivo; sem erro se ele já não existe. */
    public void excluir(String caminho) throws IOException {
        Files.deleteIfExists(resolver(caminho));
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Path resolver(String caminho) {
        Path resolvido = base.resolve(caminho).normalize();
        if (!resolvido.startsWith(base)) {
            throw new IllegalArgumentException("Caminho fora da pasta de arquivos.");
        }
        return resolvido;
    }
}
