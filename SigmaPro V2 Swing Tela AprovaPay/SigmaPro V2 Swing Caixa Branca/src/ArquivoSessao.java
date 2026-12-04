import java.io.*;
import java.nio.file.*;
import java.util.Optional;

/** Persistência local de dados fictícios da demonstração. */
public final class ArquivoSessao {
    private final Path arquivo;
    public ArquivoSessao(Path arquivo) { this.arquivo = arquivo.toAbsolutePath(); }
    public Optional<ContaBancaria> carregar() throws IOException {
        if (!Files.exists(arquivo)) return Optional.empty();
        try (var in = new ObjectInputStream(Files.newInputStream(arquivo))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                "maxdepth=30;maxrefs=10000;maxbytes=2000000;java.base/*;Usuario;ContaBancaria;Transacao;RegistroDecisao;RegistroDecisao$Tipo;StatusTransacao;!*"));
            Object valor = in.readObject();
            if (!(valor instanceof ContaBancaria conta)) throw new IOException("Arquivo de sessão incompatível.");
            return Optional.of(conta);
        } catch (ClassNotFoundException | RuntimeException e) { throw new IOException("Não foi possível carregar a sessão.", e); }
    }
    public void salvar(ContaBancaria conta) throws IOException {
        Files.createDirectories(arquivo.getParent());
        Path temporario = Files.createTempFile(arquivo.getParent(), "sessao-", ".tmp");
        try {
            try (var out = new ObjectOutputStream(Files.newOutputStream(temporario))) { out.writeObject(conta); }
            try { Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporario); }
    }
}
