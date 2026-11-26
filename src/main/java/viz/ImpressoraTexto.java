package viz;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

import rbtree.ArvoreRubroNegra;
import rbtree.No;
import tree234.Arvore234;
import tree234.No234;

/** Desenho em texto no terminal, para a demonstração ao vivo sem depender de imagem. */
public final class ImpressoraTexto {

    private ImpressoraTexto() { }

    /**
     * Rubro-negra "deitada" (raiz à esquerda, filho direito em cima).
     * Vermelhos aparecem como {@code (V)}, pretos como {@code [P]}.
     */
    public static <T extends Comparable<T>> String rubroNegra(ArvoreRubroNegra<T> a, Function<T, String> rotulo) {
        if (a.estaVazia()) {
            return "(vazia)\n";
        }
        StringBuilder sb = new StringBuilder();
        imprimir(a, a.getRaiz(), "", true, true, rotulo, sb);
        return sb.toString();
    }

    private static <T extends Comparable<T>> void imprimir(ArvoreRubroNegra<T> a, No<T> x, String prefixo,
            boolean ehRaiz, boolean ehDireita, Function<T, String> rotulo, StringBuilder sb) {
        if (!a.ehNil(x.getDireita())) {
            imprimir(a, x.getDireita(), prefixo + (ehRaiz ? "" : (ehDireita ? "      " : "│     ")),
                    false, true, rotulo, sb);
        }
        String marca = x.ehVermelho() ? "(V) " : "[P] ";
        sb.append(prefixo).append(ehRaiz ? "" : (ehDireita ? "┌──── " : "└──── "))
          .append(marca).append(rotulo.apply(x.getValor())).append('\n');
        if (!a.ehNil(x.getEsquerda())) {
            imprimir(a, x.getEsquerda(), prefixo + (ehRaiz ? "" : (ehDireita ? "│     " : "      ")),
                    false, false, rotulo, sb);
        }
    }

    /** 2-3-4 nível por nível (percurso em largura com ArrayDeque). */
    public static <T extends Comparable<T>> String arvore234(Arvore234<T> a, Function<T, String> rotulo) {
        if (a.getRaiz() == null) {
            return "(vazia)\n";
        }
        StringBuilder sb = new StringBuilder();
        Deque<No234<T>> fila = new ArrayDeque<>();
        fila.add(a.getRaiz());
        int nivel = 1;
        while (!fila.isEmpty()) {
            int tamanhoNivel = fila.size();
            List<String> nos = new ArrayList<>();
            for (int i = 0; i < tamanhoNivel; i++) {
                No234<T> x = fila.poll();
                List<String> ks = new ArrayList<>();
                for (T k : x.getChaves()) {
                    ks.add(rotulo.apply(k));
                }
                nos.add("[" + String.join("|", ks) + "]");
                fila.addAll(x.getFilhos());
            }
            sb.append(String.format("nível %d: ", nivel++)).append(String.join("  ", nos)).append('\n');
        }
        return sb.toString();
    }
}
