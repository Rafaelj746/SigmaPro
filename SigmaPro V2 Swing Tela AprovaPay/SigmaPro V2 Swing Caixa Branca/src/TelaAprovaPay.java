import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Interface da V2. As regras continuam nas classes de domínio. */
public class TelaAprovaPay extends JFrame {
    private static final Color FUNDO = new Color(200, 230, 255);
    private static final Color AZUL = new Color(60, 105, 180);
    private static final Color TEXTO = new Color(25, 55, 95);
    private final ArquivoSessao arquivo;
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));
    private final JLabel cliente = new JLabel("Nenhuma conta aberta");
    private final JLabel saldo = new JLabel("Saldo: —");
    private final JLabel aviso = new JLabel("Abra uma conta ou use os dados fictícios para a demonstração.");
    private final DefaultTableModel modelo = new DefaultTableModel(
        new Object[]{"Nº", "Operação", "Valor", "Situação", "Decisões"}, 0) {
        @Override public boolean isCellEditable(int linha, int coluna) { return false; }
    };
    private final JTable tabela = new JTable(modelo);
    private final Usuario[] gerentes = {
        usuario("Gerente Ana", "111.222.333-44"),
        usuario("Gerente Carlos", "555.666.777-88"),
        usuario("Gerente Pedro", "999.888.777-66"),
        usuario("Gerente Diego", "222.333.444-55")
    };
    private ContaBancaria conta;

    public TelaAprovaPay() {
        super("SigmaPro V2 — AprovaPay Mini");
        arquivo = new ArquivoSessao(Path.of(System.getProperty("sigmapro.dados", "dados/sessao-swing.bin")));
        gerentes[2].setBloqueado(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { sair(); } });
        setMinimumSize(new Dimension(1100, 720));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);

        JPanel tela = new JPanel(new BorderLayout(28, 22));
        tela.setBackground(FUNDO);
        tela.setBorder(BorderFactory.createEmptyBorder(28, 34, 24, 34));
        JPanel topo = new JPanel(new GridLayout(0, 1, 0, 8));
        topo.setOpaque(false);
        JLabel titulo = new JLabel("SIGMAPRO  |  AprovaPay Mini");
        titulo.setFont(new Font("Arial", Font.BOLD, 36));
        titulo.setForeground(TEXTO);
        cliente.setFont(new Font("Arial", Font.PLAIN, 23));
        saldo.setFont(new Font("Arial", Font.BOLD, 28));
        saldo.setForeground(TEXTO);
        topo.add(titulo);topo.add(cliente);topo.add(saldo);
        tela.add(topo, BorderLayout.NORTH);

        JPanel menu = new JPanel(new GridLayout(0, 1, 0, 13));
        menu.setOpaque(false);
        botao(menu, "Abrir / cadastrar conta", () -> executar(this::abrirConta));
        botao(menu, "Conta de demonstração", () -> executar(this::demonstracao));
        botao(menu, "Depositar", () -> executar(this::depositar));
        botao(menu, "Solicitar saque", () -> executar(this::sacar));
        botao(menu, "Transferir", () -> executar(this::transferir));
        botao(menu, "Painel de aprovações", () -> executar(this::aprovar));
        botao(menu, "Extrato e histórico", () -> executar(this::extrato));
        botao(menu, "Sair", this::sair);
        JPanel menuCentral = new JPanel(new GridBagLayout());
        menuCentral.setOpaque(false);menuCentral.add(menu);
        tela.add(menuCentral, BorderLayout.WEST);

        tabela.setFont(new Font("Arial", Font.PLAIN, 20));
        tabela.setRowHeight(36);
        tabela.getTableHeader().setFont(new Font("Arial", Font.BOLD, 19));
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.getColumnModel().getColumn(0).setMaxWidth(60);
        tabela.setFillsViewportHeight(true);
        tabela.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) executar(TelaAprovaPay.this::historicoSelecionado); }
        });
        JPanel centro = new JPanel(new BorderLayout(0, 14));centro.setOpaque(false);
        JLabel legenda = new JLabel("Transações da conta — clique duas vezes para consultar o histórico");
        legenda.setFont(new Font("Arial", Font.BOLD, 20));
        centro.add(legenda, BorderLayout.NORTH);
        centro.add(new JScrollPane(tabela), BorderLayout.CENTER);
        tela.add(centro, BorderLayout.CENTER);
        aviso.setFont(new Font("Arial", Font.PLAIN, 17));
        tela.add(aviso, BorderLayout.SOUTH);
        setContentPane(tela);
    }

    private static Usuario usuario(String nome, String cpf) {
        return new Usuario(nome, cpf, LocalDate.of(1990, 1, 1), "senha123");
    }
    private void botao(JPanel painel, String texto, Runnable acao) {
        JButton b = new JButton(texto);b.setFont(new Font("Arial", Font.BOLD, 20));
        b.setBackground(AZUL);b.setForeground(Color.WHITE);b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(320, 48));b.addActionListener(e -> acao.run());painel.add(b);
    }
    private void executar(Acao acao) {
        try { acao.executar(); }
        catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Operação não permitida", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Não foi possível concluir a operação.\n" + e.getMessage(), "Atenção", JOptionPane.ERROR_MESSAGE);
        } finally { atualizar(); }
    }
    @FunctionalInterface private interface Acao { void executar() throws Exception; }
    private void exigirConta() {
        if (conta == null) throw new IllegalStateException("Abra ou cadastre uma conta primeiro.");
    }
    private void demonstracao() throws Exception {
        if (conta != null) throw new IllegalStateException("Já existe uma conta aberta. O histórico atual será preservado.");
        if (arquivo.carregar().isPresent()) {
            JOptionPane.showMessageDialog(this, "Existe uma conta salva. Use Abrir / cadastrar conta para carregá-la.");return;
        }
        conta = new ContaBancaria(usuario("Cliente Demo", "123.456.789-00"), new BigDecimal("50000.00"));
        salvar();aviso.setText("Conta fictícia pronta. Senha da demonstração: senha123.");
    }
    private void abrirConta() throws Exception {
        if (conta != null) { JOptionPane.showMessageDialog(this, "Conta já aberta: " + conta.getTitular().getNome());return; }
        var salva = arquivo.carregar();
        if (salva.isPresent()) {
            JPasswordField senha = new JPasswordField(18);
            if (JOptionPane.showConfirmDialog(this, senha, "Senha da conta salva", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            if (!String.valueOf(senha.getPassword()).equals(salva.get().getTitular().getSenha())) throw new IllegalArgumentException("Senha incorreta.");
            conta = salva.get();aviso.setText("Conta salva carregada. Histórico preservado.");return;
        }
        JTextField nome = new JTextField(20), cpf = new JTextField(20), data = new JTextField("01/01/1990"), valor = new JTextField("50000.00");
        JPasswordField senha = new JPasswordField(20);
        JPanel formulario = formulario("Nome:", nome, "CPF (000.000.000-00):", cpf, "Nascimento (dd/MM/aaaa):", data, "Senha (mínimo 6 caracteres):", senha, "Saldo inicial:", valor);
        if (JOptionPane.showConfirmDialog(this, formulario, "Cadastrar conta — dados fictícios", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        LocalDate nascimento;
        try { nascimento = LocalDate.parse(data.getText().trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)); }
        catch (Exception e) { throw new IllegalArgumentException("Data inválida. Use dia/mês/ano."); }
        Usuario titular = new Usuario(nome.getText(), cpf.getText(), nascimento, String.valueOf(senha.getPassword()));
        conta = new ContaBancaria(titular, valor(valor.getText()));salvar();aviso.setText("Conta cadastrada e salva.");
    }
    private JPanel formulario(Object... itens) {
        JPanel p = new JPanel(new GridLayout(0, 2, 14, 14));
        p.setBackground(FUNDO);
        for (int i = 0; i < itens.length; i += 2) { p.add(new JLabel((String) itens[i]));p.add((Component) itens[i + 1]); }
        return p;
    }
    private BigDecimal valor(String texto) {
        try {
            String v = texto.trim().replace("R$", "").replace(" ", "");
            if (v.contains(",")) v = v.replace(".", "").replace(',', '.');
            return new BigDecimal(v);
        } catch (NumberFormatException e) { throw new IllegalArgumentException("Informe um valor válido. Exemplos: 15000.00 ou 15.000,00."); }
    }
    private BigDecimal perguntarValor(String mensagem) {
        String texto = JOptionPane.showInputDialog(this, mensagem, "Valor da operação", JOptionPane.QUESTION_MESSAGE);
        return texto == null ? null : valor(texto);
    }
    private void depositar() throws Exception {
        exigirConta();BigDecimal v = perguntarValor("Valor do depósito:");if (v == null) return;
        Transacao t = conta.depositar(v);salvar();resultado(t);
    }
    private void sacar() throws Exception {
        exigirConta();BigDecimal v = perguntarValor("Valor do saque:");if (v == null) return;
        // Cancelar a confirmação não cria uma transação ou decisão.
        if (JOptionPane.showConfirmDialog(this, "Confirmar solicitação de " + moeda.format(v) + "?", "Saque", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        Transacao t = conta.solicitarSaque(v);
        if (v.compareTo(new BigDecimal("10000.00")) <= 0) t.aprovar(conta.getTitular(), "Confirmado pelo titular na interface");
        salvar();resultado(t);
    }
    private void transferir() throws Exception {
        exigirConta();JTextField nome = new JTextField(20), cpf = new JTextField(20), quantia = new JTextField(20);
        if (JOptionPane.showConfirmDialog(this, formulario("Nome do destinatário:", nome, "CPF do destinatário:", cpf, "Valor:", quantia), "Transferência", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        Usuario destinatario = new Usuario();destinatario.setNome(nome.getText());destinatario.setCpf(cpf.getText());
        BigDecimal v = valor(quantia.getText());
        Transacao t = conta.solicitarTransferencia(new ContaBancaria(destinatario, BigDecimal.ZERO), v);
        if (v.compareTo(new BigDecimal("10000.00")) <= 0) t.aprovar(conta.getTitular(), "Transferência confirmada pelo titular na interface");
        salvar();resultado(t);
    }
    private void aprovar() throws Exception {
        exigirConta();List<Transacao> pendentes = conta.getExtrato().stream().filter(t -> t.getStatus() != StatusTransacao.EFETIVADA).toList();
        if (pendentes.isEmpty()) { JOptionPane.showMessageDialog(this, "Nenhuma transação aguardando análise.");return; }
        JComboBox<Transacao> transacoes = new JComboBox<>(pendentes.toArray(Transacao[]::new));
        transacoes.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foco) {
                super.getListCellRendererComponent(l,v,i,sel,foco);
                if (v instanceof Transacao t) setText(t.getTipo() + " — " + moeda.format(t.getValor()) + " — " + t.getStatus());return this;
            }
        });
        JComboBox<Usuario> avaliadores = new JComboBox<>(gerentes);
        avaliadores.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foco) {
                super.getListCellRendererComponent(l,v,i,sel,foco);
                if (v instanceof Usuario u) setText(u.getNome() + " — " + u.getCpf() + (u.isBloqueado() ? " — BLOQUEADO" : ""));return this;
            }
        });
        JComboBox<String> acao = new JComboBox<>(new String[]{"Aprovar", "Rejeitar", "Solicitar nova análise"});
        JTextField motivo = new JTextField(24);
        JPanel f = formulario("Transação:", transacoes, "Responsável:", avaliadores, "Decisão:", acao, "Justificativa:", motivo);
        if (JOptionPane.showConfirmDialog(this, f, "Painel de aprovações — identidades fictícias", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        Transacao t = (Transacao) transacoes.getSelectedItem();Usuario u = (Usuario) avaliadores.getSelectedItem();
        switch (acao.getSelectedIndex()) {
            case 0 -> t.aprovar(u, motivo.getText());
            case 1 -> t.rejeitar(u, motivo.getText());
            case 2 -> t.solicitarNovaAnalise(u, motivo.getText());
            default -> throw new IllegalArgumentException("Decisão inválida.");
        }
        salvar();resultado(t);
    }
    private void resultado(Transacao t) {
        String mensagem = t.getTipo() + " de " + moeda.format(t.getValor()) + "\nSituação: " + t.getStatus();
        if (t.getStatus() == StatusTransacao.PENDENTE) mensagem += "\nAguardando as aprovações necessárias no painel.";
        JOptionPane.showMessageDialog(this, mensagem, "Transação registrada", JOptionPane.INFORMATION_MESSAGE);
    }
    private String descrever(Transacao t) {
        StringBuilder s = new StringBuilder(t.getTipo() + " | " + moeda.format(t.getValor()) + " | " + t.getStatus() + "\n");
        if (t.getDestino() != null) s.append("Destino: ").append(t.getDestino().getTitular().getNome()).append("\n");
        if (t.getHistorico().isEmpty()) s.append("Aguardando análise.\n");
        for (RegistroDecisao r : t.getHistorico()) s.append(r).append("\n");
        return s.toString();
    }
    private void historicoSelecionado() {
        exigirConta();int i = tabela.getSelectedRow();if (i < 0) return;
        mostrarTexto("Histórico da transação", descrever(conta.getExtrato().get(i)));
    }
    private void extrato() {
        exigirConta();StringBuilder s = new StringBuilder("EXTRATO — " + conta.getTitular().getNome() + "\nSaldo: " + moeda.format(conta.getSaldo()) + "\n\n");
        for (Transacao t : conta.getExtrato()) s.append(descrever(t)).append("\n");
        if (conta.getExtrato().isEmpty()) s.append("Nenhuma transação registrada.");
        mostrarTexto("Extrato e histórico", s.toString());
    }
    private void mostrarTexto(String titulo, String texto) {
        JTextArea area = new JTextArea(texto, 16, 70);area.setEditable(false);area.setFont(new Font("Arial", Font.PLAIN, 20));area.setLineWrap(true);area.setWrapStyleWord(true);area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);scroll.setPreferredSize(new Dimension(950, 480));
        JOptionPane.showMessageDialog(this, scroll, titulo, JOptionPane.PLAIN_MESSAGE);
    }
    private void salvar() throws Exception { if (conta != null) arquivo.salvar(conta); }
    private void atualizar() {
        modelo.setRowCount(0);
        if (conta == null) return;
        cliente.setText("Titular: " + conta.getTitular().getNome() + "  |  CPF: " + conta.getTitular().getCpf());
        saldo.setText("Saldo: " + moeda.format(conta.getSaldo()));
        int i = 1;
        for (Transacao t : conta.getExtrato()) modelo.addRow(new Object[]{i++,t.getTipo(),moeda.format(t.getValor()),t.getStatus(),t.getHistorico().size()});
    }
    private void sair() {
        try { salvar();dispose(); }
        catch (Exception e) { JOptionPane.showMessageDialog(this, "Não foi possível salvar. A janela continuará aberta.\n" + e.getMessage()); }
    }
}
