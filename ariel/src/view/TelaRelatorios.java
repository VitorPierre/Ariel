package view;

import controller.RelatorioController;
import controller.RelatorioController.Relatorio;
import controller.RelatorioController.Tipo;
import model.Catalogo;
import model.RegraNegocioException;
import model.Usuario;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * VIEW: tela "Relatórios" (UC18/UC17/UC14, RF19). Só o ADMINISTRADOR emite relatórios;
 * os demais perfis veem apenas o aviso de acesso restrito. Os relatórios só leem os dados.
 * Exporta para CSV (abre no Excel) e PDF.
 */
public class TelaRelatorios extends JPanel {

    private static final String TODOS = "(todos)";

    private final TelaPrincipal app;
    private final RelatorioController ctrl;
    private final Usuario usuario;

    private final JComboBox<Tipo> cbTipo = new JComboBox<>(Tipo.values());
    private final JComboBox<String> cbFiltro = new JComboBox<>();
    private final TelaPrincipal.Campo tfDe = new TelaPrincipal.Campo("dd/mm/aaaa", 13);
    private final TelaPrincipal.Campo tfAte = new TelaPrincipal.Campo("dd/mm/aaaa", 13);
    private final JLabel lblFiltro = TelaPrincipal.rotulo("Filtro", Font.BOLD, 11);
    private final JLabel lblTitulo = TelaPrincipal.rotulo(" ", Font.BOLD, 14);
    private final JLabel lblCriterio = TelaPrincipal.rotulo(" ", Font.PLAIN, 11);
    private final JLabel lblTotais = TelaPrincipal.rotulo(" ", Font.BOLD, 12);
    private final JLabel msg = TelaPrincipal.rotulo(" ", Font.BOLD, 12);
    private final JButton btnCsv = TelaPrincipal.botaoCinza("Exportar CSV", 12);
    private final JButton btnPdf = TelaPrincipal.botaoCinza("Exportar PDF", 12);
    private final JButton btnGerarTodos = TelaPrincipal.botaoCinza("Gerar todos", 12);
    private final List<String[]> linhas = new ArrayList<>();
    private String[] colunas = {};
    private Relatorio atual;
    /** Relatórios já gerados por "Gerar todos" (ou pelo último "Gerar" individual de cada tipo),
     *  pra trocar o combo de Relatório e já ver o gráfico pronto, sem precisar clicar Gerar de novo. */
    private final Map<Tipo, Relatorio> cache = new EnumMap<>(Tipo.class);

    private final AbstractTableModel modelo = new AbstractTableModel() {
        public int getRowCount() { return linhas.size(); }
        public int getColumnCount() { return colunas.length; }
        @Override public String getColumnName(int c) { return colunas[c]; }
        public Object getValueAt(int r, int c) { String[] l = linhas.get(r); return c < l.length ? l[c] : ""; }
    };
    private final JTable tabela = new JTable(modelo) {
        @Override public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getPreferredSize().width < getParent().getWidth();
        }
    };
    private final JPanel painelGrafico = new JPanel(new BorderLayout(0, 8));
    private final TelaClientes.PainelRolavel areaGraficos = new TelaClientes.PainelRolavel() {
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getPreferredSize().height < getParent().getHeight();
        }
    };
    private JScrollPane rolGraficos;
    private JFreeChart[] graficosAtuais = new JFreeChart[0];
    private boolean layoutDuploHorizontal = true;
    private GraficosRelatorio.Modo modoGrafico = GraficosRelatorio.Modo.DUPLO;
    private final CardLayout cartasResultado = new CardLayout();
    private final JPanel abasResultado = new JPanel(cartasResultado);

    public TelaRelatorios(TelaPrincipal app, RelatorioController ctrl, Usuario usuario) {
        super(new BorderLayout());
        this.app = app;
        this.ctrl = ctrl;
        this.usuario = usuario;
        setBackground(Tema.FUNDO);
        setBorder(new EmptyBorder(18, 24, 16, 24));

        add(TelaPrincipal.rotulo("Relatórios", Font.BOLD, 30), BorderLayout.NORTH);

        if (usuario == null || !usuario.ehAdmin()) {
            JLabel aviso = TelaPrincipal.rotulo("Acesso restrito: só o administrador emite relatórios.", Font.BOLD, 15);
            aviso.setHorizontalAlignment(SwingConstants.CENTER);
            add(aviso, BorderLayout.CENTER);
            return;
        }

        TelaPrincipal.estilizarCombo(cbTipo);
        TelaPrincipal.estilizarCombo(cbFiltro);
        Ui.mascaraData(tfDe);
        Ui.mascaraData(tfAte);
        LocalDate hoje = LocalDate.now();
        tfDe.setText(Ui.data(hoje.withDayOfMonth(1)));
        tfAte.setText(Ui.data(hoje.withDayOfMonth(hoje.lengthOfMonth())));
        cbTipo.setPreferredSize(new Dimension(300, Tema.ALTURA));
        cbFiltro.setPreferredSize(new Dimension(160, Tema.ALTURA));
        tfDe.setPreferredSize(new Dimension(110, Tema.ALTURA));
        tfAte.setPreferredSize(new Dimension(110, Tema.ALTURA));
        cbTipo.addActionListener(e -> {
            ajustarFiltro();
            Relatorio pronto = cache.get((Tipo) cbTipo.getSelectedItem());
            if (pronto != null) exibir(pronto); // já foi gerado (por "Gerar todos" ou "Gerar" individual): mostra na hora
        });

        // "Gerar todos" guarda um resultado por tipo; mudar as datas invalida esse cache
        // (senão o usuário trocaria de relatório e veria dados de um período que não é mais o de cima).
        DocumentListener limparCache = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { cache.clear(); }
            public void removeUpdate(DocumentEvent e) { cache.clear(); }
            public void changedUpdate(DocumentEvent e) { cache.clear(); }
        };
        tfDe.getDocument().addDocumentListener(limparCache);
        tfAte.getDocument().addDocumentListener(limparCache);

        JButton gerar = Ui.botaoPreto("Gerar", 13);
        gerar.setPreferredSize(new Dimension(104, Tema.ALTURA));
        gerar.addActionListener(e -> gerar());
        btnGerarTodos.addActionListener(e -> gerarTodos());
        btnCsv.addActionListener(e -> exportar(true));
        btnPdf.addActionListener(e -> exportar(false));
        btnCsv.setEnabled(false);
        btnPdf.setEnabled(false);

        JPanel filtros = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 10, 6));
        filtros.setOpaque(false);
        filtros.setBorder(new EmptyBorder(0, -10, 0, 0));
        JPanel pt = Ui.bloco("Relatório", cbTipo), pd = Ui.bloco("De", tfDe), pa = Ui.bloco("Até", tfAte);
        pt.setPreferredSize(new Dimension(250, 58));
        pd.setPreferredSize(new Dimension(108, 58));
        pa.setPreferredSize(new Dimension(108, 58));
        filtros.add(pt);
        filtros.add(pd);
        filtros.add(pa);
        JPanel pf = Ui.bloco("Filtro", cbFiltro);
        pf.setPreferredSize(new Dimension(150, 58));
        filtros.add(pf);
        // os botões ficam na linha dos campos (um rótulo vazio em cima alinha as alturas)
        for (JButton b : new JButton[]{gerar, btnGerarTodos, btnCsv, btnPdf}) {
            JPanel pb = Ui.bloco(" ", b);
            int w = Math.max(b.getPreferredSize().width, b == gerar ? 96 : 124);
            pb.setPreferredSize(new Dimension(w, 58));
            filtros.add(pb);
        }

        TelaClientes.estilizarTabela(tabela, 12, 6);
        tabela.setFillsViewportHeight(true);
        JScrollPane sp = Ui.rolagem(tabela);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        painelGrafico.setOpaque(false);
        JPanel barraModos = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 8, 2));
        barraModos.setOpaque(false);
        barraModos.setBorder(new EmptyBorder(0, -8, 0, 0));
        JLabel lblModo = TelaPrincipal.rotulo("Visualização:", Font.BOLD, 12);
        lblModo.setForeground(Tema.TEXTO_SUAVE);
        barraModos.add(lblModo);
        ButtonGroup grupoModo = new ButtonGroup();
        for (GraficosRelatorio.Modo m : GraficosRelatorio.Modo.values()) {
            JToggleButton b = Ui.botaoEscolha(m.rotulo);
            if (m == modoGrafico) b.setSelected(true);
            b.addActionListener(e -> {
                modoGrafico = m;
                if (atual != null) atualizarGrafico(atual);
            });
            grupoModo.add(b);
            barraModos.add(b);
        }
        areaGraficos.setBackground(Tema.SUPERFICIE);
        rolGraficos = new JScrollPane(areaGraficos,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rolGraficos.setBorder(null);
        rolGraficos.setOpaque(false);
        rolGraficos.getViewport().setOpaque(true);
        rolGraficos.getViewport().setBackground(Tema.SUPERFICIE);
        rolGraficos.getVerticalScrollBar().setUnitIncrement(18);
        rolGraficos.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) {
                if (graficosAtuais.length > 1) {
                    boolean horizontal = rolGraficos.getViewport().getWidth() >= 860;
                    if (horizontal != layoutDuploHorizontal) montarAreaGraficos();
                }
            }
        });
        painelGrafico.add(barraModos, BorderLayout.NORTH);
        painelGrafico.add(rolGraficos, BorderLayout.CENTER);
        mostrarAvisoGrafico("Gere um relatório para visualizar os gráficos.");

        abasResultado.setOpaque(false);
        abasResultado.add(sp, "tabela");
        abasResultado.add(painelGrafico, "grafico");

        JToggleButton tabTabela = Ui.botaoEscolha("Tabela");
        JToggleButton tabGrafico = Ui.botaoEscolha("Gráfico");
        ButtonGroup grupoRes = new ButtonGroup();
        grupoRes.add(tabTabela);
        grupoRes.add(tabGrafico);
        tabTabela.setSelected(true);
        tabTabela.addActionListener(e -> cartasResultado.show(abasResultado, "tabela"));
        tabGrafico.addActionListener(e -> {
            cartasResultado.show(abasResultado, "grafico");
            if (graficosAtuais.length > 1) SwingUtilities.invokeLater(this::montarAreaGraficos);
        });
        JPanel barraAbas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barraAbas.setOpaque(false);
        barraAbas.add(tabTabela);
        barraAbas.add(tabGrafico);

        lblCriterio.setForeground(TelaPrincipal.CINZA_TEXTO);
        JPanel textosTopo = new JPanel(new GridLayout(2, 1, 0, 2));
        textosTopo.setOpaque(false);
        textosTopo.add(lblTitulo);
        textosTopo.add(lblCriterio);
        JPanel cima = new JPanel(new BorderLayout(12, 4));
        cima.setOpaque(false);
        cima.add(textosTopo, BorderLayout.CENTER);
        cima.add(barraAbas, BorderLayout.EAST);
        JPanel rodape = new JPanel(new GridLayout(2, 1, 0, 2));
        rodape.setOpaque(false);
        rodape.add(lblTotais);
        rodape.add(msg);
        JPanel resultado = new JPanel(new BorderLayout(0, 6));
        resultado.setOpaque(false);
        resultado.add(cima, BorderLayout.NORTH);
        resultado.add(abasResultado, BorderLayout.CENTER);
        resultado.add(rodape, BorderLayout.SOUTH);

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.setBorder(new EmptyBorder(8, 0, 0, 0));
        centro.add(filtros, BorderLayout.NORTH);
        centro.add(Ui.caixa("RESULTADO", resultado), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        ajustarFiltro();
    }

    /** O filtro só existe para Agenda (situação) e Demanda (tema). */
    private void ajustarFiltro() {
        Tipo t = (Tipo) cbTipo.getSelectedItem();
        cbFiltro.removeAllItems();
        Container pai = cbFiltro.getParent();
        if (t == Tipo.AGENDA) {
            for (String s : new String[]{"Todas", "Orçamento", "Locado", "Devolvido"}) cbFiltro.addItem(s);
        } else if (t == Tipo.DEMANDA) {
            cbFiltro.addItem(TODOS);
            for (Catalogo.Tema x : Catalogo.TEMAS) cbFiltro.addItem(x.nome);
        }
        if (pai != null) pai.setVisible(t == Tipo.AGENDA || t == Tipo.DEMANDA);
    }

    /** Recarrega a lista de temas e limpa mensagens (chamado ao entrar na tela). */
    public void atualizar() {
        if (usuario == null || !usuario.ehAdmin()) return;
        Object sel = cbFiltro.getSelectedItem();
        ajustarFiltro();
        if (sel != null) cbFiltro.setSelectedItem(sel);
        msg.setText(" ");
    }

    private void gerar() {
        try {
            Tipo t = (Tipo) cbTipo.getSelectedItem();
            String filtro = (String) cbFiltro.getSelectedItem();
            if (filtro == null || TODOS.equals(filtro)) filtro = null;
            LocalDate de = Ui.lerData(tfDe), ate = Ui.lerData(tfAte);
            Relatorio r = ctrl.gerar(t, de, ate, filtro, usuario);
            cache.put(t, r); // também conta como "já gerado" pro combo trocar na hora depois
            exibir(r);
        } catch (RegraNegocioException e) {
            msg.setText("<html>" + e.getMessage().replace("\n", "<br>") + "</html>");
        }
    }

    /** Gera, de uma vez, os relatórios de TODOS os tipos (sem filtro extra) pro período informado,
     *  e guarda cada um no cache — daí é só trocar o combo "Relatório" que o gráfico já aparece pronto. */
    private void gerarTodos() {
        LocalDate de = Ui.lerData(tfDe), ate = Ui.lerData(tfAte);
        if (de == null || ate == null) {
            msg.setForeground(Tema.ERRO);
            msg.setText("Preencha as datas \"De\" e \"Até\" (dd/mm/aaaa) antes de gerar todos os relatórios.");
            return;
        }
        if (ate.isBefore(de)) {
            msg.setForeground(Tema.ERRO);
            msg.setText("Período inválido: a data final (\"Até\") não pode ser anterior à data inicial (\"De\").");
            return;
        }
        msg.setForeground(Tema.TEXTO);
        cache.clear();
        int ok = 0;
        for (Tipo t : Tipo.values()) {
            try {
                cache.put(t, ctrl.gerar(t, de, ate, null, usuario));
                ok++;
            } catch (RegraNegocioException ignorado) {
                // esse tipo específico não gerou (ex.: regra de negócio própria dele); os outros seguem.
            }
        }
        Relatorio pronto = cache.get((Tipo) cbTipo.getSelectedItem());
        if (pronto != null) exibir(pronto);
        msg.setText(ok + " de " + Tipo.values().length
                + " relatórios pré-gerados — troque o \"Relatório\" acima pra ver cada um na hora.");
    }

    /** Mostra na tela (tabela + gráfico + totais) um relatório já pronto, vindo de gerar() ou gerarTodos(). */
    private void exibir(Relatorio r) {
        atual = r;
        colunas = r.colunas;
        linhas.clear();
        linhas.addAll(r.linhas);
        modelo.fireTableStructureChanged();
        ajustarLargurasTabela();
        lblTitulo.setText(r.titulo + " — " + r.periodo);
        lblCriterio.setText(r.criterio == null || r.criterio.isEmpty() ? " " : r.criterio);
        lblTotais.setText(r.totais.isEmpty() ? " " : String.join("   |   ", r.totais));
        atualizarGrafico(r);
        btnCsv.setEnabled(true);
        btnPdf.setEnabled(true);
        msg.setText(r.linhas.isEmpty() ? model.Mensagens.MSG007 : " ");
    }

    /** Define larguras mínimas confortáveis nas colunas da tabela para evitar texto achatado fora da tela cheia. */
    private void ajustarLargurasTabela() {
        for (int c = 0; c < tabela.getColumnModel().getColumnCount(); c++) {
            String nome = tabela.getColumnName(c);
            int larg = 115;
            if (nome != null) {
                String n = nome.toLowerCase();
                if (n.contains("descri") || n.contains("cliente") || n.contains("produto")) larg = 175;
                else if (n.contains("cpf") || n.contains("registrada") || n.contains("categoria") || n.contains("tema")) larg = 140;
                else if (n.contains("data") || n.contains("evento") || n.contains("locação")) larg = 100;
            }
            tabela.getColumnModel().getColumn(c).setMinWidth(90);
            tabela.getColumnModel().getColumn(c).setPreferredWidth(larg);
        }
    }

    private void atualizarGrafico(Relatorio r) {
        graficosAtuais = GraficosRelatorio.criar(r, modoGrafico);
        if (graficosAtuais.length == 0) {
            mostrarAvisoGrafico("Sem dados no período para exibir gráfico neste formato.");
            return;
        }
        montarAreaGraficos();
    }

    /** Organiza os gráficos de forma responsiva: lado a lado em telas largas ou empilhados com rolagem na janela normal. */
    private void montarAreaGraficos() {
        if (graficosAtuais.length == 0) return;
        int largDisp = rolGraficos != null ? rolGraficos.getViewport().getWidth() : 0;
        int altDisp = rolGraficos != null ? rolGraficos.getViewport().getHeight() : 0;
        areaGraficos.removeAll();
        if (graficosAtuais.length == 1) {
            areaGraficos.setLayout(new BorderLayout());
            areaGraficos.add(criarCartaoGrafico(graficosAtuais[0], 340), BorderLayout.CENTER);
        } else {
            layoutDuploHorizontal = largDisp >= 860;
            if (layoutDuploHorizontal) {
                areaGraficos.setLayout(new GridLayout(1, graficosAtuais.length, 12, 0));
                for (JFreeChart c : graficosAtuais) areaGraficos.add(criarCartaoGrafico(c, 340));
            } else {
                areaGraficos.setLayout(new GridLayout(graficosAtuais.length, 1, 0, 12));
                for (JFreeChart c : graficosAtuais) areaGraficos.add(criarCartaoGrafico(c, 320));
            }
        }
        areaGraficos.revalidate();
        areaGraficos.repaint();
        if (rolGraficos != null) SwingUtilities.invokeLater(() -> rolGraficos.getVerticalScrollBar().setValue(0));
    }

    private JComponent criarCartaoGrafico(JFreeChart chart, int alturaPreferida) {
        ChartPanel cp = new ChartPanel(chart);
        cp.setBackground(Tema.SUPERFICIE);
        cp.setMouseWheelEnabled(true);
        // Evita que o JFreeChart distorça/achate o gráfico ao desenhar em painéis menores ou mais largos
        cp.setMinimumDrawWidth(100);
        cp.setMinimumDrawHeight(100);
        cp.setMaximumDrawWidth(2400);
        cp.setMaximumDrawHeight(1800);
        cp.setPreferredSize(new Dimension(360, alturaPreferida));
        Tema.Painel card = new Tema.Painel(new BorderLayout(), Tema.SUPERFICIE, Tema.BORDA_SECAO, Tema.RAIO_CONTROLE);
        card.setBorder(new EmptyBorder(8, 8, 8, 8));
        card.setPreferredSize(new Dimension(380, alturaPreferida));
        card.add(cp, BorderLayout.CENTER);
        return card;
    }

    private void mostrarAvisoGrafico(String texto) {
        graficosAtuais = new JFreeChart[0];
        JLabel aviso = TelaPrincipal.rotulo(texto, Font.PLAIN, 13);
        aviso.setForeground(Tema.TEXTO_SUAVE);
        aviso.setHorizontalAlignment(SwingConstants.CENTER);
        areaGraficos.removeAll();
        areaGraficos.setLayout(new BorderLayout());
        areaGraficos.add(aviso, BorderLayout.CENTER);
        areaGraficos.revalidate();
        areaGraficos.repaint();
    }

    private void exportar(boolean csv) {
        if (atual == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("relatorio." + (csv ? "csv" : "pdf")));
        if (fc.showSaveDialog(app) != JFileChooser.APPROVE_OPTION) return;
        try {
            if (csv) ctrl.exportarCsv(atual, fc.getSelectedFile().toPath());
            else ctrl.exportarPdf(atual, fc.getSelectedFile().toPath(),
                    GraficosRelatorio.imagensParaPdf(atual, modoGrafico));
            msg.setText("Arquivo gerado: " + fc.getSelectedFile().getName());
        } catch (Exception e) {
            msg.setText("Não foi possível gerar o arquivo.");
        }
    }
}
