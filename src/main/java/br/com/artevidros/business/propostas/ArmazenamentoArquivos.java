package br.com.artevidros.business.propostas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Grava e lê os PDFs na pasta configurada (HU-13, FR-009). Caminhos sempre relativos a essa pasta. */
@Component
public class ArmazenamentoArquivos {
    private final Path base;

    public ArmazenamentoArquivos(@Value("${arte-vidros.arquivos.diretorio}") String diretorio) {
        this.base = Path.of(diretorio).toAbsolutePath().normalize();
    }

    /** Grava por inteiro (arquivo temporário e troca atômica), criando as pastas. */
    public void gravar(String caminho, byte[] bytes) throws IOException {
        Path destino = resolver(caminho);
        Files.createDirectories(destino.getParent());
        Path temporario = Files.createTempFile(destino.getParent(), "gravando-", ".tmp");
        try {
            Files.write(temporario, bytes);
            Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    /** Vazio quando o arquivo não existe. */
    public Optional<byte[]> ler(String caminho) throws IOException {
        Path origem = resolver(caminho);
        return Files.isRegularFile(origem) ? Optional.of(Files.readAllBytes(origem)) : Optional.empty();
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
