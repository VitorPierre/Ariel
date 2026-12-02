package view;

import model.Etapa;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * VIEW: tema visual oficial do sistema (DESIGN.md v1.0 — rosa e branco).
 * Todas as cores, fontes e peças desenhadas (painel arredondado, botão, selo, borda) ficam AQUI:
 * nenhuma tela declara cor própria. Para mudar o visual do programa inteiro, muda-se esta classe
 * (e antes dela, o DESIGN.md).
 * (As constantes antigas de TelaPrincipal — PRETO, CINZA_* — apontam para estas, então todas as telas acompanham.)
 */
final class Tema {
    private Tema() {}

    // ----- modo claro / escuro (persistido em Preferences) -----
    private static final java.util.prefs.Preferences PREFS = java.util.prefs.Preferences.userNodeForPackage(Tema.class);
    private static boolean escuro = false;

    // ----- marca (DESIGN.md 3.1) -----
    static Color PRIMARIA        = new Color(0xC2255C);   // rosa principal: ação principal, menu ativo, selo urgente, foco
    static Color PRIMARIA_ESCURA = new Color(0xA61E4D);   // rosa escuro: hover do principal, texto de destaque, números
    static Color PRIMARIA_PRESS  = new Color(0x7A1238);   // pressionado

    // ----- superfícies (3.2) -----
    static Color SUPERFICIE  = Color.WHITE;               // cartões, seções, campos, menu, tabelas
    static Color FUNDO       = new Color(0xFFF7FA);       // fundo da área de trabalho
    static Color ROSA_CLARO  = new Color(0xFFF0F5);       // caixa "Hoje", botões suaves, seleção, selo normal

    // ----- linhas e bordas (3.3) -----
    static Color BORDA_SECAO  = new Color(0xF6DCE5);      // contorno de seções; divisória do menu; cabeçalho de tabela
    static Color BORDA_CARTAO = new Color(0xF1D3DD);      // cartões de reserva
    static Color BORDA_CAMPO  = new Color(0xE8BFCD);      // campos, selects, botões secundários; hover de cartão/linha
    static Color BORDA_CLARA  = new Color(0xEFC4D3);      // botão "Sair" e "Excluir" do cartão
    static Color LINHA_TABELA = new Color(0xFBE9EF);      // divisória entre linhas
    static Color BORDA_SELO   = new Color(0xD9B8C4);      // contorno do selo neutro

    // ----- texto (3.4) -----
    static Color TEXTO        = new Color(0x3B1F2B);
    static Color TEXTO_MEDIO  = new Color(0x5E4350);
    static Color TEXTO_SUAVE  = new Color(0x7A5C68);

    // ----- status (3.5) -----
    static Color ERRO         = new Color(0x9B1C1C), ERRO_BG = new Color(0xFDECEC);
    static Color SUCESSO      = new Color(0x2B7A4B);

    // ----- etapas do painel (3.6): variam também em intensidade -----
    static Color ORCAMENTO    = new Color(0xF8BBD0);      // rosa claro
    static Color AGENDADO     = new Color(0xF06595);      // rosa vivo (com entrada > 0)
    static Color LOCADO       = new Color(0xE64980);      // rosa médio
    static Color DEVOLVIDO    = new Color(0x8E1F4D);      // vinho

    // ----- sombra única do sistema (3.7): só nos cartões de reserva -----
    static Color SOMBRA       = new Color(166, 30, 77, 15);

    // ----- paleta dos gráficos de Relatórios (3.8): roxo é a cor PRINCIPAL (1ª série / maior
    // fatia), de propósito DIFERENTE do rosa do resto do sistema — marca visualmente que a tela
    // de Relatórios é "modo análise". As demais são cores bem distintas entre si (não variações
    // do mesmo roxo), pra dar pra diferenciar séries/categorias num piscar de olhos — inclusive
    // pra quem tem daltonismo. Conferido com o validador de paleta (ΔE em OKLab, simulando
    // protanopia/deuteranopia/tritanopia): todas as combinações usadas aqui (no máx. 3 fatias de
    // pizza — formas de pagamento/tipos de ocorrência — ou 2 séries de barra/linha) passam no
    // teste de separação de cor. Não é só estética: estilizar(...) também nunca deixa a cor ser o
    // único jeito de identificar uma série (sempre tem legenda, e a pizza sempre rotula valor/%).
    static Color GRAFICO_1 = new Color(0x6D28D9);   // roxo principal — cor de destaque nº1
    static Color GRAFICO_2 = new Color(0xF47230);   // laranja — 2ª série/categoria
    static Color GRAFICO_3 = new Color(0x00B894);   // verde-azulado (aqua) — 3ª
    static Color GRAFICO_4 = new Color(0x257DE0);   // azul — 4ª
    static Color GRAFICO_5 = new Color(0x4C1D95);   // roxo escuro — reforço, mesma família do principal (só se sobrar série)
    static Color GRAFICO_6 = new Color(0xDDD6FE);   // lilás claro (claro) / roxo escuro suave (escuro) — fundo do rótulo da pizza

