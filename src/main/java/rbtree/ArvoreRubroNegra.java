package rbtree;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Árvore Rubro-Negra (Red-Black Tree) implementada "na mão", com nós
 * encadeados (esquerda, direita, pai). Nenhuma biblioteca de árvore é usada.
 *
 * <h2>As 5 propriedades (invariantes) que esta classe garante</h2>
 * <ol>
 *   <li>Todo nó é VERMELHO ou PRETO.</li>
 *   <li>A raiz é PRETA.</li>
 *   <li>Toda folha (NIL) é PRETA.</li>
 *   <li>Um nó VERMELHO nunca tem filho VERMELHO (não há dois vermelhos seguidos).</li>
 *   <li>Todo caminho de um nó até as folhas NIL abaixo dele passa pelo mesmo
 *       número de nós PRETOS (a "altura preta").</li>
 * </ol>
 * Consequência: a altura é no máximo {@code 2·log2(n+1)}, logo busca, inserção
 * e exclusão são O(log n).
 *
 * <h2>Elementos repetidos (regra exigida pela lauda)</h2>
 * <b>Duplicatas são REJEITADAS</b>: se já existe um elemento com
 * {@code compareTo == 0}, {@link #inserir} não altera a árvore e devolve
 * {@code false}. No escalonador a chave é composta {@code (vruntime, pid)};
 * como o PID é único, dois processos com o mesmo vruntime NÃO são duplicatas —
 * o PID desempata de forma determinística.
 *
 * <h2>Ligação com a árvore 2-3-4</h2>
 * Agrupando cada nó PRETO com seus filhos VERMELHOS obtemos um nó de uma
 * árvore 2-3-4 (preto sozinho = nó-2; preto + 1 vermelho = nó-3; preto + 2
 * vermelhos = nó-4). Os comentários dos casos abaixo indicam a operação
 * equivalente na 2-3-4.
 *
 * @param <T> tipo armazenado; a ordem vem de {@link Comparable#compareTo}.
 */
public class ArvoreRubroNegra<T extends Comparable<T>> {

    /** Sentinela único que faz o papel de todas as folhas NIL (sempre PRETO). */
    private final No<T> nil;
    private No<T> raiz;
    private int tamanho;

    /** Recebe uma descrição textual de cada passo (usado na demonstração/plotagem). */
    private Consumer<String> observador = passo -> { };

    public ArvoreRubroNegra() {
        nil = new No<>(null, No.Cor.PRETO);
        nil.esquerda = nil;
        nil.direita = nil;
        nil.pai = nil;
        raiz = nil;
    }

    /** Registra quem deve ser avisado a cada rotação/recoloração (pode ser null). */
    public void setObservador(Consumer<String> observador) {
        this.observador = (observador == null) ? passo -> { } : observador;
    }

    private void passo(String descricao) {
        observador.accept(descricao);
    }

    // =====================================================================
    //                               BUSCA
    // =====================================================================

    /**
     * Busca binária comum: compara e desce para a esquerda ou para a direita.
     * @return o elemento armazenado igual a {@code chave}, ou {@code null}.
     */
    public T buscar(T chave) {
        No<T> x = buscarNo(chave);
        return (x == nil) ? null : x.valor;
    }

    public boolean contem(T chave) {
        return buscarNo(chave) != nil;
    }

    private No<T> buscarNo(T chave) {
        No<T> x = raiz;
        while (x != nil) {
            int c = chave.compareTo(x.valor);
            if (c == 0) {
                return x;
            }
            x = (c < 0) ? x.esquerda : x.direita;
        }
        return nil;
    }

    /** Menor elemento = nó mais à esquerda (é o "próximo processo" no escalonador). */
    public T minimo() {
        return (raiz == nil) ? null : minimoNo(raiz).valor;
    }

    public T maximo() {
        if (raiz == nil) {
            return null;
        }
        No<T> x = raiz;
        while (x.direita != nil) {
            x = x.direita;
        }
        return x.valor;
    }

    private No<T> minimoNo(No<T> x) {
        while (x.esquerda != nil) {
            x = x.esquerda;
        }
        return x;
    }

    /** Remove e devolve o menor elemento (ou null se vazia). */
    public T removerMinimo() {
        if (raiz == nil) {
            return null;
        }
        No<T> z = minimoNo(raiz);
        T valor = z.valor;
        removerNo(z);
        return valor;
    }

    // =====================================================================
    //                              ROTAÇÕES
    // =====================================================================
    //
    //   rotacaoEsquerda(x):            rotacaoDireita(y):
    //
    //       x                y              y               x
    //      / \              / \            / \             / \
    //     a   y     ==>    x   c          x   c    ==>    a   y
    //        / \          / \            / \                 / \
    //       b   c        a   b          a   b               b   c
    //
    // Rotação NÃO muda a ordem em-ordem (a < x < b < y < c); só muda quem é
    // pai de quem. Custa O(1): apenas troca de ponteiros.

    private void rotacaoEsquerda(No<T> x) {
        No<T> y = x.direita;
        x.direita = y.esquerda;            // b passa a ser filho direito de x
        if (y.esquerda != nil) {
            y.esquerda.pai = x;
        }
        y.pai = x.pai;                     // y ocupa o lugar de x
        if (x.pai == nil) {
            raiz = y;
        } else if (x == x.pai.esquerda) {
            x.pai.esquerda = y;
        } else {
            x.pai.direita = y;
        }
        y.esquerda = x;                    // x desce para a esquerda de y
        x.pai = y;
        passo("rotação à ESQUERDA em " + x.valor);
    }

    private void rotacaoDireita(No<T> y) {
        No<T> x = y.esquerda;
        y.esquerda = x.direita;
        if (x.direita != nil) {
            x.direita.pai = y;
        }
        x.pai = y.pai;
        if (y.pai == nil) {
            raiz = x;
        } else if (y == y.pai.direita) {
            y.pai.direita = x;
        } else {
            y.pai.esquerda = x;
        }
        x.direita = y;
        y.pai = x;
        passo("rotação à DIREITA em " + y.valor);
    }

    // =====================================================================
    //                              INSERÇÃO
    // =====================================================================

    /**
     * Insere {@code valor}. Passo 1: inserção comum de árvore binária de busca,
     * com o novo nó VERMELHO (não altera a altura preta). Passo 2: corrige uma
     * possível violação "vermelho com pai vermelho".
     *
     * @return {@code true} se inseriu; {@code false} se era duplicata (rejeitada).
     */
    public boolean inserir(T valor) {
        if (valor == null) {
            throw new IllegalArgumentException("valor nulo não é permitido");
        }
        No<T> pai = nil;
        No<T> x = raiz;
        while (x != nil) {
            pai = x;
            int c = valor.compareTo(x.valor);
            if (c == 0) {
                passo("duplicata " + valor + " rejeitada");
                return false;               // POLÍTICA DE REPETIDOS: rejeita
            }
            x = (c < 0) ? x.esquerda : x.direita;
        }

        No<T> z = new No<>(valor, No.Cor.VERMELHO);
        z.esquerda = nil;
        z.direita = nil;
        z.pai = pai;
        if (pai == nil) {
            raiz = z;
        } else if (valor.compareTo(pai.valor) < 0) {
            pai.esquerda = z;
        } else {
            pai.direita = z;
        }
        tamanho++;
        passo("inserido " + valor + " (VERMELHO)");

        corrigirInsercao(z);
        return true;
    }

    /**
     * Restaura as propriedades depois da inserção. Só pode estar quebrada a
     * propriedade 4 (z e seu pai vermelhos) ou a 2 (z é a raiz vermelha).
     * Chamamos de "tio" o irmão do pai de z.
     */
    private void corrigirInsercao(No<T> z) {
        while (z.pai.ehVermelho()) {
            No<T> avo = z.pai.pai;          // existe e é preto, pois o pai vermelho não é raiz
            if (z.pai == avo.esquerda) {
                No<T> tio = avo.direita;
                if (tio.ehVermelho()) {
                    // CASO 1 — tio VERMELHO: só RECOLORIR.
                    // Pai e tio ficam pretos, avô fica vermelho; o problema
                    // pode ter subido dois níveis, então continuamos a partir do avô.
                    // Na 2-3-4: o avô era um nó-4 (preto + 2 vermelhos) que recebeu
                    // uma 4ª chave => SPLIT; o avô (chave do meio) "sobe" para o pai.
                    z.pai.cor = No.Cor.PRETO;
                    tio.cor = No.Cor.PRETO;
                    avo.cor = No.Cor.VERMELHO;
                    passo("caso 1 (tio vermelho): recoloração em torno de " + avo.valor
                            + " = split de nó-4 na 2-3-4");
                    z = avo;
                } else {
                    if (z == z.pai.direita) {
                        // CASO 2 — tio PRETO e z é filho "de dentro" (joelho / zig-zag).
                        // Uma rotação no pai transforma o joelho em linha reta,
                        // caindo no caso 3.
                        z = z.pai;
                        passo("caso 2 (tio preto, joelho): preparar com rotação");
                        rotacaoEsquerda(z);
                    }
                    // CASO 3 — tio PRETO e z é filho "de fora" (linha reta / zig-zig).
                    // Pai vira preto, avô vira vermelho, rotação no avô.
                    // Na 2-3-4: o nó-3 recebeu uma chave e virou nó-4; a rotação
                    // só escolhe qual das três chaves fica preta (a do meio).
                    z.pai.cor = No.Cor.PRETO;
                    avo.cor = No.Cor.VERMELHO;
                    passo("caso 3 (tio preto, linha reta): recolorir e rotacionar o avô "
                            + avo.valor + " = nó-3 vira nó-4");
                    rotacaoDireita(avo);
                }
            } else {
                // Espelho exato do bloco acima (troca esquerda <-> direita).
                No<T> tio = avo.esquerda;
                if (tio.ehVermelho()) {
                    z.pai.cor = No.Cor.PRETO;
                    tio.cor = No.Cor.PRETO;
                    avo.cor = No.Cor.VERMELHO;
                    passo("caso 1 (tio vermelho): recoloração em torno de " + avo.valor
                            + " = split de nó-4 na 2-3-4");
                    z = avo;
                } else {
                    if (z == z.pai.esquerda) {
                        z = z.pai;
                        passo("caso 2 (tio preto, joelho): preparar com rotação");
                        rotacaoDireita(z);
                    }
                    z.pai.cor = No.Cor.PRETO;
                    avo.cor = No.Cor.VERMELHO;
                    passo("caso 3 (tio preto, linha reta): recolorir e rotacionar o avô "
                            + avo.valor + " = nó-3 vira nó-4");
                    rotacaoEsquerda(avo);
                }
            }
        }
        if (raiz.ehVermelho()) {
            // Propriedade 2: a raiz é sempre preta. Pintar a raiz de preto
            // aumenta a altura preta de TODOS os caminhos em 1 — continua igual
            // para todos. Na 2-3-4: a raiz sofreu split e a altura cresceu.
            raiz.cor = No.Cor.PRETO;
            passo("raiz " + raiz.valor + " pintada de PRETO");
        }
    }

    // =====================================================================
    //                              EXCLUSÃO
    // =====================================================================

    /**
     * Remove o elemento igual a {@code chave}.
     * @return {@code true} se removeu; {@code false} se não existia.
     */
    public boolean remover(T chave) {
        No<T> z = buscarNo(chave);
        if (z == nil) {
            return false;
        }
        removerNo(z);
        return true;
    }

    /** Coloca a subárvore {@code v} no lugar da subárvore {@code u}. */
    private void transplantar(No<T> u, No<T> v) {
        if (u.pai == nil) {
            raiz = v;
        } else if (u == u.pai.esquerda) {
            u.pai.esquerda = v;
        } else {
            u.pai.direita = v;
        }
        v.pai = u.pai;   // pode escrever em nil.pai de propósito (usado na correção)
    }

    /**
     * Exclusão do CLRS.
     * <ul>
     *   <li>z com 0 ou 1 filho: z é retirado e o filho sobe no lugar dele.</li>
     *   <li>z com 2 filhos: o SUCESSOR y (mínimo da subárvore direita) toma o
     *       lugar de z e herda a cor de z; quem efetivamente "sai" da árvore é a
     *       posição antiga de y.</li>
     * </ul>
     * Se o nó que saiu era PRETO, algum caminho perdeu um preto (propriedade 5
     * quebrada) e chamamos {@link #corrigirRemocao}. Se era vermelho, nada a fazer.
     */
    private void removerNo(No<T> z) {
        T removido = z.valor;
        No<T> y = z;
        No.Cor corOriginalY = y.cor;
        No<T> x;                            // nó que ocupa a posição que ficou "devendo" um preto

        if (z.esquerda == nil) {
            x = z.direita;
            transplantar(z, z.direita);
        } else if (z.direita == nil) {
            x = z.esquerda;
            transplantar(z, z.esquerda);
        } else {
            y = minimoNo(z.direita);        // sucessor em-ordem
            corOriginalY = y.cor;
            x = y.direita;
            if (y.pai == z) {
                x.pai = y;                  // necessário quando x é o sentinela nil
            } else {
                transplantar(y, y.direita);
                y.direita = z.direita;
                y.direita.pai = y;
            }
            transplantar(z, y);
            y.esquerda = z.esquerda;
            y.esquerda.pai = y;
            y.cor = z.cor;
            passo("sucessor " + y.valor + " ocupa o lugar de " + removido);
        }
        tamanho--;
        passo("removido " + removido);

        if (corOriginalY == No.Cor.PRETO) {
            corrigirRemocao(x);
        }
        nil.pai = nil;                      // limpeza do sentinela
    }

    /**
     * Restaura a propriedade 5 depois da exclusão. Pense que {@code x} carrega
     * um "preto extra" (é duplamente preto). O laço empurra esse preto extra
     * para cima ou o elimina com rotações. {@code w} é o irmão de x.
     */
    private void corrigirRemocao(No<T> x) {
        while (x != raiz && !x.ehVermelho()) {
            if (x == x.pai.esquerda) {
                No<T> w = x.pai.direita;
                if (w.ehVermelho()) {
                    // CASO 1 — irmão VERMELHO.
                    // Troca as cores de w e do pai e rotaciona o pai: x passa a
                    // ter um irmão PRETO, caindo nos casos 2, 3 ou 4.
                    // Na 2-3-4: o pai era um nó-3 "inclinado" para o lado errado;
                    // a rotação só muda a representação, sem mudar o nó 2-3-4.
                    w.cor = No.Cor.PRETO;
                    x.pai.cor = No.Cor.VERMELHO;
                    passo("remoção caso 1 (irmão vermelho " + w.valor + "): recolorir e rotacionar");
                    rotacaoEsquerda(x.pai);
                    w = x.pai.direita;
                }
                if (!w.esquerda.ehVermelho() && !w.direita.ehVermelho()) {
                    // CASO 2 — irmão PRETO com dois filhos PRETOS.
                    // Pinta w de vermelho (tira um preto do lado de w também) e
                    // o preto extra sobe para o pai.
                    // Na 2-3-4: FUSÃO (merge) — x e o irmão, ambos nós-2, se
                    // juntam com a chave do pai que desce.
                    w.cor = No.Cor.VERMELHO;
                    passo("remoção caso 2 (irmão " + w.valor
                            + " preto, sobrinhos pretos): recolorir = fusão na 2-3-4");
                    x = x.pai;
                } else {
                    if (!w.direita.ehVermelho()) {
                        // CASO 3 — irmão PRETO, sobrinho de DENTRO vermelho,
                        // sobrinho de FORA preto. Rotação em w para que o
                        // vermelho fique "de fora" => caso 4.
                        w.esquerda.cor = No.Cor.PRETO;
                        w.cor = No.Cor.VERMELHO;
                        passo("remoção caso 3 (sobrinho interno vermelho): preparar com rotação");
                        rotacaoDireita(w);
                        w = x.pai.direita;
                    }
                    // CASO 4 — irmão PRETO e sobrinho de FORA vermelho.
                    // Rotação no pai + recoloração eliminam o preto extra. Fim.
                    // Na 2-3-4: EMPRÉSTIMO (rotação de chave) — o irmão, que é
                    // nó-3 ou nó-4, cede uma chave via pai.
                    w.cor = x.pai.cor;
                    x.pai.cor = No.Cor.PRETO;
                    w.direita.cor = No.Cor.PRETO;
                    passo("remoção caso 4 (sobrinho externo vermelho): rotacionar pai "
                            + x.pai.valor + " = empréstimo na 2-3-4");
                    rotacaoEsquerda(x.pai);
                    x = raiz;               // força a saída do laço
                }
            } else {
                // Espelho exato do bloco acima (troca esquerda <-> direita).
                No<T> w = x.pai.esquerda;
                if (w.ehVermelho()) {
                    w.cor = No.Cor.PRETO;
                    x.pai.cor = No.Cor.VERMELHO;
                    passo("remoção caso 1 (irmão vermelho " + w.valor + "): recolorir e rotacionar");
                    rotacaoDireita(x.pai);
                    w = x.pai.esquerda;
                }
                if (!w.direita.ehVermelho() && !w.esquerda.ehVermelho()) {
                    w.cor = No.Cor.VERMELHO;
                    passo("remoção caso 2 (irmão " + w.valor
                            + " preto, sobrinhos pretos): recolorir = fusão na 2-3-4");
                    x = x.pai;
                } else {
                    if (!w.esquerda.ehVermelho()) {
                        w.direita.cor = No.Cor.PRETO;
                        w.cor = No.Cor.VERMELHO;
                        passo("remoção caso 3 (sobrinho interno vermelho): preparar com rotação");
                        rotacaoEsquerda(w);
                        w = x.pai.esquerda;
                    }
                    w.cor = x.pai.cor;
                    x.pai.cor = No.Cor.PRETO;
                    w.esquerda.cor = No.Cor.PRETO;
                    passo("remoção caso 4 (sobrinho externo vermelho): rotacionar pai "
                            + x.pai.valor + " = empréstimo na 2-3-4");
                    rotacaoDireita(x.pai);
                    x = raiz;
                }
            }
        }
        // x vermelho ("vermelho-e-preto"): basta pintá-lo de preto para
        // devolver o preto que faltava. Também garante a raiz preta.
        x.cor = No.Cor.PRETO;
    }

    // =====================================================================
    //                       CONSULTAS E PERCURSOS
    // =====================================================================

    public int tamanho() { return tamanho; }

    public boolean estaVazia() { return raiz == nil; }

    /** Altura em número de nós (árvore vazia = 0). */
    public int altura() {
        return altura(raiz);
    }

    private int altura(No<T> x) {
        return (x == nil) ? 0 : 1 + Math.max(altura(x.esquerda), altura(x.direita));
    }

    /** Elementos em ordem crescente (percurso em-ordem). */
    public List<T> emOrdem() {
        List<T> saida = new ArrayList<>(tamanho);
        emOrdem(raiz, saida);
        return saida;
    }

    private void emOrdem(No<T> x, List<T> saida) {
        if (x == nil) {
            return;
        }
        emOrdem(x.esquerda, saida);
        saida.add(x.valor);
        emOrdem(x.direita, saida);
    }

    /** Raiz (ou o sentinela, se vazia). Usado pelo exportador de gráficos. */
    public No<T> getRaiz() { return raiz; }

    /** Diz se o nó é o sentinela NIL. */
    public boolean ehNil(No<T> no) { return no == nil; }

    // =====================================================================
    //                  VALIDAÇÃO DAS INVARIANTES (para testes)
    // =====================================================================

    /**
     * Confere TODAS as propriedades e lança {@link IllegalStateException}
     * explicando a primeira violação encontrada.
     * @return a altura preta da árvore (sem contar as folhas NIL).
     */
    public int verificarInvariantes() {
        if (nil.cor != No.Cor.PRETO) {
            throw new IllegalStateException("propriedade 3: sentinela NIL não é preto");
        }
        if (raiz.ehVermelho()) {
            throw new IllegalStateException("propriedade 2: raiz vermelha");
        }
        if (raiz != nil && raiz.pai != nil) {
            throw new IllegalStateException("pai da raiz deveria ser NIL");
        }
        int[] contagem = {0};
        int alturaPreta = verificar(raiz, null, null, contagem);
        if (contagem[0] != tamanho) {
            throw new IllegalStateException("tamanho registrado " + tamanho
                    + " difere do número real de nós " + contagem[0]);
        }
        return alturaPreta;
    }

    public boolean ehValida() {
        try {
            verificarInvariantes();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /** Retorna a altura preta da subárvore e confere ordem, ponteiros e cores. */
    private int verificar(No<T> x, T min, T max, int[] contagem) {
        if (x == nil) {
            return 0;
        }
        contagem[0]++;
        if (min != null && x.valor.compareTo(min) <= 0) {
            throw new IllegalStateException("ordem violada: " + x.valor + " deveria ser > " + min);
        }
        if (max != null && x.valor.compareTo(max) >= 0) {
            throw new IllegalStateException("ordem violada: " + x.valor + " deveria ser < " + max);
        }
        if (x.esquerda != nil && x.esquerda.pai != x) {
            throw new IllegalStateException("ponteiro pai inconsistente em " + x.esquerda.valor);
        }
        if (x.direita != nil && x.direita.pai != x) {
            throw new IllegalStateException("ponteiro pai inconsistente em " + x.direita.valor);
        }
        if (x.ehVermelho() && (x.esquerda.ehVermelho() || x.direita.ehVermelho())) {
            throw new IllegalStateException("propriedade 4: vermelho " + x.valor + " com filho vermelho");
        }
        int ae = verificar(x.esquerda, min, x.valor, contagem);
        int ad = verificar(x.direita, x.valor, max, contagem);
        if (ae != ad) {
            throw new IllegalStateException("propriedade 5: alturas pretas diferentes sob "
                    + x.valor + " (" + ae + " x " + ad + ")");
        }
        return ae + (x.ehVermelho() ? 0 : 1);
    }
}
