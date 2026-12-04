import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class RegistroDecisao implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public enum Tipo { APROVACAO, REJEICAO, NOVA_ANALISE }
    private final Tipo tipo;
    private final String nomeUsuario;
    private final String cpfUsuario;
    private Usuario avaliador;
    private boolean aprovada;
    private String justificativa;
    private LocalDateTime dataHora;

    public RegistroDecisao(Usuario avaliador, boolean aprovada, String justificativa) {
        this(avaliador, aprovada ? Tipo.APROVACAO : Tipo.REJEICAO, justificativa);
    }

    public RegistroDecisao(Usuario avaliador, Tipo tipo, String justificativa) {
        this.tipo = tipo;
        this.nomeUsuario = avaliador.getNome();
        this.cpfUsuario = avaliador.getCpf();
        this.avaliador = avaliador;
        this.aprovada = tipo == Tipo.APROVACAO;
        this.justificativa = (justificativa == null || justificativa.isBlank()) ? "Sem justificativa" : justificativa;
        this.dataHora = LocalDateTime.now();
    }

    public Tipo getTipo() { return tipo; }
    public String getCpfUsuario() { return cpfUsuario; }
    public Usuario getAvaliador() { return avaliador; }
    public boolean isAprovada() { return aprovada; }
    public String getJustificativa() { return justificativa; }
    public LocalDateTime getDataHora() { return dataHora; }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        String acao = tipo == Tipo.NOVA_ANALISE ? "NOVA ANALISE" : aprovada ? "APROVADA" : "REJEITADA";
        return String.format("[%s] %s por %s (CPF: %s) | Justificativa: \"%s\"",
                dataHora.format(fmt),
                acao,
                nomeUsuario,
                cpfUsuario,
                justificativa);
    }
}