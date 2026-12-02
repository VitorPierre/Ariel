package view;

import controller.RelatorioController.Relatorio;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.CenterTextMode;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.RingPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * VIEW: constrói gráficos JFreeChart estilizados com a paleta "Modo Análise" (Tema.java)
 * para todos os tipos de relatório de RelatorioController.
 * Suporta o modo Duplo (2 gráficos complementares lado a lado) e formatos individuais
 * (Barras, Pizza, Rosca e Linha) para qualquer relatório.
 */
final class GraficosRelatorio {

    enum Modo {
        DUPLO("Duplo (2 gráficos)"),
        BARRAS("Barras"),
        PIZZA("Pizza"),
        ROSCA("Rosca"),
        LINHA("Linha");

        final String rotulo;
        Modo(String rotulo) { this.rotulo = rotulo; }
        @Override public String toString() { return rotulo; }
    }

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private static Color[] paleta() {
        return new Color[]{
                Tema.GRAFICO_1,         // roxo principal
                Tema.GRAFICO_2,         // laranja
                Tema.GRAFICO_3,         // aqua (verde-azulado)
                Tema.GRAFICO_4,         // azul
                Tema.GRAFICO_5          // roxo escuro (reforço)
        };
    }

    private GraficosRelatorio() {}

    /** Compatibilidade: devolve o primeiro gráfico do relatório. */
    static JFreeChart criar(Relatorio r) {
        JFreeChart[] lista = criar(r, Modo.DUPLO);
        return lista.length > 0 ? lista[0] : null;
    }

    /**
     * Cria um ou dois gráficos para o relatório conforme o modo escolhido.
     * Devolve array vazio se não houver dados numéricos para plotar.
     */
    static JFreeChart[] criar(Relatorio r, Modo modo) {
        return criar(r, modo, false);
    }

    /**
     * Renderiza os gráficos do relatório em alta resolução (fundo branco, paleta clara de impressão)
     * prontos para incorporar na exportação PDF — mesmo se o usuário estiver no modo escuro.
     */
    static List<java.awt.image.BufferedImage> imagensParaPdf(Relatorio r, Modo modo) {
        JFreeChart[] charts = criar(r, modo, true);
        List<java.awt.image.BufferedImage> imagens = new ArrayList<>(charts.length);
        for (JFreeChart c : charts) {
            imagens.add(c.createBufferedImage(1200, 680));
        }
        return imagens;
    }

    private static JFreeChart[] criar(Relatorio r, Modo modo, boolean impressao) {
        if (r == null || r.tipo == null || r.linhas.isEmpty()) return new JFreeChart[0];
        Modo m = modo == null ? Modo.DUPLO : modo;
        List<JFreeChart> charts = new ArrayList<>();
        if (m == Modo.DUPLO) {
            adicionar(charts, principalDuplo(r));
            adicionar(charts, secundarioDuplo(r));
        } else {
            adicionar(charts, noFormato(r, m));
        }
        for (JFreeChart c : charts) estilizar(c, impressao);
        return charts.toArray(new JFreeChart[0]);
    }

    private static void adicionar(List<JFreeChart> lista, JFreeChart c) {
        if (c != null) lista.add(c);
    }

    // ================= Modo DUPLO (2 gráficos complementares por relatório) =================

    private static JFreeChart principalDuplo(Relatorio r) {
        return switch (r.tipo) {
            case FATURAMENTO   -> faturamentoPorForma(r, false);
            case LOCACOES      -> locacoesBarras(r);
            case PRODUTOS      -> produtosBarras(r);
            case OCORRENCIAS   -> ocorrenciasPorTipoQtd(r, false);
            case DEMANDA       -> demandaBarras(r);
            case INADIMPLENCIA -> inadimplenciaBarras(r);
            case FLUXO_CAIXA   -> fluxoCaixaLinhas(r);
            case AGENDA        -> agendaBarras(r);
        };
    }

    private static JFreeChart secundarioDuplo(Relatorio r) {
        return switch (r.tipo) {
            case FATURAMENTO   -> faturamentoPorDataBarras(r);
            case LOCACOES      -> locacoesPorEtapaCircular(r, true);
            case PRODUTOS      -> produtosCircular(r, true);
            case OCORRENCIAS   -> ocorrenciasPorTipoValorBarras(r);
            case DEMANDA       -> demandaCircular(r, true);
            case INADIMPLENCIA -> inadimplenciaCircular(r, true);
            case FLUXO_CAIXA   -> fluxoCaixaPorFormaBarras(r);
            case AGENDA        -> agendaCircular(r, true);
        };
    }

