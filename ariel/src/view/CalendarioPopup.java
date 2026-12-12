package view;

import controller.PainelController;
import model.Etapa;
import model.Locacao;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * VIEW: seletor de data (DatePicker) dropdown e calendário interativo da barra lateral
 * no padrão visual do sistema (Tema.java).
 */
final class CalendarioPopup {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final String[] DIAS_SEMANA = {"D", "S", "T", "Q", "Q", "S", "S"};

    private CalendarioPopup() {}

    /** Ícone vetorial de calendário (16x16), herda a cor do componente. */
    static Icon icone() { return new IconeCalendario(); }

    /**
     * Envolve um campo de data com um ícone de calendário à direita e abre o calendário
     * dropdown embaixo sempre que o usuário clica no campo ou no ícone.
     */
    static JComponent campoData(TelaPrincipal.Campo campo) {
        JPanel wrap = new JPanel(new BorderLayout(4, 0));
        wrap.setOpaque(false);
        wrap.setPreferredSize(new Dimension(130, Tema.ALTURA));

        Tema.Botao btnCal = new Tema.Botao("");
        btnCal.compacto = true;
        btnCal.raio = Tema.RAIO_CONTROLE;
        btnCal.borda = Tema.BORDA_CAMPO;
        btnCal.setBackground(Tema.SUPERFICIE);
        btnCal.setForeground(Tema.PRIMARIA_ESCURA);
        btnCal.setIcon(new IconeCalendario());
        btnCal.setPreferredSize(new Dimension(40, Tema.ALTURA));
        btnCal.setBorder(new EmptyBorder(0, 0, 0, 0));
        btnCal.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCal.setToolTipText("Escolher data no calendário");
        btnCal.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btnCal.setBackground(Tema.ROSA_CLARO); }
            public void mouseExited(MouseEvent e)  { btnCal.setBackground(Tema.SUPERFICIE); }
        });

        Runnable abrir = () -> mostrar(wrap, campo);
        btnCal.addActionListener(e -> abrir.run());
        campo.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && campo.isEnabled() && campo.isEditable()) {
                    abrir.run();
                }
            }
        });

        wrap.add(campo, BorderLayout.CENTER);
        wrap.add(btnCal, BorderLayout.EAST);
        return wrap;
    }

    /** Exibe o popup de calendário ancorado exatamente embaixo do componente âncora. */
    static void mostrar(JComponent ancora, JTextField campo) {
        LocalDate atual = Ui.lerData(campo);
        LocalDate hoje = LocalDate.now();
        final YearMonth[] mesExibido = {YearMonth.from(atual != null ? atual : hoje)};

        JPopupMenu popup = new JPopupMenu();
        popup.setBackground(Tema.SUPERFICIE);
        popup.setBorder(new Tema.Arredondada(Tema.BORDA_CAMPO, 1, Tema.RAIO_CAIXA, 10, 10));

        JPanel conteudo = new JPanel(new BorderLayout(0, 8));
        conteudo.setBackground(Tema.SUPERFICIE);
        conteudo.setPreferredSize(new Dimension(264, 276));

        // ----- Cabeçalho: mês/ano + navegação -----
        JPanel topo = new JPanel(new BorderLayout(4, 0));
        topo.setOpaque(false);
        JButton prev = botaoNavegacao("‹", "Mês anterior");
        JButton next = botaoNavegacao("›", "Próximo mês");
        JLabel lblMes = TelaPrincipal.rotulo("", Font.BOLD, 13);
        lblMes.setHorizontalAlignment(SwingConstants.CENTER);
        lblMes.setForeground(Tema.TEXTO);
        topo.add(prev, BorderLayout.WEST);
        topo.add(lblMes, BorderLayout.CENTER);
        topo.add(next, BorderLayout.EAST);

        // ----- Grade de dias -----
        JPanel grade = new JPanel(new GridLayout(7, 7, 2, 2));
        grade.setOpaque(false);

        Runnable renderizar = () -> {
            YearMonth ym = mesExibido[0];
            String nomeMes = ym.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
            if (!nomeMes.isEmpty()) nomeMes = Character.toUpperCase(nomeMes.charAt(0)) + nomeMes.substring(1);
            lblMes.setText(nomeMes + " " + ym.getYear());

            grade.removeAll();
            for (String ds : DIAS_SEMANA) {
                JLabel l = TelaPrincipal.rotulo(ds, Font.BOLD, 11);
                l.setForeground(Tema.TEXTO_SUAVE);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                grade.add(l);
            }

            int offset = ym.atDay(1).getDayOfWeek().getValue() % 7; // Domingo = 0
            int diasNoMes = ym.lengthOfMonth();
            for (int i = 0; i < offset; i++) grade.add(new JLabel(""));

            for (int dia = 1; dia <= diasNoMes; dia++) {
                LocalDate data = ym.atDay(dia);
                boolean selecionada = data.equals(atual);
                boolean ehHoje = data.equals(hoje);
                BotaoDia b = new BotaoDia(String.valueOf(dia), selecionada, ehHoje);
                b.addActionListener(e -> {
                    campo.setText(Ui.data(data));
                    popup.setVisible(false);
                });
                grade.add(b);
            }
            int totalCelulas = 7 + offset + diasNoMes;
            while (totalCelulas < 49) { grade.add(new JLabel("")); totalCelulas++; }

            grade.revalidate();
            grade.repaint();
        };

        prev.addActionListener(e -> { mesExibido[0] = mesExibido[0].minusMonths(1); renderizar.run(); });
        next.addActionListener(e -> { mesExibido[0] = mesExibido[0].plusMonths(1); renderizar.run(); });

        // ----- Rodapé rápido: Hoje | Fechar -----
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.setBorder(new EmptyBorder(4, 0, 0, 0));
        JButton btnHoje = botaoRodape("Hoje", true);
        btnHoje.addActionListener(e -> {
            campo.setText(Ui.data(hoje));
            popup.setVisible(false);
        });
        JButton btnFechar = botaoRodape("Fechar", false);
        btnFechar.addActionListener(e -> popup.setVisible(false));
        rodape.add(btnHoje, BorderLayout.WEST);
        rodape.add(btnFechar, BorderLayout.EAST);

        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(grade, BorderLayout.CENTER);
        conteudo.add(rodape, BorderLayout.SOUTH);
        popup.add(conteudo);

        renderizar.run();
        popup.show(ancora, 0, ancora.getHeight() + 4);
    }

    /**
     * Abre o calendário interativo da barra lateral (ao clicar na caixa "HOJE"),
     * destacando os dias com eventos/retiradas/devoluções e exibindo a agenda do dia selecionado.
     */
    static void mostrarAgenda(JComponent ancora, PainelController ctrl) {
        LocalDate hoje = ctrl != null ? ctrl.hoje() : LocalDate.now();
        final LocalDate[] selecionado = {hoje};
        final YearMonth[] mesExibido = {YearMonth.from(hoje)};
        Map<LocalDate, List<String>> agenda = mapearAgenda(ctrl);

        JPopupMenu popup = new JPopupMenu();
        popup.setBackground(Tema.SUPERFICIE);
        popup.setBorder(new Tema.Arredondada(Tema.BORDA_CAMPO, 1, Tema.RAIO_CAIXA, 10, 10));

        JPanel conteudo = new JPanel(new BorderLayout(0, 8));
        conteudo.setBackground(Tema.SUPERFICIE);
        conteudo.setPreferredSize(new Dimension(296, 376));

        // ----- Cabeçalho: mês/ano + navegação -----
        JPanel topo = new JPanel(new BorderLayout(4, 0));
        topo.setOpaque(false);
        JButton prev = botaoNavegacao("‹", "Mês anterior");
        JButton next = botaoNavegacao("›", "Próximo mês");
        JLabel lblMes = TelaPrincipal.rotulo("", Font.BOLD, 13);
        lblMes.setHorizontalAlignment(SwingConstants.CENTER);
        lblMes.setForeground(Tema.TEXTO);
        topo.add(prev, BorderLayout.WEST);
        topo.add(lblMes, BorderLayout.CENTER);
        topo.add(next, BorderLayout.EAST);

        // ----- Grade de dias -----
        JPanel grade = new JPanel(new GridLayout(7, 7, 2, 2));
        grade.setOpaque(false);

        // ----- Agenda do dia selecionado -----
        JLabel lblDiaAgenda = TelaPrincipal.rotulo("", Font.BOLD, 11);
        lblDiaAgenda.setForeground(Tema.PRIMARIA_ESCURA);
        JTextArea txtAgenda = new JTextArea();
        txtAgenda.setEditable(false);
        txtAgenda.setLineWrap(true);
        txtAgenda.setWrapStyleWord(true);
        txtAgenda.setFont(Tema.fonte(Font.PLAIN, 11));
        txtAgenda.setBackground(Tema.ROSA_CLARO);
        txtAgenda.setForeground(Tema.TEXTO);
        txtAgenda.setBorder(new EmptyBorder(4, 6, 4, 6));
        JScrollPane rolAgenda = new JScrollPane(txtAgenda,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rolAgenda.setBorder(null);
        rolAgenda.setOpaque(false);
        rolAgenda.getViewport().setBackground(Tema.ROSA_CLARO);
        rolAgenda.setPreferredSize(new Dimension(260, 74));

        Tema.Painel boxAgenda = new Tema.Painel(new BorderLayout(0, 4), Tema.ROSA_CLARO, Tema.BORDA_SECAO, 8);
        boxAgenda.setBorder(new EmptyBorder(6, 8, 6, 8));
        boxAgenda.add(lblDiaAgenda, BorderLayout.NORTH);
        boxAgenda.add(rolAgenda, BorderLayout.CENTER);

        Runnable atualizarAgenda = () -> {
            LocalDate d = selecionado[0];
            lblDiaAgenda.setText("Agenda · " + TelaPrincipal.FMT_COMPLETA.format(d)
                    + (d.equals(hoje) ? " (Hoje)" : ""));
            List<String> itens = agenda.get(d);
            if (itens == null || itens.isEmpty()) {
                txtAgenda.setText("Sem movimentações nesta data.");
            } else {
                txtAgenda.setText(String.join("\n", itens));
            }
            txtAgenda.setCaretPosition(0);
        };

        Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            YearMonth ym = mesExibido[0];
            String nomeMes = ym.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
            if (!nomeMes.isEmpty()) nomeMes = Character.toUpperCase(nomeMes.charAt(0)) + nomeMes.substring(1);
            lblMes.setText(nomeMes + " " + ym.getYear());

            grade.removeAll();
            for (String ds : DIAS_SEMANA) {
                JLabel l = TelaPrincipal.rotulo(ds, Font.BOLD, 11);
                l.setForeground(Tema.TEXTO_SUAVE);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                grade.add(l);
            }

            int offset = ym.atDay(1).getDayOfWeek().getValue() % 7;
            int diasNoMes = ym.lengthOfMonth();
            for (int i = 0; i < offset; i++) grade.add(new JLabel(""));

            for (int dia = 1; dia <= diasNoMes; dia++) {
                LocalDate data = ym.atDay(dia);
                boolean sel = data.equals(selecionado[0]);
                boolean ehHoje = data.equals(hoje);
                boolean comMov = agenda.containsKey(data);
                BotaoDia b = new BotaoDia(String.valueOf(dia), sel, ehHoje, comMov);
                b.addActionListener(e -> {
                    selecionado[0] = data;
                    atualizarAgenda.run();
                    renderRef[0].run();
                });
                grade.add(b);
            }
            int totalCelulas = 7 + offset + diasNoMes;
            while (totalCelulas < 49) { grade.add(new JLabel("")); totalCelulas++; }

            grade.revalidate();
            grade.repaint();
        };

        prev.addActionListener(e -> { mesExibido[0] = mesExibido[0].minusMonths(1); renderRef[0].run(); });
        next.addActionListener(e -> { mesExibido[0] = mesExibido[0].plusMonths(1); renderRef[0].run(); });

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.setBorder(new EmptyBorder(4, 0, 0, 0));
        JButton btnHoje = botaoRodape("Hoje", true);
        btnHoje.addActionListener(e -> {
            selecionado[0] = hoje;
            mesExibido[0] = YearMonth.from(hoje);
            atualizarAgenda.run();
            renderRef[0].run();
        });
        JButton btnFechar = botaoRodape("Fechar", false);
        btnFechar.addActionListener(e -> popup.setVisible(false));
        rodape.add(btnHoje, BorderLayout.WEST);
        rodape.add(btnFechar, BorderLayout.EAST);

        JPanel base = new JPanel(new BorderLayout(0, 6));
        base.setOpaque(false);
        base.add(boxAgenda, BorderLayout.CENTER);
        base.add(rodape, BorderLayout.SOUTH);

        conteudo.add(topo, BorderLayout.NORTH);
        conteudo.add(grade, BorderLayout.CENTER);
        conteudo.add(base, BorderLayout.SOUTH);
        popup.add(conteudo);

        atualizarAgenda.run();
        renderRef[0].run();

        Dimension pref = popup.getPreferredSize();
        int y = ancora.getHeight() - pref.height;
        popup.show(ancora, ancora.getWidth() + 8, y);
    }

    private static Map<LocalDate, List<String>> mapearAgenda(PainelController ctrl) {
        Map<LocalDate, List<String>> mapa = new HashMap<>();
        if (ctrl == null) return mapa;
        for (Locacao l : ctrl.locacoes) {
            if (l.arquivada || l.etapa == Etapa.DEVOLVIDO) continue;
            String sufixo = l.codigo() + " · " + l.cliente.nome;
            if (l.etapa == Etapa.ORCAMENTO && !l.temEntrada()) {
                if (l.evento != null) mapa.computeIfAbsent(l.evento, k -> new ArrayList<>()).add("• Orçamento: " + sufixo);
            } else {
                if (l.retirada != null) mapa.computeIfAbsent(l.retirada, k -> new ArrayList<>()).add("• " + l.rotuloSaida() + ": " + sufixo);
                if (l.evento != null) mapa.computeIfAbsent(l.evento, k -> new ArrayList<>()).add("• Evento: " + sufixo);
                if (l.devolucao != null) mapa.computeIfAbsent(l.devolucao, k -> new ArrayList<>()).add("• Devolução: " + sufixo);
            }
        }
        return mapa;
    }

    private static JButton botaoNavegacao(String texto, String dica) {
        Tema.Botao b = new Tema.Botao(texto);
        b.compacto = true;
        b.raio = 6;
        b.setFont(Tema.fonte(Font.BOLD, 16));
        b.setBackground(Tema.ROSA_CLARO);
        b.setForeground(Tema.PRIMARIA_ESCURA);
        b.setPreferredSize(new Dimension(30, 30));
        b.setBorder(new EmptyBorder(0, 0, 0, 0));
        b.setToolTipText(dica);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(Tema.BORDA_SECAO); }
            public void mouseExited(MouseEvent e)  { b.setBackground(Tema.ROSA_CLARO); }
        });
        return b;
    }

    private static JButton botaoRodape(String texto, boolean destaque) {
        Tema.Botao b = new Tema.Botao(texto);
        b.compacto = true;
        b.raio = 6;
        b.setFont(Tema.fonte(Font.BOLD, 12));
        b.setBackground(destaque ? Tema.ROSA_CLARO : Tema.SUPERFICIE);
        b.setForeground(destaque ? Tema.PRIMARIA_ESCURA : Tema.TEXTO_SUAVE);
        b.setBorder(new EmptyBorder(4, 10, 4, 10));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(destaque ? Tema.BORDA_SECAO : Tema.ROSA_CLARO); }
            public void mouseExited(MouseEvent e)  { b.setBackground(destaque ? Tema.ROSA_CLARO : Tema.SUPERFICIE); }
        });
        return b;
    }

    /** Célula clicável de um dia do mês, com destaque visual para selecionado, hoje, marcador e hover. */
    private static class BotaoDia extends JButton {
        private final boolean selecionada;
        private final boolean hoje;
        private final boolean marcador;
        private boolean hover = false;

        BotaoDia(String dia, boolean selecionada, boolean hoje) {
            this(dia, selecionada, hoje, false);
        }

        BotaoDia(String dia, boolean selecionada, boolean hoje, boolean marcador) {
            super(dia);
            this.selecionada = selecionada;
            this.hoje = hoje;
            this.marcador = marcador;
            setFont(Tema.fonte(selecionada || hoje ? Font.BOLD : Font.PLAIN, 12));
            setForeground(selecionada ? Color.WHITE : (hoje ? Tema.PRIMARIA_ESCURA : Tema.TEXTO));
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setBorder(new EmptyBorder(0, 0, marcador ? 3 : 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Tema.suave(g);
            RoundRectangle2D f = new RoundRectangle2D.Float(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            if (selecionada) {
                g.setColor(Tema.PRIMARIA);
                g.fill(f);
            } else if (hover) {
                g.setColor(Tema.ROSA_CLARO);
                g.fill(f);
            } else if (hoje) {
                g.setColor(Tema.FUNDO);
                g.fill(f);
            }
            if (hoje && !selecionada) {
                g.setColor(Tema.PRIMARIA);
                g.setStroke(new BasicStroke(1.2f));
                g.draw(f);
            }
            if (marcador) {
                g.setColor(selecionada ? Color.WHITE : Tema.PRIMARIA);
                g.fillOval((getWidth() - 4) / 2, getHeight() - 7, 4, 4);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Ícone vetorial minimalista de calendário (16x16). */
    private static class IconeCalendario implements Icon {
        @Override public int getIconWidth()  { return 16; }
        @Override public int getIconHeight() { return 16; }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            Tema.suave(g);
            g.setColor(c.getForeground());
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawRoundRect(x + 2, y + 3, 12, 11, 3, 3);
            g.drawLine(x + 2, y + 7, x + 14, y + 7);
            g.drawLine(x + 5, y + 1, x + 5, y + 4);
            g.drawLine(x + 11, y + 1, x + 11, y + 4);
            g.fillOval(x + 5, y + 9, 2, 2);
            g.fillOval(x + 9, y + 9, 2, 2);
            g.dispose();
        }
    }
}
