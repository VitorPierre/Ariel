package view;

import controller.PainelController;
import model.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * VIEW: tela "Locações" com navegação em duas páginas (CardLayout):
 *  - LISTA: todas as locações em largura total, com KPIs rápidos, busca, filtro e selos visuais.
 *  - DETALHE: JPanel dedicado aberto ao clicar em qualquer locação, com visual estruturado e ações agrupadas.
 * Não tem regra de negócio: tudo que decide vem do PainelController.
 */
public class TelaLocacoes extends JPanel {

    private static final String[] FILTROS = {"Todas", "Orçamento", "Locado", "Devolvido", "Com saldo pendente"};

    private final TelaPrincipal app;
    private final PainelController ctrl;
    private final List<Locacao> visiveis = new ArrayList<>();
    private final CardLayout cartas = new CardLayout();

    // ----- página lista -----
    private final TelaPrincipal.Campo busca = new TelaPrincipal.Campo("Buscar por cliente, código ou produto", 12);
    private final JComboBox<String> filtro = new JComboBox<>(FILTROS);
    private final JLabel kpiTotal = TelaPrincipal.rotulo("0", Font.BOLD, 22);
    private final JLabel kpiLocadas = TelaPrincipal.rotulo("0", Font.BOLD, 22);
    private final JLabel kpiConfirmadas = TelaPrincipal.rotulo("0", Font.BOLD, 22);
    private final JLabel kpiReceber = TelaPrincipal.rotulo("R$ 0,00", Font.BOLD, 22);
    private final ModeloLocacoes modelo = new ModeloLocacoes();
    private final JTable tabela = new JTable(modelo) {
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getPreferredSize().width < getParent().getWidth();
        }
    };

    // ----- página detalhe -----
    private final JLabel lblTituloDetalhe = TelaPrincipal.rotulo("Detalhe da locação", Font.BOLD, 24);
    private final JEditorPane detalhe = new JEditorPane("text/html", "");
    private final JButton btnPagar = TelaPrincipal.botaoPrimario("Quitar saldo", 12);
    private final JButton btnRetirar = TelaPrincipal.botaoCinza("Registrar retirada", 12);
    private final JButton btnDevolver = TelaPrincipal.botaoCinza("Devolução", 12);
    private final JButton btnExcluir = TelaPrincipal.botaoNeutro("Excluir do painel", 12);
    private final JButton btnContrato = TelaPrincipal.botaoCinza("Contrato PDF", 12);
    private final JButton btnRecibo = TelaPrincipal.botaoCinza("Recibo PDF", 12);
    private final JButton btnServico = TelaPrincipal.botaoSuave("+ Serviço", 12);
    private final JButton btnTerceiro = TelaPrincipal.botaoSuave("Autorizar terceiro", 12);
    private JLabel lblGrupoGestao;

    private Locacao locacaoAtual;
    private boolean atualizando = false;

    public TelaLocacoes(TelaPrincipal app, PainelController ctrl) {
        super();
        setLayout(cartas);
        this.app = app;
        this.ctrl = ctrl;
        setBackground(Tema.FUNDO);

        add(criarPaginaLista(), "lista");
        add(criarPaginaDetalhe(), "detalhe");
        cartas.show(this, "lista");

        atualizar();
    }

    // ====================================================================================
    //  PÁGINA 1: LISTA DE TODAS AS LOCAÇÕES
    // ====================================================================================
    private JComponent criarPaginaLista() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(Tema.FUNDO);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        // ----- cabeçalho: título, busca e filtro -----
        JPanel cab = new JPanel(new BorderLayout(12, 6));
        cab.setOpaque(false);
        cab.add(TelaPrincipal.rotulo("Locações", Font.BOLD, 30), BorderLayout.WEST);

        JPanel dir = new JPanel(new Ui.WrapLayout(FlowLayout.RIGHT, 10, 4));
        dir.setOpaque(false);
        busca.setPreferredSize(new Dimension(250, Tema.ALTURA));
        busca.getDocument().addDocumentListener(Ui.ouvinte(this::atualizar));
        dir.add(busca);
        TelaPrincipal.estilizarCombo(filtro);
        filtro.setPreferredSize(new Dimension(180, Tema.ALTURA));
        filtro.addActionListener(e -> atualizar());
        dir.add(filtro);
        cab.add(dir, BorderLayout.CENTER);

        // ----- KPIs rápidos -----
        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(cardKpi("LOCAÇÕES LISTADAS", kpiTotal, Tema.TEXTO));
        kpis.add(cardKpi("EM ANDAMENTO (LOCADO)", kpiLocadas, Tema.LOCADO));
        kpis.add(cardKpi("RESERVAS CONFIRMADAS", kpiConfirmadas, Tema.PRIMARIA_ESCURA));
        kpis.add(cardKpi("SALDO A RECEBER", kpiReceber, Tema.PRIMARIA));

        JPanel topo = new JPanel(new BorderLayout(0, 14));
        topo.setOpaque(false);
        topo.add(cab, BorderLayout.NORTH);
        topo.add(kpis, BorderLayout.SOUTH);
        p.add(topo, BorderLayout.NORTH);

        // ----- tabela em largura total -----
        TelaClientes.estilizarTabela(tabela, 12, 6);
        tabela.setFillsViewportHeight(true);
        int[] minLarg = {68, 160, 104, 96, 96, 98, 98, 175};
        int[] prefLarg = {76, 210, 114, 104, 104, 110, 110, 210};
        for (int i = 0; i < minLarg.length; i++) {
            TableColumn col = tabela.getColumnModel().getColumn(i);
            col.setMinWidth(minLarg[i]);
            col.setPreferredWidth(prefLarg[i]);
        }
        // coluna Etapa com selo visual
        tabela.getColumnModel().getColumn(2).setCellRenderer((t, v, sel, foco, lin, col) -> {
            JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            cell.setBackground(TelaClientes.corLinha(t, sel, lin));
            String txt = String.valueOf(v);
            Tema.Selo selo = "Locado".equals(txt) ? Tema.Selo.urgente(txt)
                    : "Orçamento".equals(txt) ? Tema.Selo.normal(txt)
                    : Tema.Selo.neutro(txt);
            cell.add(selo);
            return cell;
        });
        // coluna Saldo destacada quando > 0
        tabela.getColumnModel().getColumn(6).setCellRenderer((t, v, sel, foco, lin, col) -> {
            JLabel l = TelaPrincipal.rotulo(String.valueOf(v), Font.BOLD, 13);
            l.setOpaque(true);
            l.setBackground(TelaClientes.corLinha(t, sel, lin));
            l.setBorder(new EmptyBorder(0, TelaClientes.RECUO_TABELA, 0, TelaClientes.RECUO_TABELA));
            boolean pendente = lin < visiveis.size() && visiveis.get(lin).saldo() > 0.005;
            l.setForeground(pendente ? Tema.PRIMARIA : Tema.SUCESSO);
            return l;
        });
        // coluna Situação com selo visual
        tabela.getColumnModel().getColumn(7).setCellRenderer((t, v, sel, foco, lin, col) -> {
            JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            cell.setBackground(TelaClientes.corLinha(t, sel, lin));
            String txt = String.valueOf(v);
            boolean urg = lin < visiveis.size() && ctrl.urgente(visiveis.get(lin));
            Tema.Selo selo = urg ? Tema.Selo.urgente(txt)
                    : (txt.startsWith("Quitado") || txt.startsWith("Finalizada")) ? Tema.Selo.neutro(txt)
                    : Tema.Selo.normal(txt);
            cell.add(selo);
            return cell;
        });

        // clicar em uma locação abre o novo JPanel de detalhe
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                int linha = tabela.rowAtPoint(e.getPoint());
                if (linha >= 0 && linha < visiveis.size()) {
                    abrirDetalhe(visiveis.get(linha));
                }
            }
        });

        JScrollPane rolagem = Ui.rolagem(tabela);
        rolagem.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        p.add(Ui.secao(rolagem), BorderLayout.CENTER);

        JLabel dica = TelaPrincipal.rotulo("Clique em qualquer locação da lista para abrir o painel de detalhes e ações.", Font.PLAIN, 12);
        dica.setForeground(Tema.TEXTO_SUAVE);
        p.add(dica, BorderLayout.SOUTH);
        return p;
    }

    private static JPanel cardKpi(String titulo, JLabel valor, Color corValor) {
        Tema.Painel card = new Tema.Painel(new BorderLayout(0, 4), Tema.SUPERFICIE, Tema.BORDA_SECAO, Tema.RAIO_CAIXA);
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel t = TelaPrincipal.rotulo(titulo, Font.BOLD, 11);
        t.setForeground(Tema.TEXTO_SUAVE);
        valor.setForeground(corValor);
        card.add(t, BorderLayout.NORTH);
        card.add(valor, BorderLayout.CENTER);
        return card;
    }

    // ====================================================================================
    //  PÁGINA 2: NOVO JPANEL DE DETALHE DA LOCAÇÃO
    // ====================================================================================
    private JComponent criarPaginaDetalhe() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(Tema.FUNDO);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        // ----- cabeçalho com botão Voltar -----
        JPanel cab = new JPanel(new BorderLayout(14, 6));
        cab.setOpaque(false);
        JButton btnVoltar = TelaPrincipal.botaoCinza("‹ Voltar às locações", 12);
        btnVoltar.addActionListener(e -> voltarParaLista());
        cab.add(btnVoltar, BorderLayout.WEST);
        cab.add(lblTituloDetalhe, BorderLayout.CENTER);
        p.add(cab, BorderLayout.NORTH);

        // ----- área de detalhes estilizada (esquerda) -----
        detalhe.setEditable(false);
        detalhe.setOpaque(true);
        detalhe.setBackground(Tema.SUPERFICIE);
        detalhe.setBorder(new EmptyBorder(6, 8, 12, 8));
        detalhe.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        detalhe.setFont(Tema.fonte(Font.PLAIN, 13));
        JScrollPane rolDet = Ui.rolagem(detalhe);
        rolDet.getVerticalScrollBar().setUnitIncrement(16);
        JPanel caixaDetalhe = Ui.caixa("DETALHE DA LOCAÇÃO", rolDet);
        caixaDetalhe.setMinimumSize(new Dimension(380, 240));

        // ----- painel de ações agrupadas (direita) -----
        btnPagar.addActionListener(e -> { if (locacaoAtual != null) app.pagar(locacaoAtual); });
        btnRetirar.addActionListener(e -> { if (locacaoAtual != null) app.retirar(locacaoAtual); });
        btnDevolver.addActionListener(e -> { if (locacaoAtual != null) app.abrirDevolucao(locacaoAtual); });
        btnExcluir.addActionListener(e -> { if (locacaoAtual != null) app.excluirDoPainel(locacaoAtual); });
        btnContrato.addActionListener(e -> { if (locacaoAtual != null) app.documento(locacaoAtual, false); });
        btnRecibo.addActionListener(e -> { if (locacaoAtual != null) app.documento(locacaoAtual, true); });
        btnServico.addActionListener(e -> { if (locacaoAtual != null) app.adicionarServico(locacaoAtual); });
        btnTerceiro.addActionListener(e -> { if (locacaoAtual != null) app.autorizarTerceiro(locacaoAtual); });

        JPanel acoes = new JPanel();
        acoes.setLayout(new BoxLayout(acoes, BoxLayout.Y_AXIS));
        acoes.setOpaque(false);
        adicionarGrupoAcoes(acoes, "FINANCEIRO E ETAPA", btnPagar, btnRetirar, btnDevolver);
        adicionarGrupoAcoes(acoes, "DOCUMENTOS (PDF)", btnContrato, btnRecibo);
        adicionarGrupoAcoes(acoes, "COMPLEMENTOS", btnServico, btnTerceiro);
        lblGrupoGestao = adicionarGrupoAcoes(acoes, "GESTÃO", btnExcluir);
        acoes.add(Box.createVerticalGlue());

        JScrollPane rolAcoes = new JScrollPane(acoes, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rolAcoes.setBorder(null);
        rolAcoes.setOpaque(false);
        rolAcoes.getViewport().setOpaque(false);
        rolAcoes.getVerticalScrollBar().setUnitIncrement(16);

        JPanel caixaAcoes = Ui.caixa("AÇÕES", rolAcoes);
        caixaAcoes.setPreferredSize(new Dimension(280, 200));
        caixaAcoes.setMinimumSize(new Dimension(240, 200));

        p.add(Ui.divisor(caixaDetalhe, caixaAcoes, 0.72), BorderLayout.CENTER);
        return p;
    }

    private static JLabel adicionarGrupoAcoes(JPanel destino, String titulo, JButton... botoes) {
        JLabel t = TelaPrincipal.rotulo(titulo, Font.BOLD, 11);
        t.setForeground(Tema.TEXTO_SUAVE);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        t.setBorder(new EmptyBorder(destino.getComponentCount() == 0 ? 0 : 12, 0, 6, 0));
        destino.add(t);
        for (JButton b : botoes) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.ALTURA));
            destino.add(b);
            destino.add(Box.createVerticalStrut(8));
        }
        return t;
    }

    private void abrirDetalhe(Locacao l) {
        locacaoAtual = l;
        mostrarDetalhe();
        cartas.show(this, "detalhe");
    }

    boolean noDetalhe() {
        return locacaoAtual != null;
    }

    void voltarParaLista() {
        locacaoAtual = null;
        tabela.clearSelection();
        cartas.show(this, "lista");
    }

    // ====================================================================================
    //  ATUALIZAÇÃO DE DADOS
    // ====================================================================================
    void atualizar() {
        if (atualizando) return;
        atualizando = true;
        try {
            String q = busca.getText().trim().toLowerCase();
            String f = (String) filtro.getSelectedItem();
            visiveis.clear();
            int nLocadas = 0, nConfirmadas = 0;
            double totalReceber = 0;
            for (Locacao l : ctrl.locacoes) {
                if (l.arquivada) continue;
                if (f.equals("Orçamento") && l.etapa != Etapa.ORCAMENTO) continue;
                if (f.equals("Locado") && l.etapa != Etapa.LOCADO) continue;
                if (f.equals("Devolvido") && l.etapa != Etapa.DEVOLVIDO) continue;
                if (f.equals("Com saldo pendente") && !(l.temSaldo() && (l.etapa != Etapa.ORCAMENTO || l.temEntrada()))) continue;
                if (!q.isEmpty()) {
                    StringBuilder it = new StringBuilder();
                    for (Catalogo.Linha li : l.itens) it.append(' ').append(li.item.nome);
                    if (!(l.codigo() + " " + l.cliente.nome + it).toLowerCase().contains(q)) continue;
                }
                visiveis.add(l);
                if (l.etapa == Etapa.LOCADO) nLocadas++;
                else if (l.etapa == Etapa.ORCAMENTO && l.temEntrada()) nConfirmadas++;
                if (l.etapa != Etapa.ORCAMENTO || l.temEntrada()) totalReceber += l.saldo();
            }
            visiveis.sort((a, b) -> a.evento.compareTo(b.evento));
            modelo.fireTableDataChanged();

            kpiTotal.setText(String.valueOf(visiveis.size()));
            kpiLocadas.setText(String.valueOf(nLocadas));
            kpiConfirmadas.setText(String.valueOf(nConfirmadas));
            kpiReceber.setText(TelaPrincipal.moeda(totalReceber));

            if (locacaoAtual != null && (locacaoAtual.arquivada || !ctrl.locacoes.contains(locacaoAtual))) {
                voltarParaLista();
            }
        } finally {
            atualizando = false;
        }
        if (locacaoAtual != null) mostrarDetalhe();
    }

    private void mostrarDetalhe() {
        Locacao l = locacaoAtual;
        boolean tem = l != null;
        boolean admin = PainelController.podeRegistrarPagamento(app.usuario());   // UC07/UC13: só o Administrador
        btnPagar.setEnabled(admin && tem && ctrl.rotuloPagamento(l) != null);
        btnPagar.setText(tem && ctrl.rotuloPagamento(l) != null ? ctrl.rotuloPagamento(l) : "Sem pagamento");
        btnRetirar.setEnabled(tem && l.etapa == Etapa.ORCAMENTO);
        btnRetirar.setText(tem ? l.acaoSaida() : "Registrar retirada");
        btnDevolver.setEnabled(tem && l.etapa == Etapa.LOCADO);
        boolean podeExcluir = tem && l.etapa != Etapa.DEVOLVIDO;
        btnExcluir.setVisible(podeExcluir);
        btnExcluir.setEnabled(podeExcluir);
        if (lblGrupoGestao != null) lblGrupoGestao.setVisible(podeExcluir);
        boolean confirmada = tem && !l.arquivada && (l.etapa != Etapa.ORCAMENTO || l.temEntrada());
        btnContrato.setEnabled(admin && confirmada);
        btnRecibo.setEnabled(admin && tem && !l.pagamentos.isEmpty());
        btnServico.setEnabled(tem && !l.arquivada && l.etapa != Etapa.DEVOLVIDO);
        btnTerceiro.setEnabled(tem && !l.arquivada && l.etapa == Etapa.ORCAMENTO && l.temEntrada());
        if (!tem) return;

        lblTituloDetalhe.setText(l.codigo() + " · " + l.cliente.nome);

        String cTexto     = Tema.hex(Tema.TEXTO);
        String cMedio     = Tema.hex(Tema.TEXTO_MEDIO);
        String cSuave     = Tema.hex(Tema.TEXTO_SUAVE);
        String cPrim      = Tema.hex(Tema.PRIMARIA);
        String cPrimEsc   = Tema.hex(Tema.PRIMARIA_ESCURA);
        String cRosaClaro = Tema.hex(Tema.ROSA_CLARO);
        String cFundo     = Tema.hex(Tema.FUNDO);
        String cBordaSec  = Tema.hex(Tema.BORDA_SECAO);
        String cBordaCar  = Tema.hex(Tema.BORDA_CARTAO);
        String cLinha     = Tema.hex(Tema.LINHA_TABELA);
        String cErro      = Tema.hex(Tema.ERRO);
        String cErroBg    = Tema.hex(Tema.ERRO_BG);
        String cSucesso   = Tema.hex(Tema.SUCESSO);
        String corEtapa   = l.etapa == Etapa.ORCAMENTO ? cPrimEsc : l.etapa == Etapa.LOCADO ? cPrim : cTexto;
        String bgEtapa    = cRosaClaro;
        String aviso = ctrl.aviso(l);
        boolean urgente = ctrl.urgente(l);

        StringBuilder h = new StringBuilder();
        h.append("<html><body style='font-family:Inter,Segoe UI,Sans-Serif; color:").append(cTexto).append("; font-size:13px; margin:0; padding:0;'>");

        // ----- Cabeçalho da locação -----
        h.append("<div style='background:").append(cRosaClaro).append("; border:1px solid ").append(cBordaSec).append("; padding:12px 14px; margin-bottom:12px;'>");
        h.append("<div style='margin-bottom:6px;'>")
         .append("<span style='background:").append(cPrim).append("; color:#FFFFFF; font-weight:bold; font-size:11px; padding:3px 8px;'>")
         .append(esc(l.codigo())).append("</span> ")
         .append("<span style='font-size:16px; font-weight:bold; color:").append(cTexto).append(";'>").append(esc(l.cliente.nome)).append("</span>")
         .append("</div>");
        h.append("<div style='margin-top:6px;'>")
         .append("<span style='background:").append(bgEtapa).append("; color:").append(corEtapa)
         .append("; border:1px solid ").append(cBordaCar).append("; font-weight:bold; font-size:11px; padding:3px 8px;'>")
         .append(esc(l.etapa.nome)).append("</span> &nbsp;")
         .append("<span style='font-weight:bold; font-size:12px; color:").append(urgente ? cErro : cMedio).append(";'>")
         .append(esc(aviso)).append("</span>")
         .append("</div></div>");

        if (!l.autorizadoInadimplentePor.isEmpty()) {
            h.append("<div style='background:").append(cErroBg).append("; border:1px solid ").append(cErro).append("; color:").append(cErro).append("; padding:8px 12px; margin-bottom:12px; font-size:12px;'>")
             .append("<b>Cliente inadimplente:</b> locação autorizada por ").append(esc(l.autorizadoInadimplentePor))
             .append("</div>");
        }

        // ----- Datas e logística -----
        secaoHtml(h, "DATAS E LOGÍSTICA");
        h.append("<table width='100%' cellspacing='0' cellpadding='3' style='font-size:13px; margin-bottom:12px;'>");
        linhaKv(h, l.ehEntrega() ? "Entrega" : "Retirada", l.retirada == null ? "-" : TelaPrincipal.FMT_COMPLETA.format(l.retirada));
        linhaKv(h, "Evento", TelaPrincipal.FMT_COMPLETA.format(l.evento));
        linhaKv(h, "Devolução prevista", l.devolucao == null ? "-" : TelaPrincipal.FMT_COMPLETA.format(l.devolucao));
        if (l.devolvidoEm != null) linhaKv(h, "Devolvido em", TelaPrincipal.FMT_COMPLETA.format(l.devolvidoEm));
        if (!l.retiradoPor.isEmpty()) linhaKv(h, l.ehEntrega() ? "Entregue por" : "Retirado por", l.retiradoPor);
        linhaKv(h, "Modalidade", l.modalidade);
        h.append("</table>");

        // ----- Itens -----
        secaoHtml(h, "ITENS");
        if (l.itens.isEmpty()) {
            h.append("<div style='color:").append(cSuave).append("; font-style:italic; margin-bottom:12px;'>Nenhum item vinculado.</div>");
        } else {
            h.append("<table width='100%' cellspacing='0' cellpadding='4' style='font-size:13px; margin-bottom:12px;'>");
            for (Catalogo.Linha li : l.itens) {
                String desc = li.desconto > 0.005
                        ? " <span style='color:" + cPrimEsc + "; font-size:11px;'>(-" + String.format(TelaPrincipal.PT_BR, "%.1f", li.desconto) + "%)</span>"
                        : "";
                h.append("<tr>")
                 .append("<td style='color:").append(cTexto).append("; border-bottom:1px solid ").append(cLinha).append(";'>")
                 .append("<b style='color:").append(cPrimEsc).append(";'>").append(li.qtd).append("&times;</b> ")
                 .append(esc(li.item.nome)).append(desc).append("</td>")
                 .append("<td align='right' style='font-weight:bold; color:").append(cTexto).append("; border-bottom:1px solid ").append(cLinha).append("; white-space:nowrap;'>")
                 .append(esc(TelaPrincipal.moeda(li.subtotal()))).append("</td>")
                 .append("</tr>");
            }
            h.append("</table>");
        }

        // ----- Serviços -----
        if (!l.servicos.isEmpty()) {
            secaoHtml(h, "SERVIÇOS");
            h.append("<table width='100%' cellspacing='0' cellpadding='4' style='font-size:13px; margin-bottom:12px;'>");
            for (ServicoContratado sc : l.servicos) {
                h.append("<tr>")
                 .append("<td style='color:").append(cTexto).append("; border-bottom:1px solid ").append(cLinha).append(";'>").append(esc(sc.servico.nome)).append("</td>")
                 .append("<td align='right' style='font-weight:bold; color:").append(cTexto).append("; border-bottom:1px solid ").append(cLinha).append(";'>")
                 .append(esc(TelaPrincipal.moeda(sc.valor))).append("</td>")
                 .append("</tr>");
            }
            h.append("</table>");
        }

        // ----- Autorizados a retirar -----
        if (!l.autorizados.isEmpty()) {
            secaoHtml(h, "AUTORIZADOS A RETIRAR");
            h.append("<div style='margin-bottom:12px;'>");
            for (Cliente.Autorizada a : l.autorizados) {
                h.append("<div style='padding:3px 0;'><b>").append(esc(a.nome)).append("</b> ")
                 .append("<span style='color:").append(cSuave).append(";'>(").append(esc(a.documento)).append(")</span></div>");
            }
            h.append("</div>");
        }

        // ----- Documentos -----
        if (!l.documentos.isEmpty() || l.contratoPendente) {
            secaoHtml(h, "DOCUMENTOS");
            h.append("<div style='margin-bottom:12px;'>");
            for (Documento d : l.documentos) {
                h.append("<div style='padding:3px 0;'><b>").append(esc(d.tipo())).append("</b> ")
                 .append("<span style='color:").append(cPrimEsc).append(";'>v").append(d.versao()).append("</span> ")
                 .append("<span style='color:").append(cSuave).append(";'>&middot; ").append(TelaPrincipal.FMT_COMPLETA.format(d.data())).append("</span></div>");
            }
            if (l.contratoPendente) {
                h.append("<div style='background:").append(cErroBg).append("; color:").append(cErro).append("; padding:6px 10px; margin-top:4px; font-size:12px;'>")
                 .append("<b>PENDENTE:</b> falha ao gerar o contrato (use <i>Contrato PDF</i> para tentar de novo).</div>");
            }
            h.append("</div>");
        }

        // ----- Ocorrências -----
        if (!l.ocorrencias.isEmpty()) {
            secaoHtml(h, "OCORRÊNCIAS");
            h.append("<div style='background:").append(cErroBg).append("; border:1px solid ").append(cErro).append("; padding:8px 10px; margin-bottom:12px;'>");
            for (Ocorrencia o : l.ocorrencias) {
                h.append("<div style='padding:2px 0; color:").append(cErro).append(";'>")
                 .append("<b>").append(esc(o.tipo.toString())).append(":</b> ").append(esc(o.descricao))
                 .append(" &mdash; <b>").append(esc(TelaPrincipal.moeda(o.valor))).append("</b></div>");
            }
            h.append("</div>");
        }

        // ----- Pagamentos -----
        secaoHtml(h, "PAGAMENTOS");
        if (l.pagamentos.isEmpty()) {
            h.append("<div style='color:").append(cSuave).append("; font-style:italic; margin-bottom:12px;'>Nenhum pagamento registrado.</div>");
        } else {
            h.append("<table width='100%' cellspacing='0' cellpadding='4' style='font-size:13px; margin-bottom:12px;'>");
            for (Pagamento p : l.pagamentos) {
                h.append("<tr>")
                 .append("<td style='color:").append(cMedio).append("; border-bottom:1px solid ").append(cLinha).append(";'>")
                 .append(TelaPrincipal.FMT_COMPLETA.format(p.data())).append(" &middot; ")
                 .append("<b>").append(esc(p.tipo().nome)).append("</b> &middot; ")
                 .append(esc(p.forma().toString())).append("</td>")
                 .append("<td align='right' style='font-weight:bold; color:").append(cSucesso).append("; border-bottom:1px solid ").append(cLinha).append("; white-space:nowrap;'>")
                 .append(esc(TelaPrincipal.moeda(p.valor()))).append("</td>")
                 .append("</tr>");
            }
            h.append("</table>");
        }

        // ----- Resumo financeiro -----
        double saldo = l.saldo();
        String corSaldo = saldo > 0.005 ? cPrim : cSucesso;
        h.append("<div style='background:").append(cFundo).append("; border:1px solid ").append(cBordaCar).append("; padding:12px 14px; margin-top:4px;'>");
        h.append("<table width='100%' cellspacing='0' cellpadding='3' style='font-size:13px;'>");
        h.append("<tr><td style='color:").append(cSuave).append(";'>Total</td><td align='right' style='font-weight:bold; color:").append(cTexto).append(";'>")
         .append(esc(TelaPrincipal.moeda(l.total()))).append("</td></tr>");
        h.append("<tr><td style='color:").append(cSuave).append(";'>Pago</td><td align='right' style='font-weight:bold; color:").append(cSucesso).append(";'>")
         .append(esc(TelaPrincipal.moeda(l.pago()))).append("</td></tr>");
        h.append("<tr><td style='border-top:1px solid ").append(cBordaSec).append("; padding-top:6px; font-weight:bold; color:").append(cTexto).append("; font-size:14px;'>Saldo</td>")
         .append("<td align='right' style='border-top:1px solid ").append(cBordaSec).append("; padding-top:6px; font-weight:bold; font-size:15px; color:")
         .append(corSaldo).append(";'>").append(esc(TelaPrincipal.moeda(saldo))).append("</td></tr>");
        h.append("</table></div>");

        h.append("</body></html>");
        detalhe.setText(h.toString());
        detalhe.setCaretPosition(0);
    }

    private static void secaoHtml(StringBuilder h, String titulo) {
        h.append("<div style='font-size:11px; font-weight:bold; color:").append(Tema.hex(Tema.PRIMARIA_ESCURA))
         .append("; letter-spacing:1px; border-bottom:1px solid ").append(Tema.hex(Tema.BORDA_SECAO))
         .append("; padding-bottom:4px; margin:10px 0 6px 0;'>")
         .append(titulo).append("</div>");
    }

    private static void linhaKv(StringBuilder h, String chave, String valor) {
        h.append("<tr><td style='color:").append(Tema.hex(Tema.TEXTO_SUAVE)).append("; width:44%;'>").append(esc(chave))
         .append("</td><td align='right' style='font-weight:bold; color:").append(Tema.hex(Tema.TEXTO)).append(";'>").append(esc(valor)).append("</td></tr>");
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Modelo da tabela (a JTable pergunta aqui o que mostrar em cada célula). */
    class ModeloLocacoes extends AbstractTableModel {
        private final String[] colunas = {"Código", "Cliente", "Etapa", "Retirada", "Evento", "Total", "Saldo", "Situação"};
        public int getRowCount() { return visiveis.size(); }
        public int getColumnCount() { return colunas.length; }
        @Override public String getColumnName(int c) { return colunas[c]; }
        public Object getValueAt(int i, int c) {
            Locacao l = visiveis.get(i);
            switch (c) {
                case 0:  return l.codigo();
                case 1:  return l.cliente.nome;
                case 2:  return l.etapa.nome;
                case 3:  return l.retirada == null ? "-" : TelaPrincipal.FMT_COMPLETA.format(l.retirada);
                case 4:  return TelaPrincipal.FMT_COMPLETA.format(l.evento);
                case 5:  return TelaPrincipal.moeda(l.total());
                case 6:  return TelaPrincipal.moeda(l.saldo());
                default: return ctrl.aviso(l);
            }
        }
    }
}
