package equivalencia;

import java.util.ArrayList;
import java.util.List;

import rbtree.ArvoreRubroNegra;
import rbtree.No;
import tree234.Arvore234;
import tree234.No234;

/**
 * Mostra que uma rubro-negra É uma árvore 2-3-4 "disfarçada".
 *
 * <p>Regra de leitura: cada nó PRETO, junto com os filhos VERMELHOS que tiver,
 * forma UM nó da 2-3-4:</p>
 * <pre>
 *   preto sozinho            => nó-2  [b]
 *   preto + 1 filho vermelho => nó-3  [a|b] ou [b|c]
 *   preto + 2 filhos vermelhos => nó-4  [a|b|c]
 * </pre>
 * Como todo caminho tem a mesma quantidade de pretos (propriedade 5), todos
 * os nós 2-3-4 resultantes ficam com as folhas no mesmo nível.
 */
public final class RubroNegraPara234 {

    private RubroNegraPara234() { }

    /** Nó "virtual" da 2-3-4 obtido de um grupo preto + vermelhos. */
    public static final class Grupo<T> {
        public final List<T> chaves = new ArrayList<>();
        public final List<Grupo<T>> filhos = new ArrayList<>();

        @Override
        public String toString() {
            return chaves.toString() + (filhos.isEmpty() ? "" : filhos.toString());
        }
    }

    /** Converte a rubro-negra em grupos 2-3-4 (null se vazia). */
    public static <T extends Comparable<T>> Grupo<T> converter(ArvoreRubroNegra<T> rb) {
        return rb.estaVazia() ? null : grupo(rb, rb.getRaiz());
    }

    private static <T extends Comparable<T>> Grupo<T> grupo(ArvoreRubroNegra<T> rb, No<T> preto) {
        Grupo<T> g = new Grupo<>();
        No<T> esq = preto.getEsquerda();
        No<T> dir = preto.getDireita();
        boolean esqVermelho = !rb.ehNil(esq) && esq.ehVermelho();
        boolean dirVermelho = !rb.ehNil(dir) && dir.ehVermelho();

        // chaves do nó 2-3-4: [vermelho esquerdo] + preto + [vermelho direito]
        if (esqVermelho) {
            g.chaves.add(esq.getValor());
        }
        g.chaves.add(preto.getValor());
        if (dirVermelho) {
            g.chaves.add(dir.getValor());
        }

        // filhos do nó 2-3-4: os nós PRETOS logo abaixo do grupo, da esquerda para a direita
        List<No<T>> filhosPretos = new ArrayList<>();
        if (esqVermelho) {
            filhosPretos.add(esq.getEsquerda());
            filhosPretos.add(esq.getDireita());
        } else {
            filhosPretos.add(esq);
        }
        if (dirVermelho) {
            filhosPretos.add(dir.getEsquerda());
            filhosPretos.add(dir.getDireita());
        } else {
            filhosPretos.add(dir);
        }
        for (No<T> f : filhosPretos) {
            if (!rb.ehNil(f)) {
                g.filhos.add(grupo(rb, f));
            }
        }
        return g;
    }

    /** Converte uma {@link Arvore234} real para o mesmo formato, para comparar. */
    public static <T extends Comparable<T>> Grupo<T> converter(Arvore234<T> a) {
        return (a.getRaiz() == null) ? null : grupo(a.getRaiz());
    }

    private static <T> Grupo<T> grupo(No234<T> x) {
        Grupo<T> g = new Grupo<>();
        g.chaves.addAll(x.getChaves());
        for (No234<T> f : x.getFilhos()) {
            g.filhos.add(grupo(f));
        }
        return g;
    }

    /** Duas estruturas são iguais se têm as mesmas chaves nos mesmos nós. */
    public static <T> boolean mesmaEstrutura(Grupo<T> a, Grupo<T> b) {
        if (a == null || b == null) {
            return a == b;
        }
        if (!a.chaves.equals(b.chaves) || a.filhos.size() != b.filhos.size()) {
            return false;
        }
        for (int i = 0; i < a.filhos.size(); i++) {
            if (!mesmaEstrutura(a.filhos.get(i), b.filhos.get(i))) {
                return false;
            }
        }
        return true;
    }
}
