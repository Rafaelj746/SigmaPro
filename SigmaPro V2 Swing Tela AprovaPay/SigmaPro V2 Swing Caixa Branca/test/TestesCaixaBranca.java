import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Casos derivados das condições internas do código. Não inicia Swing nem simula o terminal. */
@TestMethodOrder(MethodOrderer.MethodName.class)
public class TestesCaixaBranca {
    Usuario ana;
    Usuario bruno;
    ContaBancaria conta;
    @TempDir Path pasta;

    static Usuario usuario(String nome, String cpf) {
        return new Usuario(nome, cpf, LocalDate.of(1990, 1, 1), "senha123");
    }
    @BeforeEach void preparar() {
        ana = usuario("Ana", "111.222.333-44");
        bruno = usuario("Bruno", "555.666.777-88");
        conta = new ContaBancaria(usuario("Cliente", "123.456.789-00"), new BigDecimal("50000.00"));
    }
    Transacao saque(String v) { return conta.solicitarSaque(new BigDecimal(v)); }

    // CT01
    @Test void ct01CondicaoDeValorNuloNaoPositivoEValido() {
        assertThrows(IllegalArgumentException.class, () -> new Transacao("SAQUE",null,conta,null));
        assertThrows(IllegalArgumentException.class, () -> saque("0.00"));
        assertThrows(IllegalArgumentException.class, () -> saque("-0.01"));
        assertEquals(StatusTransacao.PENDENTE, saque("0.01").getStatus());
    }

    // CT 02  falso exatamente no limite; verdadeiro um centavo acima.
    @Test void ct02RamosFalsoEVerdadeiroDoLimite() {
        Transacao limite = saque("10000.00");limite.aprovar(ana,"Conferido");
        assertEquals(StatusTransacao.EFETIVADA,limite.getStatus(),"RF01: no limite, uma aprovação libera.");
        Transacao acima = saque("10000.01");acima.aprovar(ana,"Primeira");
        assertEquals(StatusTransacao.PENDENTE,acima.getStatus(),"RF02: acima do limite, uma não libera.");
    }

    // CT 03 necessárias: falso após a primeira, verdadeiro após a segunda.
    @Test void ct03ContagemAbaixoEIgualAoNumeroNecessario() {
        Transacao t=saque("15000.00");t.aprovar(ana,"Primeira");
        assertEquals(StatusTransacao.PENDENTE,t.getStatus());
        assertEquals(new BigDecimal("50000.00"),conta.getSaldo());
        t.aprovar(bruno,"Segunda");
        assertEquals(StatusTransacao.EFETIVADA,t.getStatus());
        assertEquals(new BigDecimal("35000.00"),conta.getSaldo());
    }

    // CT 04 — Guards de estado: efetivada e rejeitada desviam antes de registrar uma aprovação.
    @Test void ct04DesviosPorEstadoEfetivadaOuRejeitada() {
        Transacao finalizada=saque("100.00");finalizada.aprovar(ana,"Conferido");
        assertThrows(IllegalStateException.class,()->finalizada.aprovar(bruno,"Repetir"));
        assertThrows(IllegalStateException.class,()->finalizada.rejeitar(bruno,"Tentar"));
        assertEquals(1,finalizada.getHistorico().size());
        Transacao rejeitada=saque("100.00");rejeitada.rejeitar(ana,"Revisar");
        assertThrows(IllegalStateException.class,()->rejeitada.aprovar(bruno,"Tentar"));
        assertEquals(StatusTransacao.REJEITADA,rejeitada.getStatus());
        assertEquals(1,rejeitada.getHistorico().size());
    }

    // CT 05  falso, depois verdadeiro por CPF, inclusive após limpar o ciclo na reabertura.
    @Test void ct05PredicadoDeDuplicidadeNoHistorico() {
        Transacao t=saque("15000.00");t.aprovar(ana,"Primeira");
        assertThrows(IllegalStateException.class,()->t.aprovar(usuario("Ana",ana.getCpf()),"Repetida"));
        t.rejeitar(bruno,"Revisar");t.solicitarNovaAnalise(bruno,"Documentos corrigidos");
        assertThrows(IllegalStateException.class,()->t.aprovar(ana,"Repetida no novo ciclo"));
        t.aprovar(bruno,"Nova primeira");
        assertEquals(StatusTransacao.PENDENTE,t.getStatus());
        assertEquals(4,t.getHistorico().size());
    }

    // CT 06 e Bloqueado: verdadeiro impede a alteração; falso permite o fluxo.
    @Test void ct06RamosDoBloqueioDeUsuario() {
        Transacao t=saque("100.00");ana.setBloqueado(true);
        assertThrows(IllegalStateException.class,()->t.aprovar(ana,"Tentativa"));
        assertTrue(t.getHistorico().isEmpty());
        ana.setBloqueado(false);t.aprovar(ana,"Ativo");
        assertEquals(StatusTransacao.EFETIVADA,t.getStatus());
    }

    // CT07 Reabertura: ator nulo, estado errado, motivo nulo/branco e caminho válido.
    @Test void ct07DesviosENormalizacaoDaReabertura() {
        Transacao t=saque("15000.00");
        assertThrows(IllegalArgumentException.class,()->t.solicitarNovaAnalise(null,"Motivo"));
        assertThrows(IllegalStateException.class,()->t.solicitarNovaAnalise(bruno,"Motivo"));
        t.aprovar(ana,"Primeira");t.rejeitar(bruno,"Revisar");
        assertThrows(IllegalArgumentException.class,()->t.solicitarNovaAnalise(bruno,null));
        assertThrows(IllegalArgumentException.class,()->t.solicitarNovaAnalise(bruno,"   "));
        assertEquals(StatusTransacao.REJEITADA,t.getStatus());
        var primeiro=t.getHistorico().getFirst();
        t.solicitarNovaAnalise(bruno,"  Corrigido  ");
        assertSame(primeiro,t.getHistorico().getFirst());
        assertEquals("Corrigido",t.getHistorico().getLast().getJustificativa());
        assertEquals(StatusTransacao.PENDENTE,t.getStatus());
        t.aprovar(bruno,"Nova primeira");assertEquals(StatusTransacao.PENDENTE,t.getStatus());
        t.aprovar(usuario("Diego","222.333.444-55"),"Nova segunda");
        assertEquals(StatusTransacao.EFETIVADA,t.getStatus());
    }

