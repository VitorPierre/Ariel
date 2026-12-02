package util;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Gerador de PDF em Java puro (PDF 1.4, sem bibliotecas externas) com identidade visual
 * Ariel · Conto de Fadas: cabeçalho com logo, tabelas estilizadas com cabeçalho rosa e listras,
 * caixa de resumo destacada, gráficos em alta resolução com moldura e rodapé paginado.
 */
public final class Pdf {

    private static final Charset WIN = Charset.forName("windows-1252");
    private static final double LARGURA = 595, ALTURA = 842, MARGEM = 44, RODAPE = 42;
    private static final double LARGURA_UTIL = LARGURA - 2 * MARGEM;

    // Paleta oficial (Tema.java — modo claro de impressão)
    private static final Color COR_PRIMARIA       = new Color(0xC2255C);
    private static final Color COR_PRIMARIA_ESC   = new Color(0xA61E4D);
    private static final Color COR_ROSA_CLARO     = new Color(0xFFF0F5);
    private static final Color COR_ZEBRA          = new Color(0xFFF8FA);
    private static final Color COR_BORDA          = new Color(0xF0CCD9);
    private static final Color COR_TEXTO          = new Color(0x3B1F2B);
    private static final Color COR_TEXTO_SUAVE    = new Color(0x7A5C68);
    private static final Color COR_BRANCO         = Color.WHITE;

    private static BufferedImage logoCache;
    private static boolean logoCarregada = false;

    private enum Estilo {
        NORMAL("F1", 0.50), NEGRITO("F2", 0.54), MONO("F3", 0.60);
        final String fonte; final double largura;
        Estilo(String f, double l) { fonte = f; largura = l; }
    }

    private sealed interface Elemento
            permits Linha, BlocoCabecalho, BlocoSecao, BlocoLinhaTabela, BlocoResumo, BlocoImagem, BlocoNota {
        double altura();
    }

    private record Linha(Estilo estilo, double tamanho, Color cor, String texto) implements Elemento {
        @Override public double altura() { return tamanho * 1.42; }
    }

    private record BlocoCabecalho(String titulo, String subtitulo, String meta, byte[] logoJpeg, int logoW, int logoH) implements Elemento {
        @Override public double altura() { return 86; }
    }

    private record BlocoSecao(String titulo) implements Elemento {
        @Override public double altura() { return 26; }
    }

    private record BlocoLinhaTabela(String[] celulas, double[] larguras, boolean[] direita, boolean cabecalho, boolean par, double h) implements Elemento {
        @Override public double altura() { return h; }
    }

    private record BlocoResumo(String titulo, List<String> linhasTexto) implements Elemento {
        @Override public double altura() { return 24 + linhasTexto.size() * 14.5 + 14; }
    }

    private record BlocoImagem(byte[] jpeg, int pxW, int pxH, double ptW, double ptH, boolean moldura) implements Elemento {
        @Override public double altura() { return ptH + (moldura ? 22 : 12); }
    }

    private record BlocoNota(List<String> linhasTexto) implements Elemento {
        @Override public double altura() { return 14 + linhasTexto.size() * 12.0; }
    }

    private final List<Elemento> elementos = new ArrayList<>();
    private String tituloCabecalhoContinuacao = "";

    // ================= API de alto nível (identidade visual) =================

    /** Cabeçalho principal estilizado com faixa rosa, logo Ariel, título e metadados. */
    public Pdf cabecalhoMarca(String titulo, String subtitulo, String meta) {
        this.tituloCabecalhoContinuacao = titulo == null ? "" : titulo;
        byte[] logoJpeg = null;
        int lw = 0, lh = 0;
        BufferedImage logo = carregarLogo();
        if (logo != null && logo.getWidth() > 1) {
            try {
                logoJpeg = codificarJpeg(logo, COR_ROSA_CLARO);
                lw = logo.getWidth();
                lh = logo.getHeight();
            } catch (IOException ignorado) { }
        }
        elementos.add(new BlocoCabecalho(
                titulo == null ? "" : titulo,
                subtitulo == null ? "" : subtitulo,
                meta == null ? "" : meta,
                logoJpeg, lw, lh));
        return this;
    }

