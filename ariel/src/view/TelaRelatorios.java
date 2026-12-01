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
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
    private final List<String[]> linhas = new ArrayList<>();
    private String[] colunas = {};
    private Relatorio atual;

    private final AbstractTableModel modelo = new AbstractTableModel() {
        public int getRowCount() { return linhas.size(); }
        public int getColumnCount() { return colunas.length; }
        @Override public String getColumnName(int c) { return colunas[c]; }
        public Object getValueAt(int r, int c) { String[] l = linhas.get(r); return c < l.length ? l[c] : ""; }
    };
    private final JTable tabela = new JTable(modelo);
    private final JPanel painelGrafico = new JPanel(new BorderLayout());
    private final CardLayout cartasResultado = new CardLayout();
    private final JPanel abasResultado = new JPanel(cartasResultado);

    public TelaRelatorios(TelaPrincipal app, RelatorioController ctrl, Usuario usuario) {
        super(new BorderLayout());
        this.app = app;
        this.ctrl = ctrl;
        this.usuario = usuario;
        setBackground(Tema.FUNDO);
        setBorder(new EmptyBorder(24, 28, 24, 28));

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
        cbTipo.addActionListener(e -> ajustarFiltro());

        JButton gerar = Ui.botaoPreto("Gerar", 13);
        gerar.setPreferredSize(new Dimension(104, Tema.ALTURA));
        gerar.addActionListener(e -> gerar());
        btnCsv.addActionListener(e -> exportar(true));
        btnPdf.addActionListener(e -> exportar(false));
        btnCsv.setEnabled(false);
        btnPdf.setEnabled(false);

        JPanel filtros = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 12, 8));
        filtros.setOpaque(false);
        filtros.setBorder(new EmptyBorder(0, -12, 0, 0));
        JPanel pt = Ui.bloco("Relatório", cbTipo), pd = Ui.bloco("De", tfDe), pa = Ui.bloco("Até", tfAte);
        pt.setPreferredSize(new Dimension(280, 66));
        pd.setPreferredSize(new Dimension(118, 66));
        pa.setPreferredSize(new Dimension(118, 66));
        filtros.add(pt);
        filtros.add(pd);
        filtros.add(pa);
        JPanel pf = Ui.bloco("Filtro", cbFiltro);
        pf.setPreferredSize(new Dimension(160, 66));
        filtros.add(pf);
        // os botões ficam na linha dos campos (um rótulo vazio em cima alinha as alturas)
        for (JButton b : new JButton[]{gerar, btnCsv, btnPdf}) {
            JPanel pb = Ui.bloco(" ", b);
            int w = Math.max(b.getPreferredSize().width, b == gerar ? 104 : 136);
            pb.setPreferredSize(new Dimension(w, 66));
            filtros.add(pb);
        }

        TelaClientes.estilizarTabela(tabela, 12, 6);
        JScrollPane sp = Ui.rolagem(tabela);

        painelGrafico.setBackground(Tema.SUPERFICIE);
        mostrarAvisoGrafico("Gere um relatório para visualizar o gráfico.");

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
        tabGrafico.addActionListener(e -> cartasResultado.show(abasResultado, "grafico"));
        JPanel barraAbas = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 8, 4));
        barraAbas.setOpaque(false);
        barraAbas.setBorder(new EmptyBorder(0, -8, 4, 0));
        barraAbas.add(tabTabela);
        barraAbas.add(tabGrafico);

        lblCriterio.setForeground(TelaPrincipal.CINZA_TEXTO);
        JPanel textosTopo = new JPanel(new GridLayout(2, 1, 0, 2));
        textosTopo.setOpaque(false);
        textosTopo.add(lblTitulo);
        textosTopo.add(lblCriterio);
        JPanel cima = new JPanel(new BorderLayout(0, 6));
        cima.setOpaque(false);
        cima.add(textosTopo, BorderLayout.NORTH);
        cima.add(barraAbas, BorderLayout.SOUTH);
        JPanel rodape = new JPanel(new GridLayout(2, 1, 0, 2));
        rodape.setOpaque(false);
        rodape.add(lblTotais);
        rodape.add(msg);
        JPanel resultado = new JPanel(new BorderLayout(0, 8));
        resultado.setOpaque(false);
        resultado.add(cima, BorderLayout.NORTH);
        resultado.add(abasResultado, BorderLayout.CENTER);
        resultado.add(rodape, BorderLayout.SOUTH);

        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.setOpaque(false);
        centro.setBorder(new EmptyBorder(12, 0, 0, 0));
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
            atual = ctrl.gerar(t, de, ate, filtro, usuario);
            colunas = atual.colunas;
            linhas.clear();
            linhas.addAll(atual.linhas);
            modelo.fireTableStructureChanged();
            lblTitulo.setText(atual.titulo + " — " + atual.periodo);
            lblCriterio.setText(atual.criterio == null || atual.criterio.isEmpty() ? " " : atual.criterio);
            lblTotais.setText(atual.totais.isEmpty() ? " " : String.join("   |   ", atual.totais));
            boolean tem = !atual.linhas.isEmpty();
            atualizarGrafico(atual);
            btnCsv.setEnabled(true);
            btnPdf.setEnabled(true);
            msg.setText(tem ? " " : model.Mensagens.MSG007);
        } catch (RegraNegocioException e) {
            msg.setText("<html>" + e.getMessage().replace("\n", "<br>") + "</html>");
        }
    }

    private void atualizarGrafico(Relatorio r) {
        JFreeChart chart = GraficosRelatorio.criar(r);
        if (chart == null) {
            mostrarAvisoGrafico("Sem dados no período para exibir gráfico.");
            return;
        }
        ChartPanel cp = new ChartPanel(chart);
        cp.setBackground(Tema.SUPERFICIE);
        cp.setMouseWheelEnabled(true);
        painelGrafico.removeAll();
        painelGrafico.add(cp, BorderLayout.CENTER);
        painelGrafico.revalidate();
        painelGrafico.repaint();
    }

    private void mostrarAvisoGrafico(String texto) {
        JLabel aviso = TelaPrincipal.rotulo(texto, Font.PLAIN, 13);
        aviso.setForeground(Tema.TEXTO_SUAVE);
        aviso.setHorizontalAlignment(SwingConstants.CENTER);
        painelGrafico.removeAll();
        painelGrafico.add(aviso, BorderLayout.CENTER);
        painelGrafico.revalidate();
        painelGrafico.repaint();
    }

    private void exportar(boolean csv) {
        if (atual == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("relatorio." + (csv ? "csv" : "pdf")));
        if (fc.showSaveDialog(app) != JFileChooser.APPROVE_OPTION) return;
        try {
            if (csv) ctrl.exportarCsv(atual, fc.getSelectedFile().toPath());
            else ctrl.exportarPdf(atual, fc.getSelectedFile().toPath());
            msg.setText("Arquivo gerado: " + fc.getSelectedFile().getName());
        } catch (Exception e) {
            msg.setText("Não foi possível gerar o arquivo.");
        }
    }
}
