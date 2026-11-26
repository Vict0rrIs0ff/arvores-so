package tree234;

import java.util.ArrayList;
import java.util.List;

/**
 * Nó de uma árvore 2-3-4 (árvore B de ordem 4).
 *
 * <p>Guarda de 1 a 3 chaves ordenadas em um vetor fixo de 3 posições e,
 * se for interno, exatamente {@code n + 1} filhos em um vetor de 4 posições:</p>
 * <pre>
 *   nó-2:  [ a ]           filhos: &lt;a | &gt;a
 *   nó-3:  [ a | b ]       filhos: &lt;a | entre a e b | &gt;b
 *   nó-4:  [ a | b | c ]   filhos: &lt;a | a..b | b..c | &gt;c
 * </pre>
 * Como os vetores são fixos e pequenos, inserir/remover dentro do nó é só
 * deslocar no máximo 3 posições: O(1).
 */
public class No234<T> {

    public static final int MAX_CHAVES = 3;

    final Object[] chaves = new Object[MAX_CHAVES];
    @SuppressWarnings({"unchecked", "rawtypes"})
    final No234<T>[] filhos = (No234<T>[]) new No234[MAX_CHAVES + 1];
    int n;   // quantidade de chaves em uso

    @SuppressWarnings("unchecked")
    T chave(int i) {
        return (T) chaves[i];
    }

    public boolean ehFolha() {
        return filhos[0] == null;
    }

    public boolean estaCheio() {
        return n == MAX_CHAVES;
    }

    public int getQuantidade() { return n; }

    /** Cópia das chaves (para exportação/testes). */
    public List<T> getChaves() {
        List<T> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            l.add(chave(i));
        }
        return l;
    }

    /** Cópia dos filhos (vazia se for folha). */
    public List<No234<T>> getFilhos() {
        List<No234<T>> l = new ArrayList<>();
        if (!ehFolha()) {
            for (int i = 0; i <= n; i++) {
                l.add(filhos[i]);
            }
        }
        return l;
    }

    @Override
    public String toString() {
        return getChaves().toString();
    }
}