    /** Título de seção com linha divisória rosa suave. */
    public Pdf secao(String titulo) {
        elementos.add(new BlocoSecao(titulo == null ? "" : titulo));
        return this;
    }

    /**
     * Tabela estilizada: cabeçalho rosa com texto branco (repetido em novas páginas),
     * linhas alternadas (zebra), alinhamento à direita para colunas numéricas/monetárias.
     */
    public Pdf tabela(String[] colunas, List<String[]> linhas) {
        if (colunas == null || colunas.length == 0) return this;
        int n = colunas.length;
        double[] pesos = new double[n];
        boolean[] direita = new boolean[n];
        for (int c = 0; c < n; c++) {
            pesos[c] = Math.max(6, Math.min(26, colunas[c].length() + 2));
            int num = 0, tot = 0;
            for (String[] l : linhas) {
                if (c >= l.length || l[c] == null) continue;
                String v = l[c].trim();
                if (!v.isEmpty()) {
                    pesos[c] = Math.max(pesos[c], Math.min(30, v.length() + 1));
                    tot++;
                    if (ehNumerico(v)) num++;
                }
            }
            direita[c] = tot > 0 && num * 2 >= tot;
        }
        double soma = 0;
        for (double p : pesos) soma += p;
        double[] largs = new double[n];
        for (int c = 0; c < n; c++) largs[c] = LARGURA_UTIL * (pesos[c] / soma);

        elementos.add(new BlocoLinhaTabela(colunas, largs, direita, true, false, 22));
        if (linhas.isEmpty()) {
            elementos.add(new Linha(Estilo.NORMAL, 9, COR_TEXTO_SUAVE, "Nenhum registro encontrado no período."));
            return espaco();
        }
        for (int i = 0; i < linhas.size(); i++) {
            String[] row = new String[n];
            String[] src = linhas.get(i);
            for (int c = 0; c < n; c++) row[c] = c < src.length && src[c] != null ? src[c] : "";
            elementos.add(new BlocoLinhaTabela(row, largs, direita, false, i % 2 == 1, 19));
        }
        return espaco();
    }

    /** Caixa destacada com barra lateral rosa para totais/resumo do relatório. */
    public Pdf caixaResumo(String titulo, List<String> itens) {
        if (itens == null || itens.isEmpty()) return this;
        List<String> quebradas = new ArrayList<>();
        for (String item : itens) {
            quebradas.addAll(quebrarTexto(item, Estilo.NEGRITO, 9.5, LARGURA_UTIL - 28));
        }
        elementos.add(new BlocoResumo(titulo == null ? "RESUMO" : titulo, quebradas));
        return this;
    }

    /** Nota discreta (critério / rodapé explicativo). */
    public Pdf nota(String texto) {
        if (texto == null || texto.isBlank()) return this;
        elementos.add(new BlocoNota(quebrarTexto(texto, Estilo.NORMAL, 8.5, LARGURA_UTIL)));
        return this;
    }

    /** Incorpora uma imagem centralizada com moldura suave e altura máxima (em pontos PDF). */
    public Pdf imagem(BufferedImage img) throws IOException {
        return imagem(img, 290, true);
    }

    /** Incorpora uma imagem centralizada com altura máxima (em pontos PDF). */
    public Pdf imagem(BufferedImage img, double alturaMaxPts) throws IOException {
        return imagem(img, alturaMaxPts, true);
    }