    // ----- nomes de função usados pelas telas (apontam para as cores acima) -----
    static Color PRIMARIA_CLARA = BORDA_CAMPO;            // borda em hover
    static Color MENU        = SUPERFICIE;                // menu lateral e barra de título
    static Color COLUNA      = SUPERFICIE;                // colunas do painel
    static Color CABECALHO   = SUPERFICIE;                // cabeçalho de tabela (com linha BORDA_SECAO embaixo)
    static Color BOTAO       = SUPERFICIE;                // botão secundário (com borda BORDA_CAMPO)
    static Color SELECAO     = ROSA_CLARO;                // linha selecionada
    static Color HOVER       = ROSA_CLARO;
    static Color BORDA       = BORDA_SECAO;
    static Color BORDA_MEDIA = BORDA_SECAO;               // contorno de caixas e seções
    static Color BORDA_FORTE = BORDA_CAMPO;               // contorno de campos e botões
    static Color ALERTA      = ERRO, ALERTA_BG = ERRO_BG;

    static boolean ehEscuro() { return escuro; }

    /** Alterna entre modo escuro e modo claro e salva a preferência do usuário. */
    static void alternar() { aplicar(!escuro, true); }

    /** Converte uma Color em string hexadecimal (#RRGGBB) para uso em HTML. */
    static String hex(Color c) {
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    static void aplicar(boolean modoEscuro, boolean salvar) {
        escuro = modoEscuro;
        if (salvar) {
            try { PREFS.putBoolean("escuro", modoEscuro); } catch (Exception ignorado) {}
        }
        if (modoEscuro) {
            PRIMARIA        = new Color(0xE64980);
            PRIMARIA_ESCURA = new Color(0xF06595);
            PRIMARIA_PRESS  = new Color(0xC2255C);

            SUPERFICIE      = new Color(0x221B20);
            FUNDO           = new Color(0x161115);
            ROSA_CLARO      = new Color(0x32242C);

            BORDA_SECAO     = new Color(0x42313B);
            BORDA_CARTAO    = new Color(0x4F3B47);
            BORDA_CAMPO     = new Color(0x6A4D5E);
            BORDA_CLARA     = new Color(0x5B4251);
            LINHA_TABELA    = new Color(0x33262E);
            BORDA_SELO      = new Color(0x6E5363);

            TEXTO           = new Color(0xF8EEF3);
            TEXTO_MEDIO     = new Color(0xDECBD6);
            TEXTO_SUAVE     = new Color(0xBCA6B3);

            ERRO            = new Color(0xFF8787);
            ERRO_BG         = new Color(0x3D1E26);
            SUCESSO         = new Color(0x69DB7C);

            ORCAMENTO       = new Color(0xF783AC);
            AGENDADO        = new Color(0xF06595);
            LOCADO          = new Color(0xE64980);
            DEVOLVIDO       = new Color(0xC2255C);
            SOMBRA          = new Color(0, 0, 0, 75);

            GRAFICO_1       = new Color(0xA78BFA);
            GRAFICO_2       = new Color(0xFB923C);
            GRAFICO_3       = new Color(0x2DD4BF);
            GRAFICO_4       = new Color(0x60A5FA);
            GRAFICO_5       = new Color(0x7C3AED);
            GRAFICO_6       = new Color(0x362947);
        } else {
            PRIMARIA        = new Color(0xC2255C);
            PRIMARIA_ESCURA = new Color(0xA61E4D);
            PRIMARIA_PRESS  = new Color(0x7A1238);

            SUPERFICIE      = Color.WHITE;
            FUNDO           = new Color(0xFFF7FA);
            ROSA_CLARO      = new Color(0xFFF0F5);

            BORDA_SECAO     = new Color(0xF6DCE5);
            BORDA_CARTAO    = new Color(0xF1D3DD);
            BORDA_CAMPO     = new Color(0xE8BFCD);
            BORDA_CLARA     = new Color(0xEFC4D3);
            LINHA_TABELA    = new Color(0xFBE9EF);
            BORDA_SELO      = new Color(0xD9B8C4);

            TEXTO           = new Color(0x3B1F2B);
            TEXTO_MEDIO     = new Color(0x5E4350);
            TEXTO_SUAVE     = new Color(0x7A5C68);

            ERRO            = new Color(0x9B1C1C);
            ERRO_BG         = new Color(0xFDECEC);
            SUCESSO         = new Color(0x2B7A4B);

            ORCAMENTO       = new Color(0xF8BBD0);
            AGENDADO        = new Color(0xF06595);
            LOCADO          = new Color(0xE64980);
            DEVOLVIDO       = new Color(0x8E1F4D);
            SOMBRA          = new Color(166, 30, 77, 15);

            GRAFICO_1       = new Color(0x6D28D9);
            GRAFICO_2       = new Color(0xF47230);
            GRAFICO_3       = new Color(0x00B894);
            GRAFICO_4       = new Color(0x257DE0);
            GRAFICO_5       = new Color(0x4C1D95);
            GRAFICO_6       = new Color(0xDDD6FE);
        }
        PRIMARIA_CLARA = BORDA_CAMPO;
        MENU        = SUPERFICIE;
        COLUNA      = SUPERFICIE;
        CABECALHO   = SUPERFICIE;
        BOTAO       = SUPERFICIE;
        SELECAO     = ROSA_CLARO;
        HOVER       = ROSA_CLARO;
        BORDA       = BORDA_SECAO;
        BORDA_MEDIA = BORDA_SECAO;
        BORDA_FORTE = BORDA_CAMPO;
        ALERTA      = ERRO;
        ALERTA_BG   = ERRO_BG;

        aplicarUIManager();
        TelaPrincipal.sincronizarCores();
        TelaClientes.sincronizarCores();
    }

    /** Ícone vetorial Sol (no modo escuro) ou Lua (no modo claro) para o botão de alternar tema. */
    static Icon iconeTema() {
        return new Icon() {
            @Override public int getIconWidth()  { return 16; }
            @Override public int getIconHeight() { return 16; }
            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                suave(g);
                g.setColor(c.getForeground());
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (escuro) { // Sol (alternar para claro)
                    g.drawOval(x + 5, y + 5, 6, 6);
                    g.drawLine(x + 8, y + 1, x + 8, y + 3);
                    g.drawLine(x + 8, y + 13, x + 8, y + 15);
                    g.drawLine(x + 1, y + 8, x + 3, y + 8);
                    g.drawLine(x + 13, y + 8, x + 15, y + 8);
                    g.drawLine(x + 3, y + 3, x + 4, y + 4);
                    g.drawLine(x + 12, y + 12, x + 13, y + 13);
                    g.drawLine(x + 13, y + 3, x + 12, y + 4);
                    g.drawLine(x + 4, y + 12, x + 3, y + 13);
                } else {      // Lua crescente (alternar para escuro)
                    Area lua = new Area(new java.awt.geom.Ellipse2D.Float(x + 2, y + 2, 12, 12));
                    lua.subtract(new Area(new java.awt.geom.Ellipse2D.Float(x + 6, y + 1, 11, 11)));
                    g.fill(lua);
                }
                g.dispose();
            }
        };
    }

