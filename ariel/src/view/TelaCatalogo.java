package view;

import controller.CatalogoController;
import controller.PainelController;
import model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * VIEW: tela "Catálogo" (Tela 3 do protótipo), com quatro abas:
 *  Produtos | Pacotes | Temas e categorias | Serviços.
 * Cada aba tem a lista à esquerda e o detalhe/formulário à direita. "Excluir" segue o FA02 da documentação:
 * sem vínculos exclui; com vínculos desativa, preservando o histórico (desativado pode ser reativado).
 * As regras ficam no CatalogoController.
 */
public class TelaCatalogo extends JPanel {

    private static final Catalogo.Tema SEM_TEMA = new Catalogo.Tema("(sem tema)", "");

    private final TelaPrincipal app;
    private final PainelController ctrl;
    private final CatalogoController cat;
    private final TelaPrincipal.Campo busca = new TelaPrincipal.Campo("Buscar produto ou categoria", 12);
    private final JButton btnNovo = TelaPrincipal.botaoPrimario("+ Novo produto", 13);
    private final CardLayout cartas = new CardLayout();
    private final JPanel abas = new JPanel(cartas);
    private final JToggleButton[] botoes = new JToggleButton[4];
    private int abaAtual = 0;
    private boolean atualizando = false;

    private final AbaProdutos produtos = new AbaProdutos();
    private final AbaPacotes pacotes = new AbaPacotes();
    private final PainelSimples temas, categorias, servicos;