    public Pdf imagem(BufferedImage img, double alturaMaxPts, boolean moldura) throws IOException {
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) return this;
        byte[] jpeg = codificarJpeg(img, Color.WHITE);
        double pad = moldura ? 12 : 0;
        double maxW = LARGURA_UTIL - pad;
        double maxH = Math.min(alturaMaxPts, ALTURA - MARGEM - RODAPE - 48) - pad;
        double escala = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
        double ptW = img.getWidth() * escala;
        double ptH = img.getHeight() * escala;
        elementos.add(new BlocoImagem(jpeg, img.getWidth(), img.getHeight(), ptW, ptH, moldura));
        return this;
    }

    // ================= API simples (compatível com contratos e recibos) =================

    /** Título grande (também cria faixa de marca quando usado sem cabecalhoMarca). */
    public Pdf titulo(String t) {
        if (tituloCabecalhoContinuacao.isEmpty()) this.tituloCabecalhoContinuacao = t == null ? "" : t;
        adicionar(Estilo.NEGRITO, 15, COR_PRIMARIA_ESC, t);
        return espaco();
    }

    /** Subtítulo em negrito na cor da marca. */
    public Pdf subtitulo(String t) {
        elementos.add(new BlocoSecao(t == null ? "" : t));
        return this;
    }

    /** Texto normal (quebra automática). */
    public Pdf texto(String t) { adicionar(Estilo.NORMAL, 9.8, COR_TEXTO, t); return this; }

    /** Texto em fonte de máquina de escrever (alinha colunas). */
    public Pdf mono(String t) { adicionar(Estilo.MONO, 8.8, COR_TEXTO, t); return this; }

    public Pdf espaco() { elementos.add(new Linha(Estilo.NORMAL, 8, COR_TEXTO, "")); return this; }

    private void adicionar(Estilo e, double tam, Color cor, String t) {
        for (String s : quebrarTexto(t, e, tam, LARGURA_UTIL)) {
            elementos.add(new Linha(e, tam, cor, s));
        }
    }

    private static List<String> quebrarTexto(String t, Estilo e, double tam, double larguraMax) {
        List<String> r = new ArrayList<>();
        if (t == null) t = "";
        int max = Math.max(16, (int) (larguraMax / (tam * e.largura)));
        for (String bruta : t.split("\n", -1)) {
            String resto = bruta;
            while (resto.length() > max) {
                int corte = resto.lastIndexOf(' ', max);
                if (corte < max / 2) corte = max;
                r.add(resto.substring(0, corte));
                resto = resto.substring(corte).stripLeading();
            }
            r.add(resto);
        }
        return r;
    }

    private static boolean ehNumerico(String v) {
        if (v.startsWith("R$") || v.startsWith("-R$") || v.endsWith("%")) return true;
        return v.matches("[-+]?\\d+([.,]\\d+)?");
    }

    // ================= Geração do arquivo PDF 1.4 =================

    /** Grava o arquivo (cria as pastas que faltarem). */
    public void gravar(Path destino) throws IOException {
        // 1) Paginação inteligente (repete cabeçalho da tabela em novas páginas e evita órfãos de seção)
        List<List<Elemento>> paginas = new ArrayList<>();
        List<Elemento> atual = new ArrayList<>();
        double topoNormal = ALTURA - MARGEM;
        double topoCont = ALTURA - MARGEM - 24;
        double y = topoNormal;
        BlocoLinhaTabela ultimoCabTabela = null;

        for (int idx = 0; idx < elementos.size(); idx++) {
            Elemento el = elementos.get(idx);
            if (el instanceof BlocoLinhaTabela lt) {
                if (lt.cabecalho) ultimoCabTabela = lt;
            } else {
                ultimoCabTabela = null;
            }

            double alt = el.altura();
            // Evita cabeçalho de seção sozinho no fim da página
            double altNecessaria = alt;
            if (el instanceof BlocoSecao && idx + 1 < elementos.size()) {
                altNecessaria += Math.min(elementos.get(idx + 1).altura(), 90);
            }

            if (!atual.isEmpty() && y - altNecessaria < RODAPE + 12) {
                paginas.add(atual);
                atual = new ArrayList<>();
                y = topoCont;
                if (el instanceof BlocoLinhaTabela lt && !lt.cabecalho && ultimoCabTabela != null) {
                    atual.add(ultimoCabTabela);
                    y -= ultimoCabTabela.altura();
                }
            }
            atual.add(el);
            y -= alt;
        }
        paginas.add(atual);

        // 2) Monta os objetos PDF: 1 Catalog, 2 Pages, 3-5 Fonts, depois páginas/streams/imagens
        List<byte[]> objs = new ArrayList<>();
        objs.add(null);
        objs.add(null);
        objs.add(bytes("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));      // 3
        objs.add(bytes("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>")); // 4
        objs.add(bytes("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>"));        // 5

        List<Integer> idsPaginas = new ArrayList<>();
        int imgSeq = 0;
        int totalPaginas = paginas.size();

        for (int pIdx = 0; pIdx < totalPaginas; pIdx++) {
            List<Elemento> pag = paginas.get(pIdx);
            ByteArrayOutputStream c = new ByteArrayOutputStream();
            StringBuilder xobjs = new StringBuilder();
            double yy = pIdx == 0 ? topoNormal : topoCont;

            // Faixa discreta no topo das páginas 2+
            if (pIdx > 0) {
                desenharCabecalhoContinuacao(c, tituloCabecalhoContinuacao);
            }

            for (Elemento el : pag) {
                if (el instanceof BlocoCabecalho cab) {
                    imgSeq = desenharCabecalhoMarca(c, cab, yy, objs, xobjs, imgSeq);
                    yy -= cab.altura();
                } else if (el instanceof BlocoSecao sec) {
                    desenharSecao(c, sec, yy);
                    yy -= sec.altura();
                } else if (el instanceof BlocoLinhaTabela lt) {
                    desenharLinhaTabela(c, lt, yy);
                    yy -= lt.altura();
                } else if (el instanceof BlocoResumo res) {
                    desenharResumo(c, res, yy);
                    yy -= res.altura();
                } else if (el instanceof BlocoNota nota) {
                    desenharNota(c, nota, yy);
                    yy -= nota.altura();
                } else if (el instanceof BlocoImagem im) {
                    imgSeq++;
                    String nomeImg = "Im" + imgSeq;
                    int idImg = registrarImagem(objs, im.jpeg, im.pxW, im.pxH);
                    xobjs.append('/').append(nomeImg).append(' ').append(idImg).append(" 0 R ");

                    double pad = im.moldura ? 6 : 0;
                    double boxW = im.ptW + 2 * pad;
                    double boxH = im.ptH + 2 * pad;
                    double boxX = MARGEM + (LARGURA_UTIL - boxW) / 2.0;
                    double boxY = yy - boxH;

                    if (im.moldura) {
                        retangulo(c, boxX, boxY, boxW, boxH, COR_BRANCO, COR_BORDA, 0.8);
                    }
                    c.write(bytes(String.format(Locale.ROOT, "q %.2f 0 0 %.2f %.2f %.2f cm /%s Do Q\n",
                            im.ptW, im.ptH, boxX + pad, boxY + pad, nomeImg)));
                    yy -= im.altura();
                } else if (el instanceof Linha l) {
                    yy -= l.altura();
                    if (!l.texto.isEmpty()) {
                        textoPdf(c, l.estilo, l.tamanho, l.cor, MARGEM, yy + 3, l.texto);
                    }
                }
            }

            // Rodapé institucional em todas as páginas
            desenharRodape(c, pIdx + 1, totalPaginas);

            byte[] conteudo = c.toByteArray();
            int idConteudo = objs.size() + 1;
            ByteArrayOutputStream s = new ByteArrayOutputStream();
            s.write(bytes("<< /Length " + conteudo.length + " >>\nstream\n"));
            s.write(conteudo);
            s.write(bytes("\nendstream"));
            objs.add(s.toByteArray());

            int idPagina = objs.size() + 1;
            String xobjRes = xobjs.length() == 0 ? "" : " /XObject << " + xobjs + ">>";
            objs.add(bytes("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + LARGURA + " " + ALTURA + "] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >>" + xobjRes
                    + " >> /Contents " + idConteudo + " 0 R >>"));
            idsPaginas.add(idPagina);
        }

        objs.set(0, bytes("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder kids = new StringBuilder();
        for (int id : idsPaginas) kids.append(id).append(" 0 R ");
        objs.set(1, bytes("<< /Type /Pages /Kids [" + kids + "] /Count " + idsPaginas.size() + " >>"));

        // 3) Escreve o arquivo com xref
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(bytes("%PDF-1.4\n"));
        long[] pos = new long[objs.size() + 1];
        for (int i = 0; i < objs.size(); i++) {
            pos[i + 1] = out.size();
            out.write(bytes((i + 1) + " 0 obj\n"));
            out.write(objs.get(i));
            out.write(bytes("\nendobj\n"));
        }
        long xref = out.size();
        out.write(bytes("xref\n0 " + (objs.size() + 1) + "\n0000000000 65535 f \n"));
        for (int i = 1; i <= objs.size(); i++) out.write(bytes(String.format("%010d 00000 n \n", pos[i])));
        out.write(bytes("trailer\n<< /Size " + (objs.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n"));

        if (destino.getParent() != null) Files.createDirectories(destino.getParent());
        Files.write(destino, out.toByteArray());
    }

    // ================= Desenho dos blocos =================

    private int desenharCabecalhoMarca(ByteArrayOutputStream c, BlocoCabecalho cab, double yy,
                                       List<byte[]> objs, StringBuilder xobjs, int imgSeq) throws IOException {
        double hBox = 74;
        double yBox = yy - hBox;
        // Cartão rosa claro com borda suave + faixa rosa forte no topo
        retangulo(c, MARGEM, yBox, LARGURA_UTIL, hBox, COR_ROSA_CLARO, COR_BORDA, 0.8);
        retangulo(c, MARGEM, yy - 4, LARGURA_UTIL, 4, COR_PRIMARIA, null, 0);

        double xTexto = MARGEM + 14;
        if (cab.logoJpeg != null && cab.logoW > 0 && cab.logoH > 0) {
            imgSeq++;
            String nome = "Im" + imgSeq;
            int id = registrarImagem(objs, cab.logoJpeg, cab.logoW, cab.logoH);
            xobjs.append('/').append(nome).append(' ').append(id).append(" 0 R ");
            double maxH = 52, maxW = 56;
            double esc = Math.min(maxW / cab.logoW, maxH / cab.logoH);
            double dw = cab.logoW * esc, dh = cab.logoH * esc;
            double iy = yBox + (hBox - 4 - dh) / 2.0;
            c.write(bytes(String.format(Locale.ROOT, "q %.2f 0 0 %.2f %.2f %.2f cm /%s Do Q\n",
                    dw, dh, MARGEM + 12, iy, nome)));
            xTexto = MARGEM + 12 + dw + 12;
        }

        textoPdf(c, Estilo.NEGRITO, 8.5, COR_PRIMARIA_ESC, xTexto, yy - 20, "ARIEL · CONTO DE FADAS");
        textoPdf(c, Estilo.NEGRITO, 15.5, COR_TEXTO, xTexto, yy - 39, truncarLargura(cab.titulo, Estilo.NEGRITO, 15.5, MARGEM + LARGURA_UTIL - xTexto - 12));
        String linha3 = cab.subtitulo.isEmpty() ? cab.meta
                : (cab.meta.isEmpty() ? cab.subtitulo : cab.subtitulo + "   ·   " + cab.meta);
        textoPdf(c, Estilo.NORMAL, 9.0, COR_TEXTO_SUAVE, xTexto, yy - 56, truncarLargura(linha3, Estilo.NORMAL, 9.0, MARGEM + LARGURA_UTIL - xTexto - 12));
        return imgSeq;
    }

    private void desenharCabecalhoContinuacao(ByteArrayOutputStream c, String titulo) throws IOException {
        double yTop = ALTURA - 34;
        textoPdf(c, Estilo.NEGRITO, 8.5, COR_PRIMARIA_ESC, MARGEM, yTop, "ARIEL · CONTO DE FADAS");
        if (titulo != null && !titulo.isEmpty()) {
            String t = truncarLargura(titulo, Estilo.NORMAL, 8.5, LARGURA_UTIL * 0.60);
            double w = larguraTexto(t, Estilo.NORMAL, 8.5);
            textoPdf(c, Estilo.NORMAL, 8.5, COR_TEXTO_SUAVE, MARGEM + LARGURA_UTIL - w, yTop, t);
        }
        linhaHorizontal(c, MARGEM, yTop - 6, MARGEM + LARGURA_UTIL, COR_BORDA, 0.7);
    }

    private void desenharSecao(ByteArrayOutputStream c, BlocoSecao sec, double yy) throws IOException {
        textoPdf(c, Estilo.NEGRITO, 10.5, COR_PRIMARIA_ESC, MARGEM, yy - 15, sec.titulo.toUpperCase(Locale.ROOT));
        linhaHorizontal(c, MARGEM, yy - 20, MARGEM + LARGURA_UTIL, COR_BORDA, 0.9);
    }

    private void desenharLinhaTabela(ByteArrayOutputStream c, BlocoLinhaTabela lt, double yy) throws IOException {
        double yRow = yy - lt.h;
        if (lt.cabecalho) {
            retangulo(c, MARGEM, yRow, LARGURA_UTIL, lt.h, COR_PRIMARIA, null, 0);
        } else {
            Color fundo = lt.par ? COR_ZEBRA : COR_BRANCO;
            retangulo(c, MARGEM, yRow, LARGURA_UTIL, lt.h, fundo, null, 0);
            linhaHorizontal(c, MARGEM, yRow, MARGEM + LARGURA_UTIL, COR_BORDA, 0.45);
        }

        double x = MARGEM;
        Estilo est = lt.cabecalho ? Estilo.NEGRITO : Estilo.NORMAL;
        double tam = lt.cabecalho ? 8.4 : 8.2;
        Color cor = lt.cabecalho ? COR_BRANCO : COR_TEXTO;
        double padX = 5.0;
        double yTexto = yRow + (lt.h - tam) / 2.0 + 1.5;

        for (int i = 0; i < lt.celulas.length; i++) {
            double colW = lt.larguras[i];
            String txt = truncarLargura(lt.celulas[i], est, tam, colW - 2 * padX);
            double tx = x + padX;
            if (lt.direita[i]) {
                double wTxt = larguraTexto(txt, est, tam);
                tx = Math.max(x + padX, x + colW - padX - wTxt);
            }
            textoPdf(c, est, tam, cor, tx, yTexto, txt);
            x += colW;
        }
    }

    private void desenharResumo(ByteArrayOutputStream c, BlocoResumo res, double yy) throws IOException {
        double hBox = res.altura() - 6;
        double yBox = yy - hBox;
        retangulo(c, MARGEM, yBox, LARGURA_UTIL, hBox, COR_ROSA_CLARO, COR_BORDA, 0.75);
        retangulo(c, MARGEM, yBox, 3.5, hBox, COR_PRIMARIA, null, 0);
        textoPdf(c, Estilo.NEGRITO, 8.5, COR_PRIMARIA_ESC, MARGEM + 12, yy - 14, res.titulo.toUpperCase(Locale.ROOT));
        double yTxt = yy - 28;
        for (String linha : res.linhasTexto) {
            textoPdf(c, Estilo.NEGRITO, 9.5, COR_TEXTO, MARGEM + 12, yTxt, linha);
            yTxt -= 14.5;
        }
    }

    private void desenharNota(ByteArrayOutputStream c, BlocoNota nota, double yy) throws IOException {
        double yTxt = yy - 10;
        for (String linha : nota.linhasTexto) {
            textoPdf(c, Estilo.NORMAL, 8.3, COR_TEXTO_SUAVE, MARGEM, yTxt, linha);
            yTxt -= 12.0;
        }
    }

    private void desenharRodape(ByteArrayOutputStream c, int pag, int total) throws IOException {
        double yLin = RODAPE - 8;
        linhaHorizontal(c, MARGEM, yLin, MARGEM + LARGURA_UTIL, COR_BORDA, 0.6);
        textoPdf(c, Estilo.NORMAL, 7.8, COR_TEXTO_SUAVE, MARGEM, yLin - 12,
                "Ariel · Conto de Fadas  —  Documento gerado automaticamente pelo sistema");
        String num = "Página " + pag + " de " + total;
        double w = larguraTexto(num, Estilo.NORMAL, 7.8);
        textoPdf(c, Estilo.NORMAL, 7.8, COR_TEXTO_SUAVE, MARGEM + LARGURA_UTIL - w, yLin - 12, num);
    }

    // ================= Primitivas PDF =================

    private static int registrarImagem(List<byte[]> objs, byte[] jpeg, int pxW, int pxH) throws IOException {
        int idImg = objs.size() + 1;
        ByteArrayOutputStream imgObj = new ByteArrayOutputStream();
        imgObj.write(bytes("<< /Type /XObject /Subtype /Image /Width " + pxW + " /Height " + pxH
                + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length " + jpeg.length
                + " >>\nstream\n"));
        imgObj.write(jpeg);
        imgObj.write(bytes("\nendstream"));
        objs.add(imgObj.toByteArray());
        return idImg;
    }

    private static void retangulo(ByteArrayOutputStream c, double x, double y, double w, double h,
                                  Color fill, Color stroke, double lw) throws IOException {
        c.write(bytes("q "));
        if (fill != null) c.write(bytes(corFill(fill)));
        if (stroke != null) c.write(bytes(corStroke(stroke) + String.format(Locale.ROOT, "%.2f w ", lw)));
        String op = (fill != null && stroke != null) ? "B" : (fill != null ? "f" : "S");
        c.write(bytes(String.format(Locale.ROOT, "%.2f %.2f %.2f %.2f re %s Q\n", x, y, w, h, op)));
    }

    private static void linhaHorizontal(ByteArrayOutputStream c, double x1, double y, double x2, Color cor, double lw) throws IOException {
        c.write(bytes(String.format(Locale.ROOT, "q %s%.2f w %.2f %.2f m %.2f %.2f l S Q\n",
                corStroke(cor), lw, x1, y, x2, y)));
    }

    private static void textoPdf(ByteArrayOutputStream c, Estilo est, double tam, Color cor,
                                 double x, double y, String texto) throws IOException {
        if (texto == null || texto.isEmpty()) return;
        c.write(bytes(String.format(Locale.ROOT, "BT %s/%s %.2f Tf %.2f %.2f Td (", corFill(cor), est.fonte, tam, x, y)));
        c.write(escapar(texto));
        c.write(bytes(") Tj ET\n"));
    }

    private static String corFill(Color col) {
        return String.format(Locale.ROOT, "%.3f %.3f %.3f rg ", col.getRed() / 255.0, col.getGreen() / 255.0, col.getBlue() / 255.0);
    }

    private static String corStroke(Color col) {
        return String.format(Locale.ROOT, "%.3f %.3f %.3f RG ", col.getRed() / 255.0, col.getGreen() / 255.0, col.getBlue() / 255.0);
    }

    private static double larguraTexto(String s, Estilo e, double tam) {
        return s == null ? 0 : s.length() * tam * e.largura;
    }

    private static String truncarLargura(String s, Estilo e, double tam, double maxPts) {
        if (s == null) return "";
        int maxChars = Math.max(3, (int) Math.floor(maxPts / (tam * e.largura)));
        if (s.length() <= maxChars) return s;
        return s.substring(0, Math.max(1, maxChars - 1)) + "...";
    }

    private static synchronized BufferedImage carregarLogo() {
        if (!logoCarregada) {
            logoCarregada = true;
            try (InputStream in = Pdf.class.getResourceAsStream("/recursos/logo.png")) {
                if (in != null) logoCache = ImageIO.read(in);
            } catch (IOException ignorado) { }
        }
        return logoCache;
    }

    /** Converte a imagem para RGB opaco (sobre a cor de fundo informada) em JPEG de alta qualidade. */
    private static byte[] codificarJpeg(BufferedImage origem, Color fundo) throws IOException {
        BufferedImage rgb = new BufferedImage(origem.getWidth(), origem.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(fundo);
        g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(origem, 0, 0, null);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (writers.hasNext()) {
            ImageWriter writer = writers.next();
            try (MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
                writer.setOutput(ios);
                ImageWriteParam param = writer.getDefaultWriteParam();
                if (param.canWriteCompressed()) {
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(0.92f);
                }
                writer.write(null, new IIOImage(rgb, null, null), param);
            } finally {
                writer.dispose();
            }
        } else {
            ImageIO.write(rgb, "jpg", baos);
        }
        return baos.toByteArray();
    }

    private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.ISO_8859_1); }

    /** Texto em WinAnsi, com \, ( e ) protegidos e símbolos fora do WinAnsi convertidos. */
    private static byte[] escapar(String t) {
        String normalizado = t.replace("≤", "<=").replace("≥", ">=").replace("→", "->").replace("•", "-");
        byte[] b = normalizado.getBytes(WIN);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte x : b) {
            if (x == '\\' || x == '(' || x == ')') o.write('\\');
            o.write(x);
        }
        return o.toByteArray();
    }
}
