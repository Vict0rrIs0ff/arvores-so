package viz;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import equivalencia.RubroNegraPara234;
import equivalencia.RubroNegraPara234.Grupo;
import rbtree.ArvoreRubroNegra;
import rbtree.No;
import tree234.Arvore234;
import tree234.No234;

/**
 * Gera descrições no formato DOT (Graphviz) das árvores. O Graphviz é um
 * programa EXTERNO só de desenho: ele não sabe nada de rubro-negra nem de
 * 2-3-4 — recebe um texto com "nó A liga em nó B" e desenha. Toda a lógica
 * das árvores continua sendo nossa.
 *
 * <p>Para gerar a imagem: {@code dot -Tpng arquivo.dot -o arquivo.png}
 * (o método {@link #renderizar} faz isso automaticamente se o {@code dot}
 * estiver instalado).</p>
 */
public final class ExportadorDot {

    private ExportadorDot() { }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String escRecord(String s) {
        return esc(s).replace("|", "\\|").replace("{", "\\{").replace("}", "\\}")
                .replace("<", "\\<").replace(">", "\\>");
    }

    private static String cabecalho(String titulo) {
        return "digraph G {\n"
                + "  labelloc=\"t\"; fontname=\"Helvetica\"; fontsize=16;\n"
                + "  label=\"" + esc(titulo) + "\";\n"
                + "  node [fontname=\"Helvetica\"]; edge [arrowsize=0.6];\n";
    }

    // --------------------------------------------------------------------
    //                           RUBRO-NEGRA
    // --------------------------------------------------------------------

    /**
     * @param mostrarNil desenha as folhas NIL (pretas pequenas) — bom para
     *                   explicar a propriedade 5; ruim para árvores grandes.
     */
    public static <T extends Comparable<T>> String rubroNegra(ArvoreRubroNegra<T> arvore,
            Function<T, String> rotulo, String titulo, boolean mostrarNil) {
        StringBuilder sb = new StringBuilder(cabecalho(titulo));
        sb.append("  node [shape=circle, style=filled, fontcolor=white, width=0.6];\n");
        if (!arvore.estaVazia()) {
            int[] contador = {0};
            noRb(arvore, arvore.getRaiz(), rotulo, mostrarNil, sb, contador);
        } else {
            sb.append("  vazio [label=\"(vazia)\", shape=plaintext, fontcolor=black, style=\"\"];\n");
        }
        return sb.append("}\n").toString();
    }

    private static <T extends Comparable<T>> String noRb(ArvoreRubroNegra<T> a, No<T> x,
            Function<T, String> rotulo, boolean mostrarNil, StringBuilder sb, int[] cont) {
        String id = "n" + (cont[0]++);
        String cor = x.ehVermelho() ? "#d62728" : "#222222";
        String texto = rotulo.apply(x.getValor());
        String forma = texto.length() > 4 ? ", shape=box, style=\"filled,rounded\"" : "";
        sb.append("  ").append(id).append(" [label=\"").append(esc(texto))
          .append("\", fillcolor=\"").append(cor).append("\"").append(forma).append("];\n");
        for (No<T> filho : java.util.List.of(x.getEsquerda(), x.getDireita())) {
            if (!a.ehNil(filho)) {
                String fid = noRb(a, filho, rotulo, mostrarNil, sb, cont);
                sb.append("  ").append(id).append(" -> ").append(fid).append(";\n");
            } else if (mostrarNil) {
                String nid = "nil" + (cont[0]++);
                sb.append("  ").append(nid).append(" [label=\"NIL\", shape=box, fontsize=8, "
                        + "width=0.3, height=0.2, fillcolor=\"#222222\"];\n");
                sb.append("  ").append(id).append(" -> ").append(nid).append(";\n");
            } else {
                // nó invisível mantém filhos esquerdo/direito na posição certa
                String nid = "inv" + (cont[0]++);
                sb.append("  ").append(nid).append(" [label=\"\", style=invis, width=0.1];\n");
                sb.append("  ").append(id).append(" -> ").append(nid).append(" [style=invis];\n");
            }
        }
        return id;
    }

    // --------------------------------------------------------------------
    //                               2-3-4
    // --------------------------------------------------------------------

