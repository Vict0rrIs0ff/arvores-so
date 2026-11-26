package tree234;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Árvore 2-3-4 (não binária) implementada "na mão" com nós {@link No234}.
 *
 * <h2>Invariantes</h2>
 * <ol>
 *   <li>Todo nó tem 1, 2 ou 3 chaves (nó-2, nó-3, nó-4), em ordem crescente.</li>
 *   <li>Um nó interno com n chaves tem exatamente n + 1 filhos.</li>
 *   <li>As chaves de cada subárvore ficam entre as chaves "vizinhas" do pai.</li>
 *   <li><b>Todas as folhas estão no MESMO nível.</b> A árvore cresce e
 *       encolhe pela RAIZ, nunca pelas folhas. Por isso ela é sempre perfeitamente
 *       balanceada em altura: altura ≤ log2(n+1).</li>
 * </ol>
 *
 * <h2>Balanceamento</h2>
 * <ul>
 *   <li><b>Inserção — split na SUBIDA (bottom-up):</b> a chave entra sempre em
 *       uma folha. Se o nó que vai receber a chave já é um nó-4, ele é dividido
 *       (split): a chave do meio SOBE para o pai e o nó vira dois nós-2. Se o pai
 *       também estiver cheio, o split se propaga; se chegar à raiz, nasce uma raiz
 *       nova e a altura cresce 1. Escolhemos a versão bottom-up porque ela
 *       corresponde passo a passo à inserção da rubro-negra
 *       (caso 1 de recoloração = split).</li>
 *   <li><b>Exclusão — correção na DESCIDA (top-down, como no CLRS para B-trees):</b>
 *       antes de descer para um filho que só tem 1 chave, garantimos que ele
 *       tenha pelo menos 2, por EMPRÉSTIMO (rotação de chave via pai) de um irmão
 *       com sobra, ou por FUSÃO (merge) com um irmão, puxando uma chave do pai.
 *       Assim, quando chegamos à folha, sempre dá para remover sem esvaziá-la.
 *       Se a raiz ficar sem chaves, o único filho vira a nova raiz e a altura
 *       diminui 1.</li>
 * </ul>
 *
 * <h2>Elementos repetidos</h2>
 * <b>Duplicatas são REJEITADAS</b> ({@link #inserir} devolve {@code false}).
 * No alocador de memória isso nunca ocorre de verdade, porque as chaves são
 * únicas: (tamanho, endereço) ou endereço.
 */
public class Arvore234<T extends Comparable<T>> {

    private No234<T> raiz;
    private int tamanho;
    private Consumer<String> observador = s -> { };
    private final List<String> passosDaOperacao = new ArrayList<>();

    /**
     * O observador é avisado UMA vez ao fim de cada operação, com o resumo dos
     * passos (split, fusão, empréstimo...). Avisar no meio da operação mostraria
     * a árvore com uma chave "em trânsito", o que confundiria a plotagem.
     */
    public void setObservador(Consumer<String> observador) {
        this.observador = (observador == null) ? s -> { } : observador;
    }

    private void passo(String s) {
        passosDaOperacao.add(s);
    }

    private void publicar(String operacao) {
        String resumo = passosDaOperacao.isEmpty()
                ? operacao
                : operacao + ": " + String.join("; ", passosDaOperacao);
        passosDaOperacao.clear();
        observador.accept(resumo);
    }

    // =====================================================================
    //                               BUSCA
    // =====================================================================

    /** Posição da primeira chave do nó que é >= k (0..n). */
    private int posicao(No234<T> x, T k) {
        int i = 0;
        while (i < x.n && k.compareTo(x.chave(i)) > 0) {
            i++;
        }
        return i;
    }

    /**
     * Busca: em cada nó, compara com até 3 chaves; se não achou, desce pelo
     * filho entre as duas chaves vizinhas. O(log n).
     */
    public T buscar(T k) {
        No234<T> x = raiz;
        while (x != null) {
            int i = posicao(x, k);
            if (i < x.n && k.compareTo(x.chave(i)) == 0) {
                return x.chave(i);
            }
            x = x.ehFolha() ? null : x.filhos[i];
        }
        return null;
    }

    public boolean contem(T k) {
        return buscar(k) != null;
    }

    /** Menor chave armazenada que é >= k (ou > k se {@code estrito}). Base do best-fit. */
    public T teto(T k, boolean estrito) {
        T melhor = null;
        No234<T> x = raiz;
        while (x != null) {
            int i = 0;
            while (i < x.n && (estrito ? x.chave(i).compareTo(k) <= 0 : x.chave(i).compareTo(k) < 0)) {
                i++;
            }
            if (i < x.n) {
                melhor = x.chave(i);       // candidato; algo menor só pode estar no filho i
                if (!estrito && melhor.compareTo(k) == 0) {
                    return melhor;
                }
            }
            x = x.ehFolha() ? null : x.filhos[i];
        }
        return melhor;
    }

    /** Maior chave armazenada que é <= k (ou < k se {@code estrito}). */
    public T piso(T k, boolean estrito) {
        T melhor = null;
        No234<T> x = raiz;
        while (x != null) {
            int i = x.n - 1;
            while (i >= 0 && (estrito ? x.chave(i).compareTo(k) >= 0 : x.chave(i).compareTo(k) > 0)) {
                i--;
            }
            if (i >= 0) {
                melhor = x.chave(i);       // candidato; algo maior só pode estar no filho i+1
                if (!estrito && melhor.compareTo(k) == 0) {
                    return melhor;
                }
            }
            x = x.ehFolha() ? null : x.filhos[i + 1];
        }
        return melhor;
    }

    public T teto(T k) { return teto(k, false); }

    public T piso(T k) { return piso(k, false); }

    public T sucessor(T k) { return teto(k, true); }

    public T antecessor(T k) { return piso(k, true); }

    public T minimo() {
        return (raiz == null) ? null : minimo(raiz);
    }

    public T maximo() {
        return (raiz == null) ? null : maximo(raiz);
    }

    private T minimo(No234<T> x) {
        while (!x.ehFolha()) {
            x = x.filhos[0];
        }
        return x.chave(0);
    }

    private T maximo(No234<T> x) {
        while (!x.ehFolha()) {
            x = x.filhos[x.n];
        }
        return x.chave(x.n - 1);
    }

    // =====================================================================
    //                    INSERÇÃO (split na subida)
    // =====================================================================

    /** O que um split devolve ao pai: a chave que sobe e o novo nó da direita. */
    private static final class Promocao<T> {
        final T chave;
        final No234<T> direita;

        Promocao(T chave, No234<T> direita) {
            this.chave = chave;
            this.direita = direita;
        }
    }

    /**
     * Insere {@code k}.
     * @return {@code true} se inseriu; {@code false} se era duplicata (rejeitada).
     */
    public boolean inserir(T k) {
        if (k == null) {
            throw new IllegalArgumentException("chave nula não é permitida");
        }
        if (contem(k)) {
            passo("duplicata rejeitada");
            publicar("inserir " + k);
            return false;
        }
        if (raiz == null) {
            raiz = new No234<>();
            raiz.chaves[0] = k;
            raiz.n = 1;
        } else {
            Promocao<T> p = inserir(raiz, k);
            if (p != null) {
                // O split chegou à raiz: nasce uma raiz nova com a chave promovida.
                // É SÓ AQUI que a altura cresce — por isso as folhas ficam no mesmo nível.
                No234<T> novaRaiz = new No234<>();
                novaRaiz.chaves[0] = p.chave;
                novaRaiz.filhos[0] = raiz;
                novaRaiz.filhos[1] = p.direita;
                novaRaiz.n = 1;
                raiz = novaRaiz;
                passo("nova raiz [" + p.chave + "]: altura +1");
            }
        }
        tamanho++;
        publicar("inserir " + k);
        return true;
    }

    /** Desce até a folha; na volta da recursão, encaixa as chaves promovidas. */
    private Promocao<T> inserir(No234<T> x, T k) {
        int i = posicao(x, k);
        if (x.ehFolha()) {
            return encaixar(x, i, k, null);
        }
        Promocao<T> p = inserir(x.filhos[i], k);
        if (p == null) {
            return null;                    // nenhum split abaixo: nada a fazer aqui
        }
        // o filho i se dividiu em (filhos[i], p.direita); p.chave entra na posição i
        return encaixar(x, i, p.chave, p.direita);
    }

    /**
     * Coloca a chave {@code k} na posição {@code i} de {@code x}, com
     * {@code direita} como filho logo à direita dela (posição i+1).
     * Se {@code x} já é um nó-4, faz o SPLIT antes:
     * <pre>
     *   [a | b | c]   recebe k   =>   b sobe;   [a]  e  [c]   e k entra em um deles
     * </pre>
     * @return a promoção para o pai, ou null se coube sem split.
     */
    private Promocao<T> encaixar(No234<T> x, int i, T k, No234<T> direita) {
        if (!x.estaCheio()) {
            inserirNaPosicao(x, i, k, direita);
            return null;
        }
        // ---- SPLIT do nó-4 ----
        String antes = x.toString();
        T meio = x.chave(1);
        No234<T> novo = new No234<>();
        novo.chaves[0] = x.chaves[2];
        novo.filhos[0] = x.filhos[2];
        novo.filhos[1] = x.filhos[3];
        novo.n = 1;
        x.chaves[1] = null;
        x.chaves[2] = null;
        x.filhos[2] = null;
        x.filhos[3] = null;
        x.n = 1;
        // k vai para a metade esquerda (posições 0..1) ou direita (2..3)
        if (i <= 1) {
            inserirNaPosicao(x, i, k, direita);
        } else {
            inserirNaPosicao(novo, i - 2, k, direita);
        }
        passo("split de " + antes + " (" + meio + " sobe) => " + x + " e " + novo);
        return new Promocao<>(meio, novo);
    }

    /** Deslocamento simples dentro do vetor (o nó tem espaço). */
    private void inserirNaPosicao(No234<T> x, int i, T k, No234<T> direita) {
        for (int j = x.n; j > i; j--) {
            x.chaves[j] = x.chaves[j - 1];
        }
        if (!x.ehFolha()) {
            for (int j = x.n + 1; j > i + 1; j--) {
                x.filhos[j] = x.filhos[j - 1];
            }
            x.filhos[i + 1] = direita;
        }
        x.chaves[i] = k;
        x.n++;
    }

    // =====================================================================
    //                    EXCLUSÃO (correção na descida)
    // =====================================================================

    /**
     * Remove {@code k}.
     * @return {@code true} se removeu; {@code false} se não existia
     *         (a árvore pode ter sido reorganizada no caminho, mas continua válida).
     */
    public boolean remover(T k) {
        if (raiz == null) {
            return false;
        }
        boolean removeu = remover(raiz, k);
        if (raiz.n == 0) {
            // A raiz perdeu a última chave numa fusão: o filho único vira raiz.
            // É SÓ AQUI que a altura diminui.
            if (raiz.ehFolha()) {
                raiz = null;
            } else {
                raiz = raiz.filhos[0];
                passo("raiz vazia descartada: altura -1");
            }
        }
        if (removeu) {
            tamanho--;
        }
        publicar("remover " + k + (removeu ? "" : " (não encontrada)"));
        return removeu;
    }

    /**
     * Pré-condição: {@code x} é a raiz ou tem pelo menos 2 chaves. Assim,
     * tirar uma chave de x nunca o deixa vazio.
     */
    private boolean remover(No234<T> x, T k) {
        int i = posicao(x, k);
        boolean achouAqui = i < x.n && k.compareTo(x.chave(i)) == 0;

        if (achouAqui) {
            if (x.ehFolha()) {
                // CASO 1: chave numa folha => remove direto (a pré-condição garante sobra).
                removerDaFolha(x, i);
                return true;
            }
            No234<T> esq = x.filhos[i];
            No234<T> dir = x.filhos[i + 1];
            if (esq.n >= 2) {
                // CASO 2a: filho esquerdo tem sobra => troca pela chave ANTECESSORA
                // (maior da subárvore esquerda) e remove a antecessora lá embaixo.
                T pred = maximo(esq);
                x.chaves[i] = pred;
                passo("troca " + k + " pelo antecessor " + pred);
                return remover(esq, pred);
            }
            if (dir.n >= 2) {
                // CASO 2b: filho direito tem sobra => usa a chave SUCESSORA.
                T suc = minimo(dir);
                x.chaves[i] = suc;
                passo("troca " + k + " pelo sucessor " + suc);
                return remover(dir, suc);
            }
            // CASO 2c: os dois filhos são nós-2 => FUSÃO: [esq] + k + [dir]
            // vira um nó-4 e continuamos removendo k dentro dele.
            fundir(x, i);
            return remover(esq, k);
        }

        if (x.ehFolha()) {
            return false;                   // não existe
        }

        // CASO 3: a chave está na subárvore filhos[i]. Antes de descer,
        // garantimos que esse filho tenha pelo menos 2 chaves.
        No234<T> c = x.filhos[i];
        if (c.n == 1) {
            if (i > 0 && x.filhos[i - 1].n >= 2) {
                emprestarDaEsquerda(x, i);              // CASO 3a (irmão esquerdo)
            } else if (i < x.n && x.filhos[i + 1].n >= 2) {
                emprestarDaDireita(x, i);               // CASO 3a (irmão direito)
            } else if (i < x.n) {
                fundir(x, i);                           // CASO 3b com o irmão direito
            } else {
                fundir(x, i - 1);                       // CASO 3b com o irmão esquerdo
                c = x.filhos[i - 1];
            }
        }
        return remover(c, k);
    }

    private void removerDaFolha(No234<T> x, int i) {
        for (int j = i; j < x.n - 1; j++) {
            x.chaves[j] = x.chaves[j + 1];
        }
        x.chaves[x.n - 1] = null;
        x.n--;
    }

    /**
     * FUSÃO (merge) dos filhos i e i+1 de x, ambos nós-2, com a chave i de x:
     * <pre>
     *        [ ... p ... ]                [ ... ... ]
     *          /     \          =>            |
     *        [a]     [c]                  [a | p | c]
     * </pre>
     */
    private void fundir(No234<T> x, int i) {
        No234<T> esq = x.filhos[i];
        No234<T> dir = x.filhos[i + 1];
        T desce = x.chave(i);
        String antes = esq + " + " + desce + " + " + dir;

        esq.chaves[esq.n] = desce;
        for (int j = 0; j < dir.n; j++) {
            esq.chaves[esq.n + 1 + j] = dir.chaves[j];
        }
        if (!esq.ehFolha()) {
            for (int j = 0; j <= dir.n; j++) {
                esq.filhos[esq.n + 1 + j] = dir.filhos[j];
            }
        }
        esq.n += 1 + dir.n;

        // tira a chave i e o filho i+1 de x
        for (int j = i; j < x.n - 1; j++) {
            x.chaves[j] = x.chaves[j + 1];
        }
        for (int j = i + 1; j < x.n; j++) {
            x.filhos[j] = x.filhos[j + 1];
        }
        x.chaves[x.n - 1] = null;
        x.filhos[x.n] = null;
        x.n--;
        passo("fusão " + antes + " => " + esq);
    }

    /**
     * EMPRÉSTIMO pela esquerda (rotação de chave): a última chave do irmão
     * esquerdo sobe para o pai e a chave do pai desce para o filho i.
     * <pre>
     *        [ ... p ... ]               [ ... b ... ]
     *         /       \        =>          /       \
     *      [a | b]    [c]               [a]      [p | c]
     * </pre>
     */
    private void emprestarDaEsquerda(No234<T> x, int i) {
        No234<T> c = x.filhos[i];
        No234<T> irmao = x.filhos[i - 1];
        for (int j = c.n; j > 0; j--) {
            c.chaves[j] = c.chaves[j - 1];
        }
        if (!c.ehFolha()) {
            for (int j = c.n + 1; j > 0; j--) {
                c.filhos[j] = c.filhos[j - 1];
            }
            c.filhos[0] = irmao.filhos[irmao.n];
            irmao.filhos[irmao.n] = null;
        }
        c.chaves[0] = x.chaves[i - 1];
        c.n++;
        x.chaves[i - 1] = irmao.chaves[irmao.n - 1];
        irmao.chaves[irmao.n - 1] = null;
        irmao.n--;
        passo("empréstimo do irmão esquerdo: " + x.chave(i - 1) + " sobe, " + c.chave(0) + " desce");
    }

    /** EMPRÉSTIMO pela direita: espelho do método acima. */
    private void emprestarDaDireita(No234<T> x, int i) {
        No234<T> c = x.filhos[i];
        No234<T> irmao = x.filhos[i + 1];
        c.chaves[c.n] = x.chaves[i];
        if (!c.ehFolha()) {
            c.filhos[c.n + 1] = irmao.filhos[0];
        }
        c.n++;
        x.chaves[i] = irmao.chaves[0];
        for (int j = 0; j < irmao.n - 1; j++) {
            irmao.chaves[j] = irmao.chaves[j + 1];
        }
        if (!irmao.ehFolha()) {
            for (int j = 0; j < irmao.n; j++) {
                irmao.filhos[j] = irmao.filhos[j + 1];
            }
            irmao.filhos[irmao.n] = null;
        }
        irmao.chaves[irmao.n - 1] = null;
        irmao.n--;
        passo("empréstimo do irmão direito: " + x.chave(i) + " sobe, " + c.chave(c.n - 1) + " desce");
    }

    // =====================================================================
    //                       CONSULTAS E VALIDAÇÃO
    // =====================================================================

    public int tamanho() { return tamanho; }

    public boolean estaVazia() { return raiz == null; }

    public No234<T> getRaiz() { return raiz; }

    /** Altura em níveis (vazia = 0, só a raiz = 1). */
    public int altura() {
        int h = 0;
        for (No234<T> x = raiz; x != null; x = x.ehFolha() ? null : x.filhos[0]) {
            h++;
        }
        return h;
    }

    /** Quantidade de nós (cada nó guarda de 1 a 3 chaves). */
    public int quantidadeNos() {
        return contarNos(raiz);
    }

    private int contarNos(No234<T> x) {
        if (x == null) {
            return 0;
        }
        int s = 1;
        if (!x.ehFolha()) {
            for (int i = 0; i <= x.n; i++) {
                s += contarNos(x.filhos[i]);
            }
        }
        return s;
    }

    public List<T> emOrdem() {
        List<T> saida = new ArrayList<>(tamanho);
        emOrdem(raiz, saida);
        return saida;
    }

    private void emOrdem(No234<T> x, List<T> saida) {
        if (x == null) {
            return;
        }
        for (int i = 0; i < x.n; i++) {
            if (!x.ehFolha()) {
                emOrdem(x.filhos[i], saida);
            }
            saida.add(x.chave(i));
        }
        if (!x.ehFolha()) {
            emOrdem(x.filhos[x.n], saida);
        }
    }

    /**
     * Confere todas as invariantes e lança {@link IllegalStateException} na
     * primeira violação. @return a altura.
     */
    public int verificarInvariantes() {
        if (raiz == null) {
            if (tamanho != 0) {
                throw new IllegalStateException("árvore vazia com tamanho " + tamanho);
            }
            return 0;
        }
        int[] profundidadeFolha = {-1};
        int[] contagem = {0};
        verificar(raiz, null, null, 1, profundidadeFolha, contagem);
        if (contagem[0] != tamanho) {
            throw new IllegalStateException("tamanho " + tamanho + " difere da contagem " + contagem[0]);
        }
        return profundidadeFolha[0];
    }

    public boolean ehValida() {
        try {
            verificarInvariantes();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private void verificar(No234<T> x, T min, T max, int nivel, int[] profFolha, int[] contagem) {
        if (x.n < 1 || x.n > 3) {
            throw new IllegalStateException("nó com " + x.n + " chaves no nível " + nivel);
        }
        for (int i = 0; i < x.n; i++) {
            T k = x.chave(i);
            if (k == null) {
                throw new IllegalStateException("chave nula dentro de " + x);
            }
            if (i > 0 && x.chave(i - 1).compareTo(k) >= 0) {
                throw new IllegalStateException("chaves fora de ordem em " + x);
            }
            if (min != null && k.compareTo(min) <= 0 || max != null && k.compareTo(max) >= 0) {
                throw new IllegalStateException("chave " + k + " fora do intervalo do pai em " + x);
            }
        }
        for (int i = x.n; i < 3; i++) {
            if (x.chaves[i] != null) {
                throw new IllegalStateException("lixo em posição livre de " + x);
            }
        }
        contagem[0] += x.n;
        if (x.ehFolha()) {
            for (int i = 0; i < 4; i++) {
                if (x.filhos[i] != null) {
                    throw new IllegalStateException("folha com filho em " + x);
                }
            }
            if (profFolha[0] == -1) {
                profFolha[0] = nivel;
            } else if (profFolha[0] != nivel) {
                throw new IllegalStateException("folhas em níveis diferentes: "
                        + profFolha[0] + " e " + nivel);
            }
            return;
        }
        for (int i = 0; i <= x.n; i++) {
            if (x.filhos[i] == null) {
                throw new IllegalStateException("nó interno " + x + " sem o filho " + i);
            }
            T lo = (i == 0) ? min : x.chave(i - 1);
            T hi = (i == x.n) ? max : x.chave(i);
            verificar(x.filhos[i], lo, hi, nivel + 1, profFolha, contagem);
        }
        for (int i = x.n + 1; i < 4; i++) {
            if (x.filhos[i] != null) {
                throw new IllegalStateException("filho sobrando em " + x);
            }
        }
    }
}