    // ================= Formatos individuais (qualquer relatório em Barras/Pizza/Rosca/Linha) =================

    private static JFreeChart noFormato(Relatorio r, Modo modo) {
        return switch (modo) {
            case BARRAS -> switch (r.tipo) {
                case FATURAMENTO   -> faturamentoPorDataBarras(r);
                case LOCACOES      -> locacoesBarras(r);
                case PRODUTOS      -> produtosBarras(r);
                case OCORRENCIAS   -> ocorrenciasPorTipoValorBarras(r);
                case DEMANDA       -> demandaBarras(r);
                case INADIMPLENCIA -> inadimplenciaBarras(r);
                case FLUXO_CAIXA   -> fluxoCaixaDiarioBarras(r);
                case AGENDA        -> agendaBarras(r);
            };
            case PIZZA, ROSCA -> {
                boolean rosca = modo == Modo.ROSCA;
                yield switch (r.tipo) {
                    case FATURAMENTO   -> faturamentoPorForma(r, rosca);
                    case LOCACOES      -> locacoesPorEtapaCircular(r, rosca);
                    case PRODUTOS      -> produtosCircular(r, rosca);
                    case OCORRENCIAS   -> ocorrenciasPorTipoQtd(r, rosca);
                    case DEMANDA       -> demandaCircular(r, rosca);
                    case INADIMPLENCIA -> inadimplenciaCircular(r, rosca);
                    case FLUXO_CAIXA   -> fluxoCaixaPorFormaCircular(r, rosca);
                    case AGENDA        -> agendaCircular(r, rosca);
                };
            }
            case LINHA -> switch (r.tipo) {
                case FATURAMENTO   -> faturamentoPorDataLinha(r);
                case LOCACOES      -> locacoesLinha(r);
                case PRODUTOS      -> produtosLinha(r);
                case OCORRENCIAS   -> ocorrenciasPorTipoValorLinha(r);
                case DEMANDA       -> demandaLinha(r);
                case INADIMPLENCIA -> inadimplenciaLinha(r);
                case FLUXO_CAIXA   -> fluxoCaixaLinhas(r);
                case AGENDA        -> agendaLinha(r);
            };
            default -> principalDuplo(r);
        };
    }

    // ---------- 1. Faturamento ----------