    public TelaCatalogo(TelaPrincipal app, PainelController ctrl, CatalogoController cat) {
        super(new BorderLayout());
        this.app = app;
        this.ctrl = ctrl;
        this.cat = cat;
        setBackground(Tema.FUNDO);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        temas = new PainelSimples("TEMAS", "Tema", false, false, new Cadastro() {
            public List<?> lista() { return Catalogo.TEMAS; }
            public String nome(Object o) { return ((Catalogo.Tema) o).nome; }
            public String descricao(Object o) { return ((Catalogo.Tema) o).descricao; }
            public boolean ativo(Object o) { return ((Catalogo.Tema) o).ativo; }
            public double valor(Object o) { return 0; }
            public Object salvar(Object ex, String n, String d, double v) { return cat.salvarTema((Catalogo.Tema) ex, n, d); }
        });
        categorias = new PainelSimples("CATEGORIAS", "Categoria", false, false, new Cadastro() {
            public List<?> lista() { return Catalogo.CATEGORIAS; }
            public String nome(Object o) { return ((Catalogo.Categoria) o).nome; }
            public String descricao(Object o) { return ((Catalogo.Categoria) o).descricao; }
            public boolean ativo(Object o) { return ((Catalogo.Categoria) o).ativo; }
            public double valor(Object o) { return 0; }
            public Object salvar(Object ex, String n, String d, double v) { return cat.salvarCategoria((Catalogo.Categoria) ex, n, d); }
        });
        servicos = new PainelSimples("SERVIÇOS", "Serviço", true, true, new Cadastro() {
            public List<?> lista() { return Catalogo.SERVICOS; }
            public String nome(Object o) { return ((Catalogo.Servico) o).nome; }
            public String descricao(Object o) { return ((Catalogo.Servico) o).descricao; }
            public boolean ativo(Object o) { return ((Catalogo.Servico) o).ativo; }
            public double valor(Object o) { return ((Catalogo.Servico) o).valor; }
            public Object salvar(Object ex, String n, String d, double v) { return cat.salvarServico((Catalogo.Servico) ex, n, d, v); }
        });

        // ----- cabeçalho -----
        JPanel cab = new JPanel(new BorderLayout(12, 6));
        cab.setOpaque(false);
        cab.add(TelaPrincipal.rotulo("Catálogo", Font.BOLD, 30), BorderLayout.WEST);
        JPanel dir = new JPanel(new Ui.WrapLayout(FlowLayout.RIGHT, 10, 4));
        dir.setOpaque(false);
        busca.setPreferredSize(new Dimension(230, Tema.ALTURA));
        busca.getDocument().addDocumentListener(Ui.ouvinte(this::atualizar));
        btnNovo.addActionListener(e -> novo());
        dir.add(busca);
        dir.add(btnNovo);
        cab.add(dir, BorderLayout.CENTER);

        // ----- abas -----
        String[] nomes = {"Produtos", "Pacotes", "Temas e categorias", "Serviços"};
        JPanel barra = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 8, 6));
        barra.setOpaque(false);
        barra.setBorder(new EmptyBorder(10, -8, 10, 0));
        ButtonGroup g = new ButtonGroup();
        for (int i = 0; i < nomes.length; i++) {
            final int idx = i;
            botoes[i] = Ui.botaoEscolha(nomes[i]);
            botoes[i].addActionListener(e -> trocarAba(idx));
            g.add(botoes[i]);
            barra.add(botoes[i]);
        }
        botoes[0].setSelected(true);

        temas.setMinimumSize(new Dimension(260, 200));
        categorias.setMinimumSize(new Dimension(260, 200));
        JSplitPane temasCategorias = Ui.divisor(temas, categorias, 0.50);
        abas.setOpaque(false);
        abas.add(produtos, "0");
        abas.add(pacotes, "1");
        abas.add(temasCategorias, "2");
        abas.add(servicos, "3");

        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(cab, BorderLayout.NORTH);
        topo.add(barra, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);
        add(abas, BorderLayout.CENTER);
        atualizar();
    }

    /** Abre a aba Produtos com o produto selecionado (chamado quando falta estoque para uma retirada). */
    void abrirProduto(Catalogo.Item p) {
        if (p == null) return;
        botoes[0].setSelected(true);
        trocarAba(0);
        produtos.selecionar(p);
    }

    private void trocarAba(int i) {
        abaAtual = i;
        cartas.show(abas, String.valueOf(i));
        btnNovo.setVisible(i != 2);
        btnNovo.setText(i == 0 ? "+ Novo produto" : i == 1 ? "+ Novo pacote" : "+ Novo serviço");
        Container pai = btnNovo.getParent();
        if (pai != null) { pai.revalidate(); pai.repaint(); }
        busca.setText("");
        atualizar();
    }

    private void novo() {
        if (abaAtual == 0) produtos.novo();
        else if (abaAtual == 1) pacotes.novo();
        else if (abaAtual == 3) servicos.novo();
    }

    /** Recarrega as listas (chamado quando algo muda). */
    public void atualizar() {
        if (atualizando) return;
        atualizando = true;
        try {
            String q = busca.getText().trim().toLowerCase();
            produtos.recarregar(q);
            pacotes.recarregar(q);
            temas.recarregar(q);
            categorias.recarregar(q);
            servicos.recarregar(q);
        } finally {
            atualizando = false;
        }
    }

    // ====================================================================================
    //  Auxiliares de tela
    // ====================================================================================
    private static String situacao(boolean ativo) { return ativo ? "Ativo" : "Inativo"; }

    private static JPanel coluna(JComponent... itens) {
        TelaClientes.PainelRolavel p = new TelaClientes.PainelRolavel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        for (JComponent c : itens) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            boolean dinamico = c.getLayout() instanceof Ui.WrapLayout || c instanceof JLabel || c instanceof JTextArea;
            if (!dinamico) c.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(c.getPreferredSize().height, 20)));
            p.add(c);
            p.add(Box.createVerticalStrut(8));
        }
        return p;
    }

    /** Área de feedback (erro/sucesso) com quebra automática dentro da largura da coluna (nunca estoura o formulário). */
    private static JTextArea criarMensagem() {
        JTextArea a = new JTextArea(" ");
        a.setEditable(false);
        a.setFocusable(false);
        a.setOpaque(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(Tema.fonte(Font.BOLD, 12));
        a.setForeground(Tema.TEXTO);
        a.setBorder(null);
        return a;
    }

    private static JPanel linhaDupla(JComponent a, JComponent b) {
        JPanel p = new JPanel(new GridLayout(1, 2, 10, 0));
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    private static TelaPrincipal.Campo campo(String dica) {
        TelaPrincipal.Campo c = new TelaPrincipal.Campo(dica, 13);
        c.setPreferredSize(new Dimension(100, Tema.ALTURA));
        return c;
    }

    private static JScrollPane rolagem(JComponent c) {
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        sp.setBorder(null);
        sp.getViewport().setBackground(TelaPrincipal.BRANCO);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private static JTable tabelaResponsiva(AbstractTableModel m) {
        JTable t = new JTable(m) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getParent() != null && getPreferredSize().width < getParent().getWidth();
            }
        };
        TelaClientes.estilizarTabela(t, 12, 6);
        t.setFillsViewportHeight(true);
        return t;
    }

    private static void configurarColunas(JTable t, int[] minLarg, int[] prefLarg) {
        for (int i = 0; i < minLarg.length; i++) {
            javax.swing.table.TableColumn col = t.getColumnModel().getColumn(i);
            col.setMinWidth(minLarg[i]);
            col.setPreferredWidth(prefLarg[i]);
        }
    }

    private static javax.swing.table.TableCellRenderer renderNome() {
        return (t, v, sel, foco, lin, col) -> {
            JLabel l = TelaPrincipal.rotulo(String.valueOf(v), Font.BOLD, 13);
            l.setOpaque(true);
            l.setBackground(TelaClientes.corLinha(t, sel, lin));
            l.setForeground(Tema.TEXTO);
            l.setBorder(new EmptyBorder(0, TelaClientes.RECUO_TABELA, 0, TelaClientes.RECUO_TABELA));
            return l;
        };
    }

    private static javax.swing.table.TableCellRenderer renderMoeda() {
        return (t, v, sel, foco, lin, col) -> {
            JLabel l = TelaPrincipal.rotulo(String.valueOf(v), Font.BOLD, 13);
            l.setOpaque(true);
            l.setBackground(TelaClientes.corLinha(t, sel, lin));
            l.setForeground(Tema.PRIMARIA_ESCURA);
            l.setBorder(new EmptyBorder(0, TelaClientes.RECUO_TABELA, 0, TelaClientes.RECUO_TABELA));
            return l;
        };
    }

    private static javax.swing.table.TableCellRenderer renderSituacao() {
        return (t, v, sel, foco, lin, col) -> {
            JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            cell.setBackground(TelaClientes.corLinha(t, sel, lin));
            String txt = String.valueOf(v);
            cell.add("Ativo".equals(txt) ? Tema.Selo.normal(txt) : Tema.Selo.neutro(txt));
            return cell;
        };
    }

    private static javax.swing.table.TableCellRenderer renderDisponibilidade(Function<Integer, Integer> dispPorLinha) {
        return (t, v, sel, foco, lin, col) -> {
            JLabel l = TelaPrincipal.rotulo(String.valueOf(v), Font.BOLD, 13);
            l.setOpaque(true);
            l.setBackground(TelaClientes.corLinha(t, sel, lin));
            int disp = dispPorLinha.apply(lin);
            l.setForeground(disp <= 0 ? Tema.ERRO : Tema.SUCESSO);
            l.setBorder(new EmptyBorder(0, TelaClientes.RECUO_TABELA, 0, TelaClientes.RECUO_TABELA));
            return l;
        };
    }

    private static JPanel miniKpi(String titulo, JLabel valor, Color cor) {
        Tema.Painel card = new Tema.Painel(new BorderLayout(0, 2), Tema.FUNDO, Tema.BORDA_SECAO, Tema.RAIO_CONTROLE);
        card.setBorder(new EmptyBorder(8, 12, 8, 12));
        JLabel t = TelaPrincipal.rotulo(titulo, Font.BOLD, 10);
        t.setForeground(Tema.TEXTO_SUAVE);
        valor.setForeground(cor);
        card.add(t, BorderLayout.NORTH);
        card.add(valor, BorderLayout.CENTER);
        return card;
    }

    private static JScrollPane rolagemSemBorda(JComponent c) {
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private static void mostrarMensagem(JTextArea l, String t, boolean erro) {
        l.setForeground(erro ? Tema.ERRO : Tema.SUCESSO);
        l.setText(t == null || t.isEmpty() ? " " : t);
        Container pai = l.getParent();
        if (pai != null) { pai.revalidate(); pai.repaint(); }
    }

    private static void limparMensagem(JTextArea l) {
        if (!" ".equals(l.getText())) {
            l.setForeground(Tema.TEXTO);
            l.setText(" ");
            Container pai = l.getParent();
            if (pai != null) { pai.revalidate(); pai.repaint(); }
        }
    }

    private static JPanel botoesForm(JButton... bs) {
        JPanel p = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 8, 6));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, -8, 0, 0));
        for (JButton b : bs) {
            b.setPreferredSize(new Dimension(112, Tema.ALTURA));
            p.add(b);
        }
        return p;
    }

    private static void atualizarBarraBotoes(JButton b) {
        Container pai = b.getParent();
        if (pai != null) { pai.revalidate(); pai.repaint(); }
    }

    /** Modelo de tabela genérico: uma lista e uma função que transforma o item numa linha. */
    private static class Modelo<T> extends AbstractTableModel {
        final List<T> dados = new ArrayList<>();
        final String[] cols;
        final Function<T, Object[]> linha;
        Modelo(String[] cols, Function<T, Object[]> linha) { this.cols = cols; this.linha = linha; }
        public int getRowCount() { return dados.size(); }
        public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        public Object getValueAt(int r, int c) { return linha.apply(dados.get(r))[c]; }
    }

    // ====================================================================================
    //  Aba PRODUTOS (UC08)
    // ====================================================================================
    private class AbaProdutos extends JPanel {
        final Modelo<Catalogo.Item> modelo = new Modelo<>(new String[]{"Nome", "Categoria", "Valor", "Disp./Total", "Situação"},
                p -> new Object[]{p.nome, p.categoria == null ? "-" : p.categoria.nome, TelaPrincipal.moeda(p.preco),
                        cat.disponivelHoje(p) + "/" + p.estoque, situacao(p.ativo)});
        final JTable tabela = tabelaResponsiva(modelo);
        final JLabel kpiTotal = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final JLabel kpiAtivos = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final JLabel kpiEstoque = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final JLabel kpiIndisp = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final TelaPrincipal.Campo tfNome = campo("Nome"), tfCor = campo("Cor / material / personagem"),
                tfPreco = campo("Valor de locação (R$)"), tfTotal = campo("Quantidade total"), tfIndisp = campo("Quantidade indisponível");
        final JComboBox<Catalogo.Categoria> cbCategoria = new JComboBox<>();
        final JLabel info = TelaPrincipal.rotulo(" ", Font.PLAIN, 11);
        final JTextArea msg = criarMensagem();
        final JButton salvar = Ui.botaoPreto("Salvar", 13), inativar = TelaPrincipal.botaoCinza("Inativar", 13);
        Catalogo.Item sel;
        boolean carregando;
        String retrato = "";            // estado do formulário logo após preencher (para saber se foi alterado)

        String estadoForm() {
            return tfNome.getText() + '\u0001' + tfCor.getText() + '\u0001' + tfPreco.getText() + '\u0001' + tfTotal.getText()
                    + '\u0001' + tfIndisp.getText() + '\u0001' + cbCategoria.getSelectedItem();
        }

        boolean alterado() { return !estadoForm().equals(retrato); }

        AbaProdutos() {
            super(new BorderLayout());
            setOpaque(false);
            configurarColunas(tabela, new int[]{150, 105, 86, 86, 92}, new int[]{210, 130, 98, 96, 100});
            tabela.getColumnModel().getColumn(0).setCellRenderer(renderNome());
            tabela.getColumnModel().getColumn(2).setCellRenderer(renderMoeda());
            tabela.getColumnModel().getColumn(3).setCellRenderer(renderDisponibilidade(
                    lin -> lin < modelo.dados.size() ? cat.disponivelHoje(modelo.dados.get(lin)) : 1));
            tabela.getColumnModel().getColumn(4).setCellRenderer(renderSituacao());
            tabela.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting() || carregando) return;
                int i = tabela.getSelectedRow();
                Catalogo.Item novo = i >= 0 && i < modelo.dados.size() ? modelo.dados.get(i) : null;
                if (novo != sel && alterado() && !descartarAlteracoes(this)) { restaurarSelecao(tabela, modelo.dados.indexOf(sel), b -> carregando = b); return; }
                preencher(novo);
            });
            JPanel kpis = new JPanel(new GridLayout(1, 4, 8, 0));
            kpis.setOpaque(false);
            kpis.add(miniKpi("PRODUTOS", kpiTotal, Tema.TEXTO));
            kpis.add(miniKpi("ATIVOS", kpiAtivos, Tema.PRIMARIA_ESCURA));
            kpis.add(miniKpi("EM ESTOQUE", kpiEstoque, Tema.SUCESSO));
            kpis.add(miniKpi("INDISPONÍVEIS", kpiIndisp, Tema.ERRO));
            JPanel mioloLista = new JPanel(new BorderLayout(0, 10));
            mioloLista.setOpaque(false);
            mioloLista.add(kpis, BorderLayout.NORTH);
            mioloLista.add(rolagem(tabela), BorderLayout.CENTER);
            JPanel lista = Ui.caixa("PRODUTOS", mioloLista);
            lista.setMinimumSize(new Dimension(320, 200));

            TelaPrincipal.estilizarCombo(cbCategoria);
            cbCategoria.setPreferredSize(new Dimension(100, Tema.ALTURA));
            salvar.addActionListener(e -> salvar());
            inativar.addActionListener(e -> alternar());
            Runnable limparAoEditar = () -> { if (!carregando) limparMensagem(msg); };
            for (TelaPrincipal.Campo c : new TelaPrincipal.Campo[]{tfNome, tfCor, tfPreco, tfTotal, tfIndisp}) {
                c.getDocument().addDocumentListener(Ui.ouvinte(limparAoEditar));
            }
            cbCategoria.addActionListener(e -> limparAoEditar.run());
            JPanel form = coluna(Ui.bloco("Nome", tfNome), Ui.bloco("Cor / Material / Personagem", tfCor),
                    linhaDupla(Ui.bloco("Valor (R$)", tfPreco), Ui.bloco("Categoria", cbCategoria)),
                    linhaDupla(Ui.bloco("Estoque total", tfTotal), Ui.bloco("Indisponíveis", tfIndisp)),
                    info, botoesForm(salvar, inativar), msg);
            JPanel lateral = Ui.caixa("DETALHE DO PRODUTO", rolagemSemBorda(form));
            lateral.setPreferredSize(new Dimension(350, 100));
            lateral.setMinimumSize(new Dimension(300, 200));
            add(Ui.divisor(lista, lateral, 0.58), BorderLayout.CENTER);
            preencher(null);
        }

        void recarregar(String q) {
            Catalogo.Item antes = sel;
            carregando = true;
            int i;
            try {
                modelo.dados.clear();
                int nAtivos = 0, totEstoque = 0, totIndisp = 0;
                for (Catalogo.Item p : Catalogo.produtos()) {
                    if (q.isEmpty() || (p.nome + " " + p.cor + " " + (p.categoria == null ? "" : p.categoria.nome)).toLowerCase().contains(q)) {
                        modelo.dados.add(p);
                        if (p.ativo) nAtivos++;
                        totEstoque += p.estoque;
                        totIndisp += p.indisponivel;
                    }
                }
                kpiTotal.setText(String.valueOf(modelo.dados.size()));
                kpiAtivos.setText(String.valueOf(nAtivos));
                kpiEstoque.setText(String.valueOf(totEstoque));
                kpiIndisp.setText(String.valueOf(totIndisp));
                modelo.fireTableDataChanged();
                i = modelo.dados.indexOf(antes);
                if (i >= 0) tabela.setRowSelectionInterval(i, i);
            } finally {
                carregando = false;
            }
            if (antes != null && i >= 0) rotuloBotoes(antes);
            categoriasAtivas();
        }

        /** Seleciona o produto na lista e mostra o detalhe (estoque total e indisponíveis). */
        void selecionar(Catalogo.Item p) {
            if (p != sel && alterado() && !descartarAlteracoes(this)) return;
            recarregar("");
            int i = modelo.dados.indexOf(p);
            if (i < 0) return;
            carregando = true;                                    // já confirmado acima: o listener não pergunta de novo
            try {
                tabela.setRowSelectionInterval(i, i);
            } finally {
                carregando = false;
            }
            tabela.scrollRectToVisible(tabela.getCellRect(i, 0, true));
            preencher(p);
        }

        void categoriasAtivas() {
            Object atual = cbCategoria.getSelectedItem();
            cbCategoria.removeAllItems();
            for (Catalogo.Categoria c : Catalogo.CATEGORIAS) if (c.ativo || (sel != null && sel.categoria == c)) cbCategoria.addItem(c);
            if (atual != null) cbCategoria.setSelectedItem(atual);
        }

        void novo() {
            if (alterado() && !descartarAlteracoes(this)) return;
            carregando = true;
            try { tabela.clearSelection(); } finally { carregando = false; }
            preencher(null);
            tfNome.requestFocusInWindow();
        }

        void preencher(Catalogo.Item p) {
            carregando = true;
            try {
                sel = p;
                categoriasAtivas();
                limparMensagem(msg);
                if (p == null) {
                    tfNome.setText(""); tfCor.setText(""); tfPreco.setText(""); tfTotal.setText(""); tfIndisp.setText("0");
                    if (cbCategoria.getItemCount() > 0) cbCategoria.setSelectedIndex(0);
                    info.setText(" ");
                    inativar.setVisible(false);
                    atualizarBarraBotoes(inativar);
                } else {
                    tfNome.setText(p.nome); tfCor.setText(p.cor); tfPreco.setText(Ui.numero(p.preco));
                    tfTotal.setText(String.valueOf(p.estoque)); tfIndisp.setText(String.valueOf(p.indisponivel));
                    cbCategoria.setSelectedItem(p.categoria);
                    info.setText("Livres hoje: " + cat.disponivelHoje(p) + " · utilizáveis: " + p.estoqueUtil());
                    rotuloBotoes(p);
                }
                retrato = estadoForm();
            } finally {
                carregando = false;
            }
        }

        void rotuloBotoes(Catalogo.Item p) {
            inativar.setVisible(true);
            inativar.setText(p.ativo ? "Excluir" : "Reativar");
            atualizarBarraBotoes(inativar);
        }

        void salvar() {
            try {
                boolean novo = sel == null;
                int total = inteiro(tfTotal.getText());
                int indisp = tfIndisp.getText().trim().isEmpty() ? 0 : inteiro(tfIndisp.getText());
                Catalogo.Item p = cat.salvarProduto(sel, tfNome.getText(), tfCor.getText(), (Catalogo.Categoria) cbCategoria.getSelectedItem(),
                        TelaPrincipal.lerValor(tfPreco.getText()), total, indisp);
                recarregar(busca.getText().trim().toLowerCase());
                int i = modelo.dados.indexOf(p);
                if (i >= 0) {
                    carregando = true;
                    try { tabela.setRowSelectionInterval(i, i); } finally { carregando = false; }
                }
                preencher(p);
                mostrarMensagem(msg, novo ? Mensagens.MSG001 : Mensagens.MSG004, false);
            } catch (RegraNegocioException | dao.RepositorioException e) {
                mostrarMensagem(msg, e.getMessage(), true);
            }
        }

        void alternar() {
            if (sel == null) return;
            try {
                if (sel.ativo) {                                         // UC08 FA02: excluir ou desativar
                    if (!confirmarExclusao(this, sel.nome, cat.temVinculos(sel))) return;
                    String m = cat.excluirOuDesativar(sel);
                    Catalogo.Item antes = sel;
                    recarregar(busca.getText().trim().toLowerCase());
                    preencher(Catalogo.ITENS.contains(antes) ? antes : null);
                    mostrarMensagem(msg, m, false);
                    return;
                }
                cat.alternarAtivo(sel);
                preencher(sel);
                mostrarMensagem(msg, "Produto reativado. (Indisponibilidade por dano não muda sozinha.)", false);
            } catch (RegraNegocioException | dao.RepositorioException e) {
                mostrarMensagem(msg, e.getMessage(), true);
            }
        }
    }

    /** Confirmação do "Excluir": avisa se, por ter vínculos, o cadastro será desativado em vez de apagado. */
    private static boolean confirmarExclusao(Component pai, String nome, boolean vinculos) {
        String txt = "Excluir \"" + nome + "\"?\n" + (vinculos
                ? "Ele possui vínculos (orçamentos, locações ou outros cadastros): não será apagado, e sim DESATIVADO."
                : "Ele não possui vínculos: será excluído.");
        return JOptionPane.showOptionDialog(pai, txt, "Excluir cadastro", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new Object[]{"Excluir", "Cancelar"}, "Cancelar") == 0;
    }

    /** Há algo digitado e não salvo em alguma aba do Catálogo? */
    boolean temAlteracoes() {
        return produtos.alterado() || pacotes.alterado() || temas.alterado() || categorias.alterado() || servicos.alterado();
    }

    /** Mesma pergunta da ficha de Clientes, para trocar de item sem salvar. */
    private static boolean descartarAlteracoes(Component pai) {
        return JOptionPane.showOptionDialog(pai, "Há alterações não salvas neste cadastro.\nDeseja descartá-las?",
                "Alterações não salvas", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new Object[]{"Descartar", "Continuar editando"}, "Continuar editando") == 0;
    }

    /** Volta a seleção da tabela para a linha do item em edição, sem disparar o listener. */
    private static void restaurarSelecao(JTable tabela, int linha, java.util.function.Consumer<Boolean> carregando) {
        carregando.accept(true);
        try {
            if (linha >= 0) tabela.setRowSelectionInterval(linha, linha);
            else tabela.clearSelection();
        } finally {
            carregando.accept(false);
        }
    }

    private static int inteiro(String t) {
        try { return Integer.parseInt(t.trim()); } catch (NumberFormatException e) { return -1; }
    }

    // ====================================================================================
    //  Aba PACOTES (UC12)
    // ====================================================================================
    private class AbaPacotes extends JPanel {
        final Modelo<Catalogo.Item> modelo = new Modelo<>(new String[]{"Nome", "Tema", "Preço", "Disp.", "Situação"},
                p -> new Object[]{p.nome, p.tema == null ? "-" : p.tema.nome, TelaPrincipal.moeda(p.preco),
                        String.valueOf(cat.disponivelHoje(p)), situacao(p.ativo)});
        final JTable tabela = tabelaResponsiva(modelo);
        final JLabel kpiTotal = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final JLabel kpiAtivos = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final JLabel kpiDisp = TelaPrincipal.rotulo("0", Font.BOLD, 17);
        final TelaPrincipal.Campo tfNome = campo("Nome do pacote"), tfDesc = campo("Descrição (opcional)"), tfPreco = campo("Preço do pacote (R$)"),
                tfQtd = campo("Qtd");
        final JComboBox<Catalogo.Tema> cbTema = new JComboBox<>();
        final JComboBox<Catalogo.Item> cbProduto = new JComboBox<>();
        final Map<Catalogo.Item, Integer> comp = new LinkedHashMap<>();
        final List<Catalogo.Item> compLista = new ArrayList<>();
        final AbstractTableModel modeloComp = new AbstractTableModel() {
            public int getRowCount() { return compLista.size(); }
            public int getColumnCount() { return 2; }
            @Override public String getColumnName(int c) { return c == 0 ? "Produto" : "Qtd"; }
            public Object getValueAt(int r, int c) { Catalogo.Item p = compLista.get(r); return c == 0 ? p.nome : comp.get(p); }
        };
        final JTable tabelaComp = new JTable(modeloComp);
        final JTextArea msg = criarMensagem();
        final JButton salvar = Ui.botaoPreto("Salvar", 13), inativar = TelaPrincipal.botaoCinza("Inativar", 13);
        Catalogo.Item sel;
        boolean carregando;
        String retrato = "";            // estado do formulário logo após preencher (para saber se foi alterado)

        String estadoForm() {
            return tfNome.getText() + '\u0001' + tfDesc.getText() + '\u0001' + tfPreco.getText() + '\u0001'
                    + cbTema.getSelectedItem() + '\u0001' + comp;
        }

        boolean alterado() { return !estadoForm().equals(retrato); }

        AbaPacotes() {
            super(new BorderLayout());
            setOpaque(false);
            configurarColunas(tabela, new int[]{150, 105, 86, 62, 92}, new int[]{200, 130, 96, 70, 100});
            tabela.getColumnModel().getColumn(0).setCellRenderer(renderNome());
            tabela.getColumnModel().getColumn(2).setCellRenderer(renderMoeda());
            tabela.getColumnModel().getColumn(3).setCellRenderer(renderDisponibilidade(
                    lin -> lin < modelo.dados.size() ? cat.disponivelHoje(modelo.dados.get(lin)) : 1));
            tabela.getColumnModel().getColumn(4).setCellRenderer(renderSituacao());
            tabela.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting() || carregando) return;
                int i = tabela.getSelectedRow();
                Catalogo.Item novo = i >= 0 && i < modelo.dados.size() ? modelo.dados.get(i) : null;
                if (novo != sel && alterado() && !descartarAlteracoes(this)) { restaurarSelecao(tabela, modelo.dados.indexOf(sel), b -> carregando = b); return; }
                preencher(novo);
            });
            JPanel kpis = new JPanel(new GridLayout(1, 3, 8, 0));
            kpis.setOpaque(false);
            kpis.add(miniKpi("PACOTES", kpiTotal, Tema.TEXTO));
            kpis.add(miniKpi("ATIVOS", kpiAtivos, Tema.PRIMARIA_ESCURA));
            kpis.add(miniKpi("DISPONÍVEIS HOJE", kpiDisp, Tema.SUCESSO));
            JLabel dica = TelaPrincipal.rotulo("<html>Pacotes usam o MESMO estoque dos produtos avulsos; cadastrar um pacote não reserva nada.</html>", Font.PLAIN, 11);
            dica.setForeground(TelaPrincipal.CINZA_TEXTO);
            JPanel esq = new JPanel(new BorderLayout(0, 10));
            esq.setOpaque(false);
            esq.add(kpis, BorderLayout.NORTH);
            esq.add(rolagem(tabela), BorderLayout.CENTER);
            esq.add(dica, BorderLayout.SOUTH);
            JPanel lista = Ui.caixa("PACOTES", esq);
            lista.setMinimumSize(new Dimension(320, 200));

            TelaPrincipal.estilizarCombo(cbTema);
            TelaPrincipal.estilizarCombo(cbProduto);
            cbTema.setPreferredSize(new Dimension(100, Tema.ALTURA));
            cbProduto.setPreferredSize(new Dimension(100, Tema.ALTURA));
            TelaClientes.estilizarTabela(tabelaComp, 12, 4);
            JScrollPane spc = rolagem(tabelaComp);
            spc.setPreferredSize(new Dimension(100, 120));
            tfQtd.setPreferredSize(new Dimension(56, Tema.ALTURA));
            JButton add = TelaPrincipal.botaoCinza("+", 14), rem = TelaPrincipal.botaoCinza("−", 14);
            add.setPreferredSize(new Dimension(44, Tema.ALTURA));
            rem.setPreferredSize(new Dimension(44, Tema.ALTURA));
            add.setToolTipText("Adicionar o produto ao pacote");
            rem.setToolTipText("Remover o produto selecionado");
            add.addActionListener(e -> adicionarComp());
            rem.addActionListener(e -> {
                int i = tabelaComp.getSelectedRow();
                if (i >= 0 && i < compLista.size()) { comp.remove(compLista.remove(i)); modeloComp.fireTableDataChanged(); }
            });
            JPanel linhaAdd = new JPanel(new BorderLayout(6, 0));
            linhaAdd.setOpaque(false);
            linhaAdd.add(cbProduto, BorderLayout.CENTER);
            JPanel dirAdd = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            dirAdd.setOpaque(false);
            dirAdd.add(tfQtd);
            dirAdd.add(add);
            dirAdd.add(rem);
            linhaAdd.add(dirAdd, BorderLayout.EAST);
            salvar.addActionListener(e -> salvar());
            inativar.addActionListener(e -> alternar());
            Runnable limparAoEditar = () -> { if (!carregando) limparMensagem(msg); };
            for (TelaPrincipal.Campo c : new TelaPrincipal.Campo[]{tfNome, tfDesc, tfPreco, tfQtd}) {
                c.getDocument().addDocumentListener(Ui.ouvinte(limparAoEditar));
            }
            cbTema.addActionListener(e -> limparAoEditar.run());
            JPanel form = coluna(Ui.bloco("Nome", tfNome), Ui.bloco("Descrição", tfDesc),
                    linhaDupla(Ui.bloco("Tema", cbTema), Ui.bloco("Preço (R$)", tfPreco)),
                    TelaPrincipal.rotulo("Composição (produtos e quantidades)", Font.BOLD, 11), spc, linhaAdd,
                    botoesForm(salvar, inativar), msg);
            JPanel lateral = Ui.caixa("DETALHE DO PACOTE", rolagemSemBorda(form));
            lateral.setPreferredSize(new Dimension(380, 100));
            lateral.setMinimumSize(new Dimension(330, 200));
            add(Ui.divisor(lista, lateral, 0.54), BorderLayout.CENTER);
            preencher(null);
        }

        void recarregar(String q) {
            Catalogo.Item antes = sel;
            carregando = true;
            try {
                modelo.dados.clear();
                int nAtivos = 0, nDisp = 0;
                for (Catalogo.Item p : Catalogo.pacotes()) {
                    if (q.isEmpty() || (p.nome + " " + p.composicao() + " " + (p.tema == null ? "" : p.tema.nome)).toLowerCase().contains(q)) {
                        modelo.dados.add(p);
                        if (p.ativo) nAtivos++;
                        if (p.ativo && cat.disponivelHoje(p) > 0) nDisp++;
                    }
                }
                kpiTotal.setText(String.valueOf(modelo.dados.size()));
                kpiAtivos.setText(String.valueOf(nAtivos));
                kpiDisp.setText(String.valueOf(nDisp));
                modelo.fireTableDataChanged();
                int i = modelo.dados.indexOf(antes);
                if (i >= 0) tabela.setRowSelectionInterval(i, i);
            } finally {
                carregando = false;
            }
            opcoes();
        }

        /** Atualiza as caixas de escolha (temas e produtos ativos). */
        void opcoes() {
            Object t = cbTema.getSelectedItem(), pr = cbProduto.getSelectedItem();
            cbTema.removeAllItems();
            cbTema.addItem(SEM_TEMA);
            for (Catalogo.Tema x : Catalogo.TEMAS) if (x.ativo || (sel != null && sel.tema == x)) cbTema.addItem(x);
            if (t != null) cbTema.setSelectedItem(t);
            cbProduto.removeAllItems();
            for (Catalogo.Item p : Catalogo.produtos()) if (p.ativo) cbProduto.addItem(p);
            if (pr != null) cbProduto.setSelectedItem(pr);
        }

        void novo() {
            if (alterado() && !descartarAlteracoes(this)) return;
            carregando = true;
            try { tabela.clearSelection(); } finally { carregando = false; }
            preencher(null);
            tfNome.requestFocusInWindow();
        }

        void preencher(Catalogo.Item p) {
            carregando = true;
            try {
                sel = p;
                opcoes();
                limparMensagem(msg);
                comp.clear();
                compLista.clear();
                tfQtd.setText("1");
                if (p == null) {
                    tfNome.setText(""); tfDesc.setText(""); tfPreco.setText("");
                    cbTema.setSelectedItem(SEM_TEMA);
                    inativar.setVisible(false);
                } else {
                    tfNome.setText(p.nome); tfDesc.setText(p.descricao); tfPreco.setText(Ui.numero(p.preco));
                    cbTema.setSelectedItem(p.tema == null ? SEM_TEMA : p.tema);
                    comp.putAll(p.componentes);
                    compLista.addAll(p.componentes.keySet());
                    inativar.setVisible(true);
                    inativar.setText(p.ativo ? "Excluir" : "Reativar");
                }
                atualizarBarraBotoes(inativar);
                modeloComp.fireTableDataChanged();
                retrato = estadoForm();
            } finally {
                carregando = false;
            }
        }

        void adicionarComp() {
            Catalogo.Item p = (Catalogo.Item) cbProduto.getSelectedItem();
            int q = inteiro(tfQtd.getText());
            if (p == null || q <= 0) { mostrarMensagem(msg, Mensagens.MSG011, true); return; }
            if (!comp.containsKey(p)) compLista.add(p);
            comp.merge(p, q, Integer::sum);
            modeloComp.fireTableDataChanged();
            limparMensagem(msg);
        }

        void salvar() {
            try {
                boolean novo = sel == null;
                Catalogo.Tema t = (Catalogo.Tema) cbTema.getSelectedItem();
                Catalogo.Item p = cat.salvarPacote(sel, tfNome.getText(), tfDesc.getText(), t == SEM_TEMA ? null : t,
                        TelaPrincipal.lerValor(tfPreco.getText()), new LinkedHashMap<>(comp));
                recarregar(busca.getText().trim().toLowerCase());
                int i = modelo.dados.indexOf(p);
                if (i >= 0) {
                    carregando = true;
                    try { tabela.setRowSelectionInterval(i, i); } finally { carregando = false; }
                }
                preencher(p);
                mostrarMensagem(msg, novo ? Mensagens.MSG001 : Mensagens.MSG004, false);
            } catch (RegraNegocioException | dao.RepositorioException e) {
                mostrarMensagem(msg, e.getMessage(), true);
            }
        }

        void alternar() {
            if (sel == null) return;
            try {
                if (sel.ativo) {                                         // UC12: excluir ou desativar
                    if (!confirmarExclusao(this, sel.nome, cat.temVinculos(sel))) return;
                    String m = cat.excluirOuDesativar(sel);
                    Catalogo.Item antes = sel;
                    recarregar(busca.getText().trim().toLowerCase());
                    preencher(Catalogo.ITENS.contains(antes) ? antes : null);
                    mostrarMensagem(msg, m, false);
                    return;
                }
                cat.alternarAtivo(sel);
                preencher(sel);
                mostrarMensagem(msg, "Pacote reativado.", false);
            } catch (RegraNegocioException | dao.RepositorioException e) {
                mostrarMensagem(msg, e.getMessage(), true);
            }
        }
    }

    // ====================================================================================
    //  Cadastros simples: temas, categorias e serviços (UC09, UC10, UC06)
    // ====================================================================================
    private interface Cadastro {
        List<?> lista();
        String nome(Object o);
        String descricao(Object o);
        boolean ativo(Object o);
        double valor(Object o);
        Object salvar(Object existente, String nome, String descricao, double valor);
    }

    private class PainelSimples extends JPanel {
        final Cadastro cad;
        final boolean temValor;
        final List<Object> dados = new ArrayList<>();
        final AbstractTableModel modelo;
        final JTable tabela;
        final JLabel lblResumo = TelaPrincipal.rotulo(" ", Font.PLAIN, 12);
        final TelaPrincipal.Campo tfNome, tfDesc, tfValor;
        final JTextArea msg = criarMensagem();
        final JButton salvar = Ui.botaoPreto("Salvar", 13), inativar = TelaPrincipal.botaoCinza("Inativar", 13),
                novo = TelaPrincipal.botaoSuave("+ Novo", 13);
        Object sel;
        boolean carregando;
        String retrato = "";            // estado do formulário logo após preencher (para saber se foi alterado)

        String estadoForm() { return tfNome.getText() + '\u0001' + tfDesc.getText() + '\u0001' + (temValor ? tfValor.getText() : ""); }

        boolean alterado() { return !estadoForm().equals(retrato); }

        PainelSimples(String titulo, String rotulo, boolean temValor, boolean ladoALado, Cadastro cad) {
            super(new BorderLayout(0, 10));
            this.cad = cad;
            this.temValor = temValor;
            setOpaque(false);
            tfNome = campo("Nome");
            tfDesc = campo("Descrição");
            tfValor = campo("Valor de referência (R$)");
            String[] cols = temValor ? new String[]{"Nome", "Descrição", "Valor", "Situação"} : new String[]{"Nome", "Descrição", "Situação"};
            modelo = new AbstractTableModel() {
                public int getRowCount() { return dados.size(); }
                public int getColumnCount() { return cols.length; }
                @Override public String getColumnName(int c) { return cols[c]; }
                public Object getValueAt(int r, int c) {
                    Object o = dados.get(r);
                    if (c == 0) return cad.nome(o);
                    if (c == 1) return cad.descricao(o);
                    if (temValor && c == 2) return TelaPrincipal.moeda(cad.valor(o));
                    return situacao(cad.ativo(o));
                }
            };
            tabela = tabelaResponsiva(modelo);
            if (temValor) {
                configurarColunas(tabela, new int[]{130, 140, 86, 92}, new int[]{170, 210, 98, 100});
                tabela.getColumnModel().getColumn(2).setCellRenderer(renderMoeda());
                tabela.getColumnModel().getColumn(3).setCellRenderer(renderSituacao());
            } else {
                configurarColunas(tabela, new int[]{120, 130, 90}, new int[]{150, 190, 98});
                tabela.getColumnModel().getColumn(2).setCellRenderer(renderSituacao());
            }
            tabela.getColumnModel().getColumn(0).setCellRenderer(renderNome());
            lblResumo.setForeground(Tema.TEXTO_SUAVE);
            tabela.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting() || carregando) return;
                int i = tabela.getSelectedRow();
                Object novo = i >= 0 && i < dados.size() ? dados.get(i) : null;
                if (novo != sel && alterado() && !descartarAlteracoes(this)) { restaurarSelecao(tabela, dados.indexOf(sel), b -> carregando = b); return; }
                preencher(novo);
            });
            novo.addActionListener(e -> novo());
            salvar.addActionListener(e -> salvar());
            inativar.addActionListener(e -> alternar());
            Runnable limparAoEditar = () -> { if (!carregando) limparMensagem(msg); };
            for (TelaPrincipal.Campo c : new TelaPrincipal.Campo[]{tfNome, tfDesc, tfValor}) {
                c.getDocument().addDocumentListener(Ui.ouvinte(limparAoEditar));
            }

            List<JComponent> form = new ArrayList<>();
            form.add(Ui.bloco(rotulo, tfNome));
            form.add(Ui.bloco("Descrição", tfDesc));
            if (temValor) form.add(Ui.bloco("Valor de referência (R$)", tfValor));
            form.add(ladoALado ? botoesForm(salvar, inativar) : botoesForm(novo, salvar, inativar));
            form.add(msg);
            JPanel f = coluna(form.toArray(new JComponent[0]));

            JPanel blocoTabela = new JPanel(new BorderLayout(0, 6));
            blocoTabela.setOpaque(false);
            blocoTabela.add(lblResumo, BorderLayout.NORTH);
            blocoTabela.add(rolagem(tabela), BorderLayout.CENTER);

            if (ladoALado) {
                JPanel lista = Ui.caixa(titulo, blocoTabela);
                lista.setMinimumSize(new Dimension(320, 200));
                JPanel lateral = Ui.caixa("DETALHE DO " + rotulo.toUpperCase(), rolagemSemBorda(f));
                lateral.setPreferredSize(new Dimension(350, 100));
                lateral.setMinimumSize(new Dimension(300, 200));
                add(Ui.divisor(lista, lateral, 0.58), BorderLayout.CENTER);
            } else {
                blocoTabela.setMinimumSize(new Dimension(200, 130));
                JPanel meio = new JPanel(new BorderLayout(0, 10));
                meio.setOpaque(false);
                meio.add(blocoTabela, BorderLayout.CENTER);
                meio.add(f, BorderLayout.SOUTH);
                add(Ui.caixa(titulo, meio), BorderLayout.CENTER);
            }
            preencher(null);
        }

        void recarregar(String q) {
            Object antes = sel;
            carregando = true;
            try {
                dados.clear();
                int nAtivos = 0;
                for (Object o : cad.lista()) {
                    if (q.isEmpty() || (cad.nome(o) + " " + cad.descricao(o)).toLowerCase().contains(q)) {
                        dados.add(o);
                        if (cad.ativo(o)) nAtivos++;
                    }
                }
                lblResumo.setText(dados.size() + " registro(s) · " + nAtivos + " ativo(s)");
                modelo.fireTableDataChanged();
                int i = dados.indexOf(antes);
                if (i >= 0) tabela.setRowSelectionInterval(i, i);
            } finally {
                carregando = false;
            }
        }

        void novo() {
            if (alterado() && !descartarAlteracoes(this)) return;
            carregando = true;
            try { tabela.clearSelection(); } finally { carregando = false; }
            preencher(null);
            tfNome.requestFocusInWindow();
        }

        void preencher(Object o) {
            carregando = true;
            try {
                sel = o;
                limparMensagem(msg);
                if (o == null) { tfNome.setText(""); tfDesc.setText(""); tfValor.setText(""); inativar.setVisible(false); }
                else {
                    tfNome.setText(cad.nome(o)); tfDesc.setText(cad.descricao(o)); tfValor.setText(Ui.numero(cad.valor(o)));
                    inativar.setVisible(true);
                    inativar.setText(cad.ativo(o) ? "Excluir" : "Reativar");
                }
                atualizarBarraBotoes(inativar);
                retrato = estadoForm();
            } finally {
                carregando = false;
            }
        }

        void salvar() {
            try {
                boolean ehNovo = sel == null;
                double v = temValor ? TelaPrincipal.lerValor(tfValor.getText()) : 0;
                if (temValor && tfValor.getText().trim().isEmpty()) v = 0;
                Object o = cad.salvar(sel, tfNome.getText(), tfDesc.getText(), v);
                recarregar(busca.getText().trim().toLowerCase());
                int i = dados.indexOf(o);
                if (i >= 0) {
                    carregando = true;
                    try { tabela.setRowSelectionInterval(i, i); } finally { carregando = false; }
                }
                preencher(o);
                mostrarMensagem(msg, ehNovo ? Mensagens.MSG001 : Mensagens.MSG004, false);
            } catch (RegraNegocioException | dao.RepositorioException e) {
                mostrarMensagem(msg, e.getMessage(), true);
            }
        }

        void alternar() {
            if (sel == null) return;
            try {
                if (cad.ativo(sel)) {                                    // UC06/UC09/UC10 FA02: excluir ou desativar
                    if (!confirmarExclusao(this, cad.nome(sel), cat.temVinculos(sel))) return;
                    String m = cat.excluirOuDesativar(sel);
                    Object antes = sel;
                    recarregar(busca.getText().trim().toLowerCase());
                    preencher(cad.lista().contains(antes) ? antes : null);
                    mostrarMensagem(msg, m, false);
                    return;
                }
                cat.alternarAtivo(sel);
                preencher(sel);
                mostrarMensagem(msg, "Cadastro reativado.", false);
            } catch (RegraNegocioException | dao.RepositorioException e) {
                mostrarMensagem(msg, e.getMessage(), true);
            }
        }
    }
}