    static Color corEtapa(Etapa e) { return e == Etapa.ORCAMENTO ? ORCAMENTO : e == Etapa.LOCADO ? LOCADO : DEVOLVIDO; }

    // ================= Medidas (DESIGN.md 5) =================
    static final int RAIO_SECAO = 9, RAIO_CAIXA = 8, RAIO_CARTAO = 7, RAIO_CONTROLE = 6, RAIO_PEQUENO = 4;   // em "raio" (metade do diâmetro: 18/16/14/12/8 px)
    static final int ALTURA = 44;                               // altura mínima de botão, campo e item de menu

    // ================= Fontes (DESIGN.md 4) =================
    static {
        // Inter vem embutida no projeto (src/recursos/fontes) para o visual ser igual em todo computador.
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String arq : new String[]{"Inter-Regular.otf", "Inter-Bold.otf", "Outfit-SemiBold.ttf", "Outfit-Bold.ttf"}) {
            try (java.io.InputStream in = Tema.class.getResourceAsStream("/recursos/fontes/" + arq)) {
                if (in != null) ge.registerFont(Font.createFont(Font.TRUETYPE_FONT, in));
            } catch (Exception ignorado) { /* sem o arquivo, cai na próxima fonte da lista */ }
        }
    }

    private static final Set<String> INSTALADAS = new HashSet<>(Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));

    private static String primeira(String padrao, String... opcoes) {
        for (String o : opcoes) if (INSTALADAS.contains(o)) return o;
        return padrao;
    }

    /** Texto, rótulos, tabelas e botões: Inter → a sans do sistema. */
    private static final String SANS = primeira(Font.SANS_SERIF, "Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue", "Arial");
    /** Títulos e números grandes: Outfit → Poppins → Inter. */
    private static final String TITULO = primeira(SANS, "Outfit", "Poppins");


    static {
        boolean salvo = false;
        try { salvo = PREFS.getBoolean("escuro", false); } catch (Exception ignorado) {}
        aplicar(salvo, false);
    }

    private static void aplicarUIManager() {
        // texto de controles desabilitados (DESIGN.md 7): legível, sem parecer clicável
        UIManager.put("Button.disabledText", TEXTO_SUAVE);
        UIManager.put("ToggleButton.disabledText", TEXTO_SUAVE);
        UIManager.put("Label.disabledForeground", TEXTO_SUAVE);
        UIManager.put("ComboBox.disabledForeground", TEXTO_SUAVE);
        UIManager.put("Table.scrollPaneBorder", javax.swing.BorderFactory.createEmptyBorder());   // sem moldura azul do Swing
        UIManager.put("ScrollBarUI", BarraRolagem.class.getName());
        UIManager.put("ScrollBar.background", SUPERFICIE);
        UIManager.put("ScrollPane.background", SUPERFICIE);
        UIManager.put("Viewport.background", SUPERFICIE);
        UIManager.put("ScrollBar.squareButtons", Boolean.FALSE);
        // diálogos (JOptionPane) e abas: mesmas cores e fontes do sistema
        UIManager.put("OptionPane.messageFont", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("OptionPane.buttonFont", new Font(SANS, Font.BOLD, 13));
        UIManager.put("Button.font", new Font(SANS, Font.BOLD, 13));
        UIManager.put("Button.background", SUPERFICIE);
        UIManager.put("Button.foreground", PRIMARIA_ESCURA);
        UIManager.put("Button.select", ROSA_CLARO);
        UIManager.put("Button.focus", PRIMARIA);
        UIManager.put("Button.gradient", null);
        UIManager.put("ButtonUI", BotaoUI.class.getName());       // botões comuns e dos diálogos
        UIManager.put("Label.font", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("Label.foreground", TEXTO);
        UIManager.put("TextField.font", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("TextField.background", SUPERFICIE);
        UIManager.put("TextField.foreground", TEXTO);
        UIManager.put("TextField.caretForeground", TEXTO);
        UIManager.put("TextField.selectionBackground", ROSA_CLARO);
        UIManager.put("TextField.selectionForeground", TEXTO);
        UIManager.put("PasswordField.background", SUPERFICIE);
        UIManager.put("PasswordField.foreground", TEXTO);
        UIManager.put("PasswordField.caretForeground", TEXTO);
        UIManager.put("TextArea.font", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("TextArea.background", SUPERFICIE);
        UIManager.put("TextArea.foreground", TEXTO);
        UIManager.put("TextArea.caretForeground", TEXTO);
        UIManager.put("TextArea.selectionBackground", ROSA_CLARO);
        UIManager.put("TextArea.selectionForeground", TEXTO);
        UIManager.put("EditorPane.background", SUPERFICIE);
        UIManager.put("EditorPane.foreground", TEXTO);
        UIManager.put("TextPane.background", SUPERFICIE);
        UIManager.put("TextPane.foreground", TEXTO);
        UIManager.put("Table.background", SUPERFICIE);
        UIManager.put("Table.foreground", TEXTO);
        UIManager.put("Table.selectionBackground", ROSA_CLARO);
        UIManager.put("Table.selectionForeground", TEXTO);
        UIManager.put("Table.gridColor", LINHA_TABELA);
        UIManager.put("Table.focusCellBackground", ROSA_CLARO);
        UIManager.put("Table.focusCellForeground", TEXTO);
        UIManager.put("TableHeader.background", SUPERFICIE);
        UIManager.put("TableHeader.foreground", TEXTO_SUAVE);
        UIManager.put("List.background", SUPERFICIE);
        UIManager.put("List.foreground", TEXTO);
        UIManager.put("List.selectionBackground", ROSA_CLARO);
        UIManager.put("List.selectionForeground", TEXTO);
        UIManager.put("ComboBox.font", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("ComboBox.background", SUPERFICIE);
        UIManager.put("ComboBox.foreground", TEXTO);
        UIManager.put("ComboBox.selectionBackground", PRIMARIA);
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        UIManager.put("CheckBox.font", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("CheckBox.background", SUPERFICIE);
        UIManager.put("CheckBox.foreground", TEXTO);
        UIManager.put("MenuItem.font", new Font(SANS, Font.PLAIN, 13));
        UIManager.put("MenuItem.background", SUPERFICIE);
        UIManager.put("MenuItem.foreground", TEXTO);
        UIManager.put("MenuItem.selectionBackground", ROSA_CLARO);
        UIManager.put("MenuItem.selectionForeground", TEXTO);
        UIManager.put("PopupMenu.background", SUPERFICIE);
        UIManager.put("PopupMenu.border", javax.swing.BorderFactory.createLineBorder(BORDA_CAMPO));
        UIManager.put("ToolTip.background", SUPERFICIE);
        UIManager.put("ToolTip.foreground", TEXTO);
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createLineBorder(BORDA_CAMPO));
        UIManager.put("OptionPane.background", SUPERFICIE);
        UIManager.put("OptionPane.foreground", TEXTO);
        UIManager.put("Panel.background", SUPERFICIE);
        UIManager.put("Panel.foreground", TEXTO);
        UIManager.put("OptionPane.messageForeground", TEXTO);
        UIManager.put("TabbedPane.background", SUPERFICIE);
        UIManager.put("TabbedPane.foreground", TEXTO);
        UIManager.put("TabbedPane.selected", ROSA_CLARO);
        UIManager.put("TabbedPane.contentAreaColor", SUPERFICIE);
        UIManager.put("control", SUPERFICIE);
        UIManager.put("controlText", TEXTO);
        UIManager.put("text", SUPERFICIE);
        UIManager.put("textText", TEXTO);
        UIManager.put("window", SUPERFICIE);
        UIManager.put("windowText", TEXTO);
    }

    static Font fonte(int estilo, int tam)  { return new Font(SANS, estilo, tam); }

    /** Rótulo de seção ("RESUMO", "ITENS DA PROPOSTA"): 12 px, negrito, espaçado, texto suave (DESIGN.md 4.1). */
    static Font fonteSecao() {
        return fonte(Font.BOLD, 12).deriveFont(java.util.Map.of(java.awt.font.TextAttribute.TRACKING, 0.06f));
    }
    static Font titulo(int estilo, int tam) { return new Font(TITULO, estilo, tam); }

    // ================= Peças desenhadas =================
    static void suave(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /** Borda com cantos arredondados; pinta os cantos de fora com a cor do componente-pai (some o "quadrado"). */
    static class Arredondada implements Border {
        private final Color cor;
        private final int esp, raio;
        private final Insets pad;

        Arredondada(Color cor, int esp, int raio, int vertical, int horizontal) {
            this.cor = cor; this.esp = esp; this.raio = raio;
            this.pad = new Insets(vertical, horizontal, vertical, horizontal);
        }

        @Override
        public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            suave(g);
            Container pai = c.getParent();
            if (pai != null && pai.getBackground() != null) {
                Area fora = new Area(new Rectangle(x, y, w, h));
                fora.subtract(new Area(new RoundRectangle2D.Float(x, y, w, h, raio * 2f, raio * 2f)));
                g.setColor(pai.getBackground());
                g.fill(fora);
            }
            g.setColor(cor);
            g.setStroke(new BasicStroke(esp));
            float m = esp / 2f;
            g.draw(new RoundRectangle2D.Float(x + m, y + m, w - esp, h - esp, raio * 2f, raio * 2f));
            g.dispose();
        }

        @Override public Insets getBorderInsets(Component c) {
            return new Insets(pad.top + esp, pad.left + esp, pad.bottom + esp, pad.right + esp);
        }
        @Override public boolean isBorderOpaque() { return false; }
    }

    /** Painel de fundo arredondado (cartões, colunas, caixas), com borda e sombra suaves opcionais. */
    static class Painel extends JPanel {
        int raio;
        Color borda;          // null = sem borda
        boolean sombra;
        Color faixa;          // faixa colorida de 6 px no topo (colunas do painel)

        Painel(LayoutManager lm, Color fundo, Color borda, int raio) {
            super(lm);
            this.borda = borda;
            this.raio = raio;
            setOpaque(false);
            setBackground(fundo);
        }

        Painel(Color fundo, Color borda, int raio) { this(new BorderLayout(), fundo, borda, raio); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            suave(g);
            int w = getWidth(), h = getHeight(), baixo = sombra ? 3 : 0;
            if (sombra) {
                for (int i = 3; i >= 1; i--) {
                    g.setColor(new Color(SOMBRA.getRed(), SOMBRA.getGreen(), SOMBRA.getBlue(), 6));
                    g.fill(new RoundRectangle2D.Float(0, i, w, h - baixo + i, raio * 2f, raio * 2f));
                }
            }
            RoundRectangle2D forma = new RoundRectangle2D.Float(0, 0, w - 1, h - baixo - 1, raio * 2f, raio * 2f);
            g.setColor(getBackground());
            g.fill(forma);
            if (faixa != null) {
                Shape antes = g.getClip();
                g.clip(forma);
                g.setColor(faixa);
                g.fillRect(0, 0, w, 6);
                g.setClip(antes);
            }
            if (borda != null) {
                g.setColor(borda);
                g.setStroke(new BasicStroke(1f));
                g.draw(forma);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Botão arredondado: usa a cor de fundo do próprio botão (setBackground) e a borda indicada. */
    static class Botao extends JButton {
        int raio = RAIO_CONTROLE;
        Color borda;          // null = sem contorno
        boolean compacto;     // true = botão pequeno dentro do cartão (28 px); os demais têm 44 px no mínimo

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            int minH = compacto ? 28 : ALTURA;
            Dimension nat = getUI() != null ? getUI().getPreferredSize(this) : d;
            int w = nat != null ? Math.max(d.width, nat.width) : d.width;
            int h = Math.max(d.height, minH);
            return new Dimension(w, h);
        }

        Botao(String texto) {
            super(texto);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setBorderPainted(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            suave(g);
            RoundRectangle2D forma = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, raio * 2f, raio * 2f);
            boolean principal = getBackground().equals(PRIMARIA) || getBackground().equals(PRIMARIA_ESCURA);
            if (!isEnabled()) g.setColor(ROSA_CLARO);                                   // desabilitado
            else if (principal && getModel().isPressed()) g.setColor(PRIMARIA_PRESS);    // pressionado
            else g.setColor(getBackground());
            g.fill(forma);
            if (borda != null && isEnabled()) {
                g.setColor(borda);
                g.setStroke(new BasicStroke(1f));
                g.draw(forma);
            }
            if (isFocusOwner() && isEnabled()) {                  // anel de foco do teclado (nunca removido)
                g.setColor(principal ? Color.WHITE : PRIMARIA);
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Float(3, 3, getWidth() - 7, getHeight() - 7, raio * 2f - 4, raio * 2f - 4));
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Selo em pílula (DESIGN.md 3.5 e 6.3). O texto sempre diz a situação por extenso: nunca só cor. */
    static class Selo extends JLabel {
        private final Color contorno;

        Selo(String texto, Color fundo, Color letra) { this(texto, fundo, letra, null); }

        Selo(String texto, Color fundo, Color letra, Color contorno) {
            super(texto);
            this.contorno = contorno;
            setFont(fonte(Font.BOLD, 12));
            setForeground(letra);
            setBackground(fundo);
            setOpaque(false);
            setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 11, 3, 11));
        }

        /** Exige ação hoje ("Devolução hoje", "Inadimplente", "Sem estoque"). */
        static Selo urgente(String t) { return new Selo(t, PRIMARIA, Color.WHITE); }
        /** Situação comum ("Vence em 2 dias", "Aguardando entrada"). */
        static Selo normal(String t)  { return new Selo(t, ROSA_CLARO, PRIMARIA_ESCURA); }
        /** Situação resolvida ("Quitado", "Em dia", "Finalizada"). */
        static Selo neutro(String t)  { return new Selo(t, SUPERFICIE, TEXTO, BORDA_SELO); }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            suave(g);
            g.setColor(getBackground());
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
            if (contorno != null) {
                g.setColor(contorno);
                g.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }
}