    private static JFreeChart faturamentoPorForma(Relatorio r, boolean rosca) {
        Map<String, Double> porForma = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 6) continue;
            porForma.merge(l[4], moeda(l[5]), Double::sum);
        }
        return criarCircular("Faturamento por forma de pagamento", porForma, true, rosca);
    }

    private static DefaultCategoryDataset dsFaturamentoPorData(Relatorio r) {
        Map<String, Double> porData = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 6) continue;
            String data = l[0].length() >= 5 ? l[0].substring(0, 5) : l[0];
            porData.merge(data, moeda(l[5]), Double::sum);
        }
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, Double> e : porData.entrySet()) {
            if (e.getValue() > 0) ds.addValue(e.getValue(), "Recebido", e.getKey());
        }
        return ds;
    }

    private static JFreeChart faturamentoPorDataBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsFaturamentoPorData(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Faturamento por data", "Data", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        return c;
    }

    private static JFreeChart faturamentoPorDataLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsFaturamentoPorData(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Evolução do faturamento por data", "Data", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        configurarLinha(c);
        return c;
    }

    // ---------- 2. Locações ----------

    private static DefaultCategoryDataset dsLocacoesPorEtapa(Relatorio r) {
        Map<String, double[]> porEtapa = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 7) continue;
            double[] acc = porEtapa.computeIfAbsent(l[2], k -> new double[2]);
            acc[0] += moeda(l[5]);
            acc[1] += moeda(l[6]);
        }
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, double[]> e : porEtapa.entrySet()) {
            ds.addValue(e.getValue()[0], "Pago", e.getKey());
            ds.addValue(e.getValue()[1], "A receber", e.getKey());
        }
        return ds;
    }

    private static JFreeChart locacoesBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsLocacoesPorEtapa(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Valores das locações por etapa", "Etapa", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, true, true, false);
        aplicarEixoMoeda(c);
        return c;
    }

    private static JFreeChart locacoesLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsLocacoesPorEtapa(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Pago × A receber por etapa", "Etapa", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, true, true, false);
        aplicarEixoMoeda(c);
        configurarLinha(c);
        return c;
    }

    private static JFreeChart locacoesPorEtapaCircular(Relatorio r, boolean rosca) {
        Map<String, Double> qtd = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 3) continue;
            qtd.merge(l[2], 1.0, Double::sum);
        }
        return criarCircular("Quantidade de locações por etapa", qtd, false, rosca);
    }

    // ---------- 3. Produtos ----------

    private static DefaultCategoryDataset dsProdutos(Relatorio r) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        int limite = Math.min(10, r.linhas.size());
        for (int i = 0; i < limite; i++) {
            String[] l = r.linhas.get(i);
            if (l.length < 3) continue;
            ds.addValue(inteiro(l[2]), "Unidades locadas", truncar(l[0], 24));
        }
        return ds;
    }

    private static JFreeChart produtosBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsProdutos(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Produtos mais locados (Top " + ds.getColumnCount() + ")",
                "Produto", "Qtd. locada", ds, PlotOrientation.HORIZONTAL, false, true, false);
        aplicarEixoInteiro(c);
        return c;
    }

    private static JFreeChart produtosLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsProdutos(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Volume locado por produto (Top " + ds.getColumnCount() + ")",
                "Produto", "Qtd. locada", ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoInteiro(c);
        configurarLinha(c);
        return c;
    }

    private static JFreeChart produtosCircular(Relatorio r, boolean rosca) {
        Map<String, Double> dados = new LinkedHashMap<>();
        double outros = 0;
        for (int i = 0; i < r.linhas.size(); i++) {
            String[] l = r.linhas.get(i);
            if (l.length < 3) continue;
            int q = inteiro(l[2]);
            if (q <= 0) continue;
            if (i < 6) dados.merge(truncar(l[0], 22), (double) q, Double::sum);
            else outros += q;
        }
        if (outros > 0) dados.put("Outros", outros);
        return criarCircular("Participação dos produtos locados", dados, false, rosca);
    }

    // ---------- 4. Ocorrências ----------

    private static JFreeChart ocorrenciasPorTipoQtd(Relatorio r, boolean rosca) {
        Map<String, Double> porTipo = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 4) continue;
            porTipo.merge(l[3], 1.0, Double::sum);
        }
        return criarCircular("Ocorrências por tipo (quantidade)", porTipo, false, rosca);
    }

    private static DefaultCategoryDataset dsOcorrenciasValor(Relatorio r) {
        Map<String, Double> valorPorTipo = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 6) continue;
            valorPorTipo.merge(l[3], moeda(l[5]), Double::sum);
        }
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, Double> e : valorPorTipo.entrySet()) {
            ds.addValue(e.getValue(), "Valor cobrado", e.getKey());
        }
        return ds;
    }

    private static JFreeChart ocorrenciasPorTipoValorBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsOcorrenciasValor(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Valor cobrado em ocorrências por tipo", "Tipo", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        return c;
    }

    private static JFreeChart ocorrenciasPorTipoValorLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsOcorrenciasValor(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Valor cobrado em ocorrências por tipo", "Tipo", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        configurarLinha(c);
        return c;
    }

    // ---------- 5. Demanda por tema ----------

    private static DefaultCategoryDataset dsDemanda(Relatorio r) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (String[] l : r.linhas) {
            if (l.length < 3) continue;
            String tema = truncar(l[0], 22);
            ds.addValue(inteiro(l[1]), "Clientes distintos", tema);
            ds.addValue(inteiro(l[2]), "Orçamentos", tema);
        }
        return ds;
    }

    private static JFreeChart demandaBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsDemanda(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Demanda por tema", "Tema", "Quantidade",
                ds, PlotOrientation.VERTICAL, true, true, false);
        aplicarEixoInteiro(c);
        return c;
    }

    private static JFreeChart demandaLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsDemanda(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Demanda por tema", "Tema", "Quantidade",
                ds, PlotOrientation.VERTICAL, true, true, false);
        aplicarEixoInteiro(c);
        configurarLinha(c);
        return c;
    }

    private static JFreeChart demandaCircular(Relatorio r, boolean rosca) {
        Map<String, Double> porTema = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 3) continue;
            int orcs = inteiro(l[2]);
            if (orcs > 0) porTema.merge(truncar(l[0], 22), (double) orcs, Double::sum);
        }
        return criarCircular("Participação de orçamentos por tema", porTema, false, rosca);
    }

    // ---------- 6. Inadimplência ----------

    private static DefaultCategoryDataset dsInadimplencia(Relatorio r) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        int limite = Math.min(10, r.linhas.size());
        for (int i = 0; i < limite; i++) {
            String[] l = r.linhas.get(i);
            if (l.length < 7) continue;
            double v = moeda(l[6]);
            if (v > 0) ds.addValue(v, "Total em aberto", truncar(l[0], 24));
        }
        return ds;
    }

    private static JFreeChart inadimplenciaBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsInadimplencia(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Valores em aberto por cliente", "Cliente", "Valor em aberto (R$)",
                ds, PlotOrientation.HORIZONTAL, false, true, false);
        aplicarEixoMoeda(c);
        return c;
    }

    private static JFreeChart inadimplenciaLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsInadimplencia(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Valores em aberto por cliente", "Cliente", "Valor em aberto (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        configurarLinha(c);
        return c;
    }

    private static JFreeChart inadimplenciaCircular(Relatorio r, boolean rosca) {
        Map<String, Double> porCliente = new LinkedHashMap<>();
        double outros = 0;
        int n = 0;
        for (String[] l : r.linhas) {
            if (l.length < 7) continue;
            double v = moeda(l[6]);
            if (v <= 0) continue;
            if (n < 6) porCliente.merge(truncar(l[0], 22), v, Double::sum);
            else outros += v;
            n++;
        }
        if (outros > 0) porCliente.put("Outros", outros);
        return criarCircular("Concentração de valores em aberto", porCliente, true, rosca);
    }

    // ---------- 7. Fluxo de caixa ----------

    private static DefaultCategoryDataset dsFluxoCaixa(Relatorio r) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        int cols = r.colunas.length;
        if (cols < 3) return ds;
        for (String[] l : r.linhas) {
            if (l.length < cols) continue;
            String data = l[0].length() >= 5 ? l[0].substring(0, 5) : l[0];
            ds.addValue(moeda(l[cols - 2]), "Total do dia", data);
            ds.addValue(moeda(l[cols - 1]), "Acumulado", data);
        }
        return ds;
    }

    private static JFreeChart fluxoCaixaLinhas(Relatorio r) {
        DefaultCategoryDataset ds = dsFluxoCaixa(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Fluxo de caixa no período", "Data", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, true, true, false);
        aplicarEixoMoeda(c);
        configurarLinha(c);
        return c;
    }

    private static JFreeChart fluxoCaixaDiarioBarras(Relatorio r) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        int cols = r.colunas.length;
        if (cols < 3) return null;
        for (String[] l : r.linhas) {
            if (l.length < cols) continue;
            String data = l[0].length() >= 5 ? l[0].substring(0, 5) : l[0];
            ds.addValue(moeda(l[cols - 2]), "Total do dia", data);
        }
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Entradas diárias no caixa", "Data", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        return c;
    }

    private static Map<String, Double> mapaFluxoPorForma(Relatorio r) {
        Map<String, Double> porForma = new LinkedHashMap<>();
        int cols = r.colunas.length;
        if (cols < 4) return porForma;
        for (int c = 1; c < cols - 2; c++) {
            double soma = 0;
            for (String[] l : r.linhas) if (c < l.length) soma += moeda(l[c]);
            if (soma > 0) porForma.put(r.colunas[c], soma);
        }
        return porForma;
    }

    private static JFreeChart fluxoCaixaPorFormaBarras(Relatorio r) {
        Map<String, Double> porForma = mapaFluxoPorForma(r);
        if (porForma.isEmpty()) return fluxoCaixaDiarioBarras(r);
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, Double> e : porForma.entrySet()) ds.addValue(e.getValue(), "Recebido", e.getKey());
        JFreeChart c = ChartFactory.createBarChart("Entradas por forma de pagamento", "Forma", "Valor (R$)",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoMoeda(c);
        return c;
    }

    private static JFreeChart fluxoCaixaPorFormaCircular(Relatorio r, boolean rosca) {
        return criarCircular("Distribuição das entradas por forma", mapaFluxoPorForma(r), true, rosca);
    }

    // ---------- 8. Agenda ----------

    private static Map<String, Double> mapaAgenda(Relatorio r) {
        Map<String, Double> porMov = new LinkedHashMap<>();
        for (String[] l : r.linhas) {
            if (l.length < 2) continue;
            porMov.merge(l[1], 1.0, Double::sum);
        }
        return porMov;
    }

    private static DefaultCategoryDataset dsAgenda(Relatorio r) {
        DefaultCategoryDataset ds = new DefaultCategoryDataset();
        for (Map.Entry<String, Double> e : mapaAgenda(r).entrySet()) {
            ds.addValue(e.getValue().intValue(), "Movimentos", e.getKey());
        }
        return ds;
    }

    private static JFreeChart agendaBarras(Relatorio r) {
        DefaultCategoryDataset ds = dsAgenda(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createBarChart("Movimentos na agenda", "Tipo de movimento", "Quantidade",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoInteiro(c);
        return c;
    }

    private static JFreeChart agendaLinha(Relatorio r) {
        DefaultCategoryDataset ds = dsAgenda(r);
        if (ds.getColumnCount() == 0) return null;
        JFreeChart c = ChartFactory.createLineChart("Movimentos na agenda", "Tipo de movimento", "Quantidade",
                ds, PlotOrientation.VERTICAL, false, true, false);
        aplicarEixoInteiro(c);
        configurarLinha(c);
        return c;
    }

    private static JFreeChart agendaCircular(Relatorio r, boolean rosca) {
        return criarCircular("Distribuição dos movimentos na agenda", mapaAgenda(r), false, rosca);
    }

    // ================= Auxiliares de construção =================

    private static JFreeChart criarCircular(String titulo, Map<String, Double> dados, boolean emMoeda, boolean rosca) {
        DefaultPieDataset<String> ds = new DefaultPieDataset<>();
        for (Map.Entry<String, Double> e : dados.entrySet()) {
            if (e.getValue() > 0) ds.setValue(e.getKey(), e.getValue());
        }
        if (ds.getItemCount() == 0) return null;
        JFreeChart chart = rosca
                ? ChartFactory.createRingChart(titulo, ds, true, true, false)
                : ChartFactory.createPieChart(titulo, ds, true, true, false);
        @SuppressWarnings("unchecked")
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        NumberFormat nf = emMoeda ? formatoMoeda() : NumberFormat.getIntegerInstance(PT_BR);
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: {1} ({2})", nf, NumberFormat.getPercentInstance(PT_BR)));
        return chart;
    }

    private static void configurarLinha(JFreeChart chart) {
        CategoryPlot plot = chart.getCategoryPlot();
        LineAndShapeRenderer ren = (LineAndShapeRenderer) plot.getRenderer();
        ren.setDefaultShapesVisible(true);
        for (int i = 0; i < 5; i++) ren.setSeriesStroke(i, new BasicStroke(2.5f));
    }

    // ================= Estilização (DESIGN.md / Tema.java) =================

    private static Color[] paletaImpressao() {
        return new Color[]{
                new Color(0x6D28D9),    // roxo principal
                new Color(0xF47230),    // laranja
                new Color(0x00B894),    // aqua
                new Color(0x257DE0),    // azul
                new Color(0x4C1D95)     // roxo escuro
        };
    }

    private static void estilizar(JFreeChart chart, boolean impressao) {
        Color superficie = impressao ? Color.WHITE : Tema.SUPERFICIE;
        Color texto      = impressao ? new Color(0x3B1F2B) : Tema.TEXTO;
        Color textoSuave = impressao ? new Color(0x7A5C68) : Tema.TEXTO_SUAVE;
        Color bordaSecao = impressao ? new Color(0xF6DCE5) : Tema.BORDA_SECAO;
        Color linhaGrade = impressao ? new Color(0xFBE9EF) : Tema.LINHA_TABELA;
        Color fundoRot   = impressao ? new Color(0xDDD6FE) : Tema.GRAFICO_6;
        Color[] pal      = impressao ? paletaImpressao() : paleta();

        chart.setAntiAlias(true);
        chart.setTextAntiAlias(true);
        chart.setBackgroundPaint(superficie);
        if (chart.getTitle() != null) {
            chart.getTitle().setFont(Tema.titulo(Font.BOLD, impressao ? 20 : 15));
            chart.getTitle().setPaint(texto);
        }
        if (chart.getLegend() != null) {
            chart.getLegend().setItemFont(Tema.fonte(Font.PLAIN, impressao ? 15 : 12));
            chart.getLegend().setItemPaint(texto);
            chart.getLegend().setBackgroundPaint(superficie);
            chart.getLegend().setFrame(org.jfree.chart.block.BlockBorder.NONE);
        }

        if (chart.getPlot() instanceof CategoryPlot plot) {
            plot.setBackgroundPaint(superficie);
            plot.setOutlineVisible(false);
            plot.setRangeGridlinePaint(linhaGrade);
            plot.setRangeGridlineStroke(new BasicStroke(1f));
            plot.setDomainGridlinesVisible(false);

            CategoryAxis eixoX = plot.getDomainAxis();
            eixoX.setLabelFont(Tema.fonte(Font.BOLD, impressao ? 15 : 12));
            eixoX.setLabelPaint(textoSuave);
            eixoX.setTickLabelFont(Tema.fonte(Font.PLAIN, impressao ? 14 : 11));
            eixoX.setTickLabelPaint(texto);
            eixoX.setAxisLinePaint(bordaSecao);
            if (plot.getOrientation() == PlotOrientation.VERTICAL && plot.getDataset().getColumnCount() > 4) {
                eixoX.setCategoryLabelPositions(CategoryLabelPositions.UP_45);
            }

            NumberAxis eixoY = (NumberAxis) plot.getRangeAxis();
            eixoY.setLabelFont(Tema.fonte(Font.BOLD, impressao ? 15 : 12));
            eixoY.setLabelPaint(textoSuave);
            eixoY.setTickLabelFont(Tema.fonte(Font.PLAIN, impressao ? 14 : 11));
            eixoY.setTickLabelPaint(texto);
            eixoY.setAxisLinePaint(bordaSecao);

            if (plot.getRenderer() instanceof BarRenderer br) {
                br.setBarPainter(new StandardBarPainter());
                br.setShadowVisible(false);
                br.setMaximumBarWidth(0.20);
                for (int i = 0; i < pal.length; i++) br.setSeriesPaint(i, pal[i]);
            } else {
                for (int i = 0; i < pal.length; i++) plot.getRenderer().setSeriesPaint(i, pal[i]);
            }
        } else if (chart.getPlot() instanceof PiePlot<?> plot) {
            plot.setBackgroundPaint(superficie);
            plot.setOutlineVisible(false);
            plot.setShadowPaint(null);
            plot.setLabelFont(Tema.fonte(Font.PLAIN, impressao ? 14 : 11));
            plot.setLabelPaint(texto);
            plot.setLabelBackgroundPaint(fundoRot);
            plot.setLabelOutlinePaint(bordaSecao);
            plot.setLabelLinkPaint(textoSuave);
            plot.setLabelShadowPaint(null);
            plot.setSectionOutlinesVisible(true);
            plot.setDefaultSectionOutlinePaint(superficie);
            plot.setDefaultSectionOutlineStroke(new BasicStroke(1.5f));
            if (plot instanceof RingPlot rp) {
                rp.setSectionDepth(0.38);
                rp.setSeparatorsVisible(true);
                rp.setSeparatorPaint(superficie);
                rp.setSeparatorStroke(new BasicStroke(2f));
                rp.setCenterTextMode(CenterTextMode.NONE);
            }
            int idx = 0;
            for (Object key : plot.getDataset().getKeys()) {
                plot.setSectionPaint((Comparable<?>) key, pal[idx % pal.length]);
                idx++;
            }
        }
    }

    private static void aplicarEixoMoeda(JFreeChart chart) {
        NumberAxis y = (NumberAxis) chart.getCategoryPlot().getRangeAxis();
        y.setNumberFormatOverride(formatoMoeda());
    }

    private static void aplicarEixoInteiro(JFreeChart chart) {
        NumberAxis y = (NumberAxis) chart.getCategoryPlot().getRangeAxis();
        y.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
    }

    private static NumberFormat formatoMoeda() {
        return new DecimalFormat("R$ #,##0.00", new DecimalFormatSymbols(PT_BR));
    }

    private static double moeda(String texto) {
        if (texto == null) return 0;
        String limpo = texto.replaceAll("[^0-9,-]", "").replace(",", ".");
        try { return Double.parseDouble(limpo); } catch (NumberFormatException e) { return 0; }
    }

    private static int inteiro(String texto) {
        if (texto == null) return 0;
        try { return Integer.parseInt(texto.trim()); } catch (NumberFormatException e) { return 0; }
    }

    private static String truncar(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
