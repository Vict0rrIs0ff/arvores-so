package rbtree;

/**
 * Nó de uma árvore rubro-negra.
 *
 * <p>Cada nó guarda referências para o filho esquerdo, o filho direito e o PAI
 * (como numa lista duplamente encadeada, só que com dois "próximos").
 * O ponteiro para o pai é o que permite subir na árvore durante o
 * rebalanceamento sem usar pilha nem recursão.</p>
 *
 * <p>As folhas da árvore não são {@code null}: todas apontam para um único
 * nó sentinela {@code NIL} (preto) da própria árvore. Isso elimina dezenas de
 * testes "if (x != null)" nos casos de rebalanceamento, exatamente como no
 * livro do Cormen (CLRS, cap. 13).</p>
 */
public class No<T> {

    /** As duas cores possíveis. */
    public enum Cor { VERMELHO, PRETO }

    T valor;
    Cor cor;
    No<T> esquerda;
    No<T> direita;
    No<T> pai;

    No(T valor, Cor cor) {
        this.valor = valor;
        this.cor = cor;
    }

    // ----- getters públicos (usados pelo exportador de gráficos e pelos testes) -----

    public T getValor() { return valor; }

    public Cor getCor() { return cor; }

    public boolean ehVermelho() { return cor == Cor.VERMELHO; }

    public No<T> getEsquerda() { return esquerda; }

    public No<T> getDireita() { return direita; }

    public No<T> getPai() { return pai; }
}