    // CT10 — Decisões pelo tipo: SAQUE debita, DEPÓSITO credita e TRANSFERÊNCIA faz os dois.
    @Test void ct08CaminhosPorTipoDeOperacao() {
        Transacao saque=saque("100.00");saque.aprovar(ana,"Saque");
        assertEquals(new BigDecimal("49900.00"),conta.getSaldo());
        Transacao deposito=conta.depositar(new BigDecimal("15000.00"));
        assertEquals(StatusTransacao.PENDENTE,deposito.getStatus());
        assertEquals(new BigDecimal("49900.00"),conta.getSaldo());
        deposito.aprovar(ana,"Segunda pessoa");
        assertEquals(new BigDecimal("64900.00"),conta.getSaldo());
        ContaBancaria destino=new ContaBancaria(bruno,new BigDecimal("100.00"));
        Transacao transferencia=conta.solicitarTransferencia(destino,new BigDecimal("2000.00"));
        transferencia.aprovar(ana,"Conferido");
        assertEquals(new BigDecimal("62900.00"),conta.getSaldo());
        assertEquals(new BigDecimal("2100.00"),destino.getSaldo());
    }

    // CT11 — Condição composta do saldo final: só valida débito na aprovação que concluiria a operação.
    @Test void ct09DesvioPorSaldoConsumidoAntesDaEfetivacao() {
        Transacao primeira=saque("40000.00"),segunda=saque("40000.00");
        primeira.aprovar(ana,"Primeira");primeira.aprovar(bruno,"Segunda");
        segunda.aprovar(ana,"Primeira");
        assertThrows(IllegalStateException.class,()->segunda.aprovar(bruno,"Sem saldo"));
        assertEquals(new BigDecimal("10000.00"),conta.getSaldo());
        assertEquals(StatusTransacao.PENDENTE,segunda.getStatus());
        assertEquals(1,segunda.getHistorico().size());
    }

    // CT12 Guardas de ContaBancaria: saldo inicial nulo/negativo e destino/saldo inválidos.
    @Test void ct10CaminhosDasValidacoesDaConta() {
        assertEquals(BigDecimal.ZERO,new ContaBancaria(ana,null).getSaldo());
        assertThrows(IllegalArgumentException.class,()->new ContaBancaria(ana,new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class,()->conta.solicitarSaque(new BigDecimal("50000.01")));
        assertThrows(IllegalArgumentException.class,()->conta.solicitarTransferencia(null,new BigDecimal("1")));
        ContaBancaria destino=new ContaBancaria(bruno,BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class,()->conta.solicitarTransferencia(destino,new BigDecimal("50000.01")));
        assertEquals(StatusTransacao.PENDENTE,conta.solicitarTransferencia(destino,new BigDecimal("1")).getStatus());
    }

    // D13 — Construtor e formatação do registro: motivo ausente e três ramos de ação.
    @Test void ct11RamosDoRegistroEDaProtecaoDoHistorico() {
        RegistroDecisao aprovada=new RegistroDecisao(ana,true,null);
        RegistroDecisao rejeitada=new RegistroDecisao(bruno,false,"   ");
        RegistroDecisao reabertura=new RegistroDecisao(bruno,RegistroDecisao.Tipo.NOVA_ANALISE,"Motivo");
        assertEquals("Sem justificativa",aprovada.getJustificativa());
        assertEquals("Sem justificativa",rejeitada.getJustificativa());
        assertTrue(aprovada.toString().contains("APROVADA"));
        assertTrue(rejeitada.toString().contains("REJEITADA"));
        assertTrue(reabertura.toString().contains("NOVA ANALISE"));
        ana.setNome("Outro Nome");assertTrue(aprovada.toString().contains("por Ana"));
        Transacao t=saque("15000.00");t.aprovar(bruno,"Conferido");
        assertThrows(UnsupportedOperationException.class,()->t.getHistorico().clear());
    }

    // D14 — carregar: arquivo ausente, objeto correto, tipo incompatível e conteúdo inválido.
    @Test void ct12CaminhosDaLeituraDoArquivoLocal() throws Exception {
        Path local=pasta.resolve("conta.bin");ArquivoSessao arquivo=new ArquivoSessao(local);
        assertTrue(arquivo.carregar().isEmpty());
        Transacao t=saque("15000.00");t.aprovar(ana,"Primeira");arquivo.salvar(conta);
        ContaBancaria lida=arquivo.carregar().orElseThrow();
        assertEquals(StatusTransacao.PENDENTE,lida.getExtrato().getFirst().getStatus());
        assertEquals(1,lida.getExtrato().getFirst().getHistorico().size());
        try (ObjectOutputStream out=new ObjectOutputStream(Files.newOutputStream(local))) { out.writeObject("não é uma conta"); }
        assertThrows(java.io.IOException.class,arquivo::carregar);
        Files.writeString(local,"arquivo inválido");
        assertThrows(java.io.IOException.class,arquivo::carregar);
        assertEquals("arquivo inválido",Files.readString(local));
    }
}