    public static <T extends Comparable<T>> String arvore234(Arvore234<T> arvore,
            Function<T, String> rotulo, String titulo) {
        StringBuilder sb = new StringBuilder(cabecalho(titulo));
        sb.append("  node [shape=record, style=filled, fillcolor=\"#dbe9f6\", height=0.4];\n");
        No234<T> raiz = arvore.getRaiz();
        if (raiz == null || raiz.getQuantidade() == 0) {
            sb.append("  vazio [label=\"(vazia)\", shape=plaintext, style=\"\"];\n");
        } else {
            int[] contador = {0};
            no234(raiz, rotulo, sb, contador);
        }
        return sb.append("}\n").toString();
    }

    private static <T> String no234(No234<T> x, Function<T, String> rotulo, StringBuilder sb, int[] cont) {
        String id = "b" + (cont[0]++);
        StringBuilder lbl = new StringBuilder();
        int n = x.getQuantidade();
        for (int i = 0; i < n; i++) {
            lbl.append("<f").append(i).append("> |").append(escRecord(rotulo.apply(x.getChaves().get(i)))).append("|");
        }
        lbl.append("<f").append(n).append(">");
        String cor = (n == 3) ? "#f6d7b0" : (n == 2) ? "#d5ecd4" : "#dbe9f6";
        sb.append("  ").append(id).append(" [label=\"").append(lbl)
          .append("\", fillcolor=\"").append(cor).append("\"];\n");
        int i = 0;
        for (No234<T> f : x.getFilhos()) {
            String fid = no234(f, rotulo, sb, cont);
            sb.append("  ").append(id).append(":f").append(i++).append(" -> ").append(fid).append(";\n");
        }
        return id;
    }

    // --------------------------------------------------------------------
    //          RUBRO-NEGRA LIDA COMO 2-3-4 (para o slide da equivalência)
    // --------------------------------------------------------------------

    public static <T extends Comparable<T>> String rubroNegraComo234(ArvoreRubroNegra<T> arvore,
            Function<T, String> rotulo, String titulo) {
        StringBuilder sb = new StringBuilder(cabecalho(titulo));
        sb.append("  node [shape=record, style=filled, fillcolor=\"#eeeeee\", height=0.4];\n");
        Grupo<T> g = RubroNegraPara234.converter(arvore);
        if (g == null) {
            sb.append("  vazio [label=\"(vazia)\", shape=plaintext, style=\"\"];\n");
        } else {
            int[] contador = {0};
            grupo(g, rotulo, sb, contador);
        }
        return sb.append("}\n").toString();
    }

    private static <T> String grupo(Grupo<T> g, Function<T, String> rotulo, StringBuilder sb, int[] cont) {
        String id = "g" + (cont[0]++);
        StringBuilder lbl = new StringBuilder();
        for (int i = 0; i < g.chaves.size(); i++) {
            lbl.append("<f").append(i).append("> |").append(escRecord(rotulo.apply(g.chaves.get(i)))).append("|");
        }
        lbl.append("<f").append(g.chaves.size()).append(">");
        sb.append("  ").append(id).append(" [label=\"").append(lbl).append("\"];\n");
        for (int i = 0; i < g.filhos.size(); i++) {
            String fid = grupo(g.filhos.get(i), rotulo, sb, cont);
            sb.append("  ").append(id).append(":f").append(i).append(" -> ").append(fid).append(";\n");
        }
        return id;
    }

    // --------------------------------------------------------------------
    //                           ARQUIVOS
    // --------------------------------------------------------------------

    public static Path salvar(String dot, Path arquivo) throws IOException {
        if (arquivo.getParent() != null) {
            Files.createDirectories(arquivo.getParent());
        }
        Files.writeString(arquivo, dot, StandardCharsets.UTF_8);
        return arquivo;
    }

    /** O executável {@code dot} (Graphviz) está no PATH? */
    public static boolean graphvizDisponivel() {
        try {
            Process p = new ProcessBuilder("dot", "-V").redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            return p.waitFor(10, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /**
     * Chama {@code dot -T<formato>} para gerar a imagem ao lado do .dot.
     * @return caminho da imagem, ou null se o Graphviz não estiver instalado.
     */
    public static Path renderizar(Path arquivoDot, String formato) {
        String nome = arquivoDot.getFileName().toString().replaceFirst("\\.dot$", "." + formato);
        Path saida = arquivoDot.resolveSibling(nome);
        try {
            Process p = new ProcessBuilder("dot", "-T" + formato, arquivoDot.toString(), "-o", saida.toString())
                    .redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            if (p.waitFor(60, TimeUnit.SECONDS) && p.exitValue() == 0) {
                return saida;
            }
        } catch (IOException | InterruptedException e) {
            // Graphviz ausente: os .dot continuam disponíveis
        }
        return null;
    }
}
