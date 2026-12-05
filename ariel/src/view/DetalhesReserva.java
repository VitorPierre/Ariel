package view;

import controller.PainelController;
import model.*;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.LocalDate;

/**
 * VIEW: diálogo "Detalhes da reserva" aberto ao clicar em qualquer cartão do Painel Principal.
 * Exibe cabeçalho com etapa e situação, cartões financeiros (Total, Pago, Saldo),
 * seções estruturadas em HTML (datas, itens, serviços, ocorrências e pagamentos)
 * e barra inferior de ações no padrão visual do sistema (claro e escuro).
 */
class DetalhesReserva {

    static void abrir(TelaPrincipal app, PainelController ctrl, Locacao l) {
        if (l == null) return;

        JDialog dlg = new JDialog(app, "Detalhes da reserva · " + l.codigo(), Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBackground(Tema.FUNDO);
        raiz.setBorder(new EmptyBorder(18, 20, 16, 20));
        dlg.setContentPane(raiz);

        // ================= 1. Cabeçalho + KPIs financeiros =================
        JPanel topo = new JPanel();
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.setOpaque(false);

        String etapaTexto = l.arquivada
                ? "ARQUIVADO"
                : (l.etapa == Etapa.ORCAMENTO && l.temEntrada() ? "AGENDADOS" : l.etapa.nome.toUpperCase());
        String aviso = ctrl.aviso(l);
        boolean urgente = ctrl.urgente(l);

        JPanel cabLinha = new JPanel(new BorderLayout(10, 4));
        cabLinha.setOpaque(false);
        cabLinha.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTitulo = TelaPrincipal.rotulo(l.codigo() + " · " + l.cliente.nome, Font.BOLD, 20);
        lblTitulo.setForeground(Tema.TEXTO);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badges.setOpaque(false);
        badges.setBorder(new EmptyBorder(4, -8, 0, 0));
        Tema.Selo seloEtapa = Tema.Selo.normal(etapaTexto);
        seloEtapa.setFont(Tema.fonte(Font.BOLD, 11));
        Tema.Selo seloStatus = urgente ? Tema.Selo.urgente(aviso) : Tema.Selo.neutro(aviso);
        seloStatus.setFont(Tema.fonte(Font.BOLD, 11));
        badges.add(seloEtapa);
        badges.add(seloStatus);
        if (l.ehEntrega()) {
            Tema.Selo seloMod = Tema.Selo.normal(l.rotuloSaida());
            seloMod.setFont(Tema.fonte(Font.BOLD, 11));
            badges.add(seloMod);
        }

        JPanel cabEsq = new JPanel();
        cabEsq.setLayout(new BoxLayout(cabEsq, BoxLayout.Y_AXIS));
        cabEsq.setOpaque(false);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        cabEsq.add(lblTitulo);
        cabEsq.add(badges);
        cabLinha.add(cabEsq, BorderLayout.CENTER);

        topo.add(cabLinha);
        topo.add(Box.createVerticalStrut(12));

        // 3 cartões financeiros: Total | Pago | Saldo
        JPanel kpis = new JPanel(new GridLayout(1, 3, 10, 0));
        kpis.setOpaque(false);
        kpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        kpis.add(criarKpi("TOTAL", TelaPrincipal.moeda(l.total()), Tema.TEXTO));
        kpis.add(criarKpi("PAGO", TelaPrincipal.moeda(l.pago()), Tema.SUCESSO));
        kpis.add(criarKpi("SALDO A RECEBER", TelaPrincipal.moeda(l.saldo()), l.temSaldo() ? Tema.ERRO : Tema.SUCESSO));
        topo.add(kpis);
        raiz.add(topo, BorderLayout.NORTH);

        // ================= 2. Conteúdo estruturado (HTML) =================
        JEditorPane corpo = new JEditorPane("text/html", htmlDetalhes(ctrl, l));
        corpo.setEditable(false);
        corpo.setOpaque(true);
        corpo.setBackground(Tema.SUPERFICIE);
        corpo.setBorder(new EmptyBorder(10, 14, 14, 14));
        corpo.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        corpo.setFont(Tema.fonte(Font.PLAIN, 13));
        corpo.setCaretPosition(0);

        JScrollPane rol = new JScrollPane(corpo,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rol.getViewport().setBackground(Tema.SUPERFICIE);
        rol.setBorder(new Tema.Arredondada(Tema.BORDA_SECAO, 1, Tema.RAIO_CARTAO, 2, 2));
        rol.getVerticalScrollBar().setUnitIncrement(16);
        raiz.add(rol, BorderLayout.CENTER);

        // ================= 3. Barra de ações =================
        final String[] acaoEscolhida = {null};
        String pagar = PainelController.podeRegistrarPagamento(app.usuario()) ? ctrl.rotuloPagamento(l) : null;

        JPanel rodape = new JPanel(new BorderLayout(8, 0));
        rodape.setOpaque(false);

        JPanel esqBtns = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 8, 4));
        esqBtns.setOpaque(false);
        esqBtns.setBorder(new EmptyBorder(0, -8, 0, 0));

        JButton btnCadastro = TelaPrincipal.botaoCinza("Ver cadastro", 12);
        btnCadastro.addActionListener(e -> { acaoEscolhida[0] = "Ver cadastro"; dlg.dispose(); });
        esqBtns.add(btnCadastro);

        if (l.etapa == Etapa.ORCAMENTO && l.temEntrada() && !l.arquivada) {
            JButton btnAlterar = TelaPrincipal.botaoCinza("Alterar reserva", 12);
            btnAlterar.addActionListener(e -> { acaoEscolhida[0] = "Alterar reserva"; dlg.dispose(); });
            esqBtns.add(btnAlterar);
        }

        JPanel dirBtns = new JPanel(new Ui.WrapLayout(FlowLayout.RIGHT, 8, 4));
        dirBtns.setOpaque(false);

        if (pagar != null) {
            JButton btnPagar = TelaPrincipal.botaoPrimario(pagar, 12);
            btnPagar.addActionListener(e -> { acaoEscolhida[0] = pagar; dlg.dispose(); });
            dirBtns.add(btnPagar);
        }
        if (l.etapa == Etapa.ORCAMENTO && l.temEntrada() && !l.arquivada) {
            String rotSaida = l.acaoSaida();
            JButton btnRetirar = pagar == null
                    ? TelaPrincipal.botaoPrimario(rotSaida, 12)
                    : TelaPrincipal.botaoCinza(rotSaida, 12);
            btnRetirar.addActionListener(e -> { acaoEscolhida[0] = "Registrar retirada"; dlg.dispose(); });
            dirBtns.add(btnRetirar);
        }
        if (l.etapa == Etapa.LOCADO) {
            JButton btnDevolver = TelaPrincipal.botaoPrimario("Registrar devolução", 12);
            btnDevolver.addActionListener(e -> { acaoEscolhida[0] = "Registrar devolução"; dlg.dispose(); });
            dirBtns.add(btnDevolver);
        }

        JButton btnFechar = TelaPrincipal.botaoNeutro("Fechar", 12);
        btnFechar.addActionListener(e -> dlg.dispose());
        dirBtns.add(btnFechar);

        rodape.add(esqBtns, BorderLayout.WEST);
        rodape.add(dirBtns, BorderLayout.EAST);
        raiz.add(rodape, BorderLayout.SOUTH);

        dlg.getRootPane().registerKeyboardAction(e -> dlg.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dlg.setSize(660, 560);
        dlg.setMinimumSize(new Dimension(540, 440));
        dlg.setLocationRelativeTo(app);
        dlg.setVisible(true);

        // Executa a ação selecionada após fechar o modal
        String escolhido = acaoEscolhida[0];
        if (escolhido == null) return;
        if (escolhido.equals("Ver cadastro")) app.abrirCadastro(l.cliente);
        else if (escolhido.equals(pagar)) { app.pagar(l); abrir(app, ctrl, l); }
        else if (escolhido.equals("Registrar retirada")) app.retirar(l);
        else if (escolhido.equals("Alterar reserva")) app.alterarReserva(l);
        else if (escolhido.equals("Registrar devolução")) app.abrirDevolucao(l);
    }

    private static JComponent criarKpi(String titulo, String valor, Color corValor) {
        Tema.Painel card = new Tema.Painel(null, Tema.SUPERFICIE, Tema.BORDA_SECAO, Tema.RAIO_CONTROLE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(8, 12, 8, 12));
        JLabel t = TelaPrincipal.rotulo(titulo, Font.BOLD, 10);
        t.setForeground(Tema.TEXTO_SUAVE);
        JLabel v = TelaPrincipal.rotulo(valor, Font.BOLD, 17);
        v.setForeground(corValor);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(t);
        card.add(Box.createVerticalStrut(2));
        card.add(v);
        return card;
    }

    private static String htmlDetalhes(PainelController ctrl, Locacao l) {
        String cTexto   = Tema.hex(Tema.TEXTO);
        String cMedio   = Tema.hex(Tema.TEXTO_MEDIO);
        String cSuave   = Tema.hex(Tema.TEXTO_SUAVE);
        String cPrimEsc = Tema.hex(Tema.PRIMARIA_ESCURA);
        String cRosaBg  = Tema.hex(Tema.ROSA_CLARO);
        String cBorda   = Tema.hex(Tema.BORDA_SECAO);
        String cLinha   = Tema.hex(Tema.LINHA_TABELA);
        String cErro    = Tema.hex(Tema.ERRO);
        String cErroBg  = Tema.hex(Tema.ERRO_BG);
        String cSucesso = Tema.hex(Tema.SUCESSO);

        StringBuilder h = new StringBuilder();
        h.append("<html><body style='font-family:Inter,Segoe UI,Sans-Serif; color:").append(cTexto)
         .append("; font-size:13px; margin:0; padding:0;'>");

        // Alertas importantes no topo
        if (!l.autorizadoInadimplentePor.isEmpty()) {
            h.append("<div style='background:").append(cErroBg).append("; border:1px solid ").append(cErro)
             .append("; color:").append(cErro).append("; padding:8px 10px; margin-bottom:10px; font-size:12px;'>")
             .append("<b>Cliente inadimplente:</b> locação autorizada por ").append(esc(l.autorizadoInadimplentePor))
             .append("</div>");
        }
        if (l.etapa == Etapa.ORCAMENTO && !l.arquivada) {
            boolean reservada = l.temEntrada();
            h.append("<div style='background:").append(cRosaBg).append("; border:1px solid ").append(cBorda)
             .append("; color:").append(reservada ? cSucesso : cMedio)
             .append("; padding:7px 10px; margin-bottom:10px; font-size:12px;'>")
             .append(reservada ? "<b>Data do evento RESERVADA</b> — entrada registrada."
                     : "<b>Data do evento NÃO reservada</b> — aguardando pagamento da entrada.")
             .append("</div>");
        }
        for (String p : l.devolucoesParciais) {
            h.append("<div style='background:").append(cRosaBg).append("; border:1px solid ").append(cBorda)
             .append("; color:").append(cTexto).append("; padding:7px 10px; margin-bottom:8px; font-size:12px;'>")
             .append("<b>Devolução parcial:</b> ").append(esc(p)).append("</div>");
        }

        // ----- Datas e logística -----
        secao(h, "DATAS E LOGÍSTICA", cPrimEsc, cBorda);
        h.append("<table width='100%' cellspacing='0' cellpadding='3' style='font-size:13px; margin-bottom:12px;'>");
        kv(h, "Evento", fmtData(l.evento), cSuave, cTexto);
        if (l.etapa == Etapa.ORCAMENTO && l.validade != null) {
            kv(h, "Validade do orçamento", fmtData(l.validade) + " (30 dias)", cSuave, cTexto);
        }
        if (l.retirada != null) {
            String ret = fmtData(l.retirada) + (l.retiradoPor.isEmpty() ? "" : "  ·  por " + l.retiradoPor);
            String rot = l.ehEntrega()
                    ? (l.etapa == Etapa.ORCAMENTO ? "Entrega prevista" : "Entregue em")
                    : (l.etapa == Etapa.ORCAMENTO ? "Retirada prevista" : "Retirada");
            kv(h, rot, ret, cSuave, cTexto);
        }
        if (l.devolucao != null) {
            kv(h, "Devolução prevista", fmtData(l.devolucao), cSuave, cTexto);
        }
        if (l.etapa == Etapa.DEVOLVIDO) {
            String dev = fmtData(l.devolvidoEm) + (l.devolvidoPor.isEmpty() ? "" : "  ·  por " + l.devolvidoPor);
            kv(h, "Devolvido em", dev, cSuave, cTexto);
        }
        kv(h, "Modalidade", l.modalidade == null || l.modalidade.isBlank() ? "Retira" : l.modalidade, cSuave, cTexto);
        if (l.arquivada) {
            kv(h, "Motivo do arquivo", l.motivoArquivo.isEmpty() ? "Orçamento vencido" : l.motivoArquivo, cSuave, cErro);
        }
        h.append("</table>");

        // ----- Itens -----
        secao(h, "ITENS DA RESERVA", cPrimEsc, cBorda);
        if (l.itens.isEmpty()) {
            h.append("<div style='color:").append(cSuave).append("; font-style:italic; margin-bottom:12px;'>Nenhum item vinculado.</div>");
        } else {
            h.append("<table width='100%' cellspacing='0' cellpadding='4' style='font-size:13px; margin-bottom:12px;'>");
            for (Catalogo.Linha li : l.itens) {
                String desc = li.desconto > 0.005
                        ? " <span style='color:" + cPrimEsc + "; font-size:11px;'>(-" + String.format(TelaPrincipal.PT_BR, "%.1f", li.desconto) + "%)</span>"
                        : "";
                String comp = li.item.tipo == Catalogo.Tipo.PACOTE && !li.item.componentes.isEmpty()
                        ? "<br><span style='color:" + cSuave + "; font-size:11px;'>Inclui: " + esc(li.item.composicao()) + "</span>"
                        : "";
                h.append("<tr>")
                 .append("<td style='color:").append(cTexto).append("; border-bottom:1px solid ").append(cLinha).append(";'>")
                 .append("<b style='color:").append(cPrimEsc).append(";'>").append(li.qtd).append("&times;</b> ")
                 .append(esc(li.item.nome)).append(desc).append(comp).append("</td>")
                 .append("<td align='right' valign='top' style='font-weight:bold; color:").append(cTexto)
                 .append("; border-bottom:1px solid ").append(cLinha).append("; white-space:nowrap;'>")
                 .append(esc(TelaPrincipal.moeda(li.subtotal()))).append("</td>")
                 .append("</tr>");
            }
            h.append("</table>");
        }

        // ----- Serviços -----
        if (!l.servicos.isEmpty()) {
            secao(h, "SERVIÇOS CONTRATADOS", cPrimEsc, cBorda);
            h.append("<table width='100%' cellspacing='0' cellpadding='4' style='font-size:13px; margin-bottom:12px;'>");
            for (ServicoContratado sc : l.servicos) {
                h.append("<tr>")
                 .append("<td style='color:").append(cTexto).append("; border-bottom:1px solid ").append(cLinha).append(";'>")
                 .append(esc(sc.servico.nome)).append("</td>")
                 .append("<td align='right' style='font-weight:bold; color:").append(cTexto)
                 .append("; border-bottom:1px solid ").append(cLinha).append("; white-space:nowrap;'>")
                 .append(esc(TelaPrincipal.moeda(sc.valor))).append("</td>")
                 .append("</tr>");
            }
            h.append("</table>");
        }

        // ----- Ocorrências -----
        if (!l.ocorrencias.isEmpty()) {
            secao(h, "OCORRÊNCIAS", cPrimEsc, cBorda);
            h.append("<div style='background:").append(cErroBg).append("; border:1px solid ").append(cErro)
             .append("; padding:8px 10px; margin-bottom:12px;'>");
            for (Ocorrencia o : l.ocorrencias) {
                h.append("<div style='padding:2px 0; color:").append(cErro).append("; font-size:12px;'>")
                 .append("<b>").append(esc(o.tipo.toString())).append(":</b> ").append(esc(o.descricao))
                 .append(" &mdash; <b>").append(esc(TelaPrincipal.moeda(o.valor))).append("</b></div>");
            }
            h.append("</div>");
        }

        // ----- Pagamentos -----
        secao(h, "PAGAMENTOS", cPrimEsc, cBorda);
        if (l.pagamentos.isEmpty()) {
            h.append("<div style='color:").append(cSuave).append("; font-style:italic;'>Nenhum pagamento registrado até o momento.</div>");
        } else {
            h.append("<table width='100%' cellspacing='0' cellpadding='4' style='font-size:13px;'>");
            for (Pagamento p : l.pagamentos) {
                h.append("<tr>")
                 .append("<td style='color:").append(cMedio).append("; border-bottom:1px solid ").append(cLinha).append(";'>")
                 .append(fmtData(p.data())).append(" &middot; ")
                 .append("<b style='color:").append(cTexto).append(";'>").append(esc(p.tipo().nome)).append("</b> &middot; ")
                 .append(esc(p.forma().toString())).append("</td>")
                 .append("<td align='right' style='font-weight:bold; color:").append(cSucesso)
                 .append("; border-bottom:1px solid ").append(cLinha).append("; white-space:nowrap;'>")
                 .append(esc(TelaPrincipal.moeda(p.valor()))).append("</td>")
                 .append("</tr>");
            }
            h.append("</table>");
        }

        h.append("</body></html>");
        return h.toString();
    }

    private static void secao(StringBuilder h, String titulo, String corTitulo, String corBorda) {
        h.append("<div style='font-size:11px; font-weight:bold; color:").append(corTitulo)
         .append("; border-bottom:1px solid ").append(corBorda)
         .append("; padding-bottom:3px; margin-top:4px; margin-bottom:6px;'>")
         .append(esc(titulo)).append("</div>");
    }

    private static void kv(StringBuilder h, String chave, String valor, String corChave, String corValor) {
        h.append("<tr>")
         .append("<td width='36%' style='color:").append(corChave).append(";'>").append(esc(chave)).append("</td>")
         .append("<td style='color:").append(corValor).append("; font-weight:bold;'>").append(esc(valor)).append("</td>")
         .append("</tr>");
    }

    private static String fmtData(LocalDate d) {
        return d == null ? "-" : TelaPrincipal.FMT_COMPLETA.format(d);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
