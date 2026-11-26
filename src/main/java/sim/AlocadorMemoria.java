package sim;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import tree234.Arvore234;

/**
 * Alocador de memória simulado com BEST-FIT e FUSÃO de blocos adjacentes,
 * usando DUAS árvores 2-3-4 sobre os MESMOS blocos livres.
 *
 * <p><b>Por que duas árvores?</b> Uma árvore de busca só é rápida para a
 * ordem pela qual está organizada. O best-fit precisa da ordem por TAMANHO
 * ("menor bloco que caiba") e a fusão precisa da ordem por ENDEREÇO ("quem
 * está colado em mim?"). Com uma única árvore, uma das duas operações viraria
 * uma varredura O(n). Com duas, ambas são O(log n). (Alocadores reais fazem
 * algo parecido, combinando estruturas diferentes; o kernel Linux, por
 * exemplo, usa listas por ordem no buddy allocator e rubro-negras no vmalloc.)</p>
 *
 * <p><b>Escolha didática:</b> não existe uma árvore 2-3-4 "dedicada" no kernel.
 * Usamos a 2-3-4 aqui porque a lauda pede sua implementação e porque toda
 * rubro-negra É uma 2-3-4 codificada em nós binários.</p>
 *
 * <p>Estrutura auxiliar: um {@link HashMap} endereço → tamanho para os blocos
 * ALOCADOS (precisamos saber o tamanho na hora do {@code liberar}). Ele não
 * participa do best-fit nem da fusão.</p>
 */
public class AlocadorMemoria {

    private final long inicio;
    private final long capacidade;

    private final Arvore234<Bloco.PorTamanho> livresPorTamanho = new Arvore234<>();
    private final Arvore234<Bloco.PorEndereco> livresPorEndereco = new Arvore234<>();
    private final Map<Long, Long> alocados = new HashMap<>();

    private Consumer<String> log = s -> { };

    public AlocadorMemoria(long inicio, long capacidade) {
        if (inicio < 0 || capacidade <= 0 || inicio > Long.MAX_VALUE - capacidade) throw new IllegalArgumentException("faixa de memória inválida");
        this.inicio = inicio;
        this.capacidade = capacidade;
        adicionarLivre(new Bloco(inicio, capacidade));
    }

    public void setLog(Consumer<String> log) {
        this.log = (log == null) ? s -> { } : log;
    }

    private void adicionarLivre(Bloco b) {
        livresPorTamanho.inserir(b.porTamanho());
        livresPorEndereco.inserir(b.porEndereco());
    }

    private void retirarLivre(Bloco b) {
        boolean r1 = livresPorTamanho.remover(b.porTamanho());
        boolean r2 = livresPorEndereco.remover(b.porEndereco());
        if (!r1 || !r2) {
            throw new IllegalStateException("bloco " + b + " não estava nas duas árvores");
        }
    }

    /**
     * BEST-FIT: procura o MENOR bloco livre com tamanho >= pedido
     * (operação "teto" na árvore por tamanho). Se sobrar espaço, o resto volta
     * a ser um bloco livre.
     *
     * @return endereço alocado, ou -1 se não há bloco grande o bastante
     *         (pode acontecer mesmo havendo memória livre total suficiente:
     *         é a FRAGMENTAÇÃO EXTERNA).
     */
    public long alocar(long tamanho) {
        if (tamanho <= 0) {
            throw new IllegalArgumentException("tamanho deve ser positivo");
        }
        Bloco.PorTamanho achado = livresPorTamanho.teto(Bloco.PorTamanho.consultaMinima(tamanho));
        if (achado == null) {
            log.accept("alocar(" + tamanho + "): FALHOU — nenhum bloco livre cabe (fragmentação)");
            return -1;
        }
        Bloco b = achado.getBloco();
        retirarLivre(b);
        if (b.getTamanho() > tamanho) {
            adicionarLivre(new Bloco(b.getEndereco() + tamanho, b.getTamanho() - tamanho));
        }
        alocados.put(b.getEndereco(), tamanho);
        log.accept("alocar(" + tamanho + "): best-fit escolheu " + b + " => endereço " + b.getEndereco());
        return b.getEndereco();
    }

    /**
     * Libera um bloco e FUNDE com os vizinhos livres colados a ele:
     * <pre>
     *   [livre A][LIBERADO][livre C]   =>   [   um único bloco livre   ]
     * </pre>
     * O vizinho da esquerda é o ANTECESSOR por endereço; o da direita, o SUCESSOR.
     */
    public void liberar(long endereco) {
        Long tamanho = alocados.remove(endereco);
        if (tamanho == null) {
            throw new IllegalArgumentException("endereço " + endereco
                    + " não está alocado (double free ou endereço inválido)");
        }
        long ini = endereco;
        long fim = endereco + tamanho;
        StringBuilder msg = new StringBuilder("liberar(" + endereco + "+" + tamanho + ")");

        Bloco.PorEndereco esq = livresPorEndereco.antecessor(Bloco.PorEndereco.consulta(endereco));
        if (esq != null && esq.getBloco().getFim() == ini) {
            retirarLivre(esq.getBloco());
            ini = esq.getBloco().getEndereco();
            msg.append(" funde com vizinho esquerdo ").append(esq.getBloco());
        }
        Bloco.PorEndereco dir = livresPorEndereco.sucessor(Bloco.PorEndereco.consulta(endereco));
        if (dir != null && dir.getBloco().getEndereco() == fim) {
            retirarLivre(dir.getBloco());
            fim = dir.getBloco().getFim();
            msg.append(" funde com vizinho direito ").append(dir.getBloco());
        }
        Bloco novo = new Bloco(ini, fim - ini);
        adicionarLivre(novo);
        log.accept(msg.append(" => livre ").append(novo).toString());
    }

    // ----------------------------- estatísticas -----------------------------

    public long memoriaLivre() {
        long s = 0;
        for (Bloco.PorEndereco b : livresPorEndereco.emOrdem()) {
            s += b.getBloco().getTamanho();
        }
        return s;
    }

    public long maiorBlocoLivre() {
        Bloco.PorTamanho m = livresPorTamanho.maximo();
        return (m == null) ? 0 : m.getBloco().getTamanho();
    }

    public int quantidadeBlocosLivres() { return livresPorEndereco.tamanho(); }

    public int quantidadeAlocados() { return alocados.size(); }

    public boolean estaAlocado(long endereco) { return alocados.containsKey(endereco); }

    /** 1 - maiorBloco/livreTotal: 0 = nada fragmentado; perto de 1 = muito fragmentado. */
    public double fragmentacaoExterna() {
        long livre = memoriaLivre();
        return (livre == 0) ? 0.0 : 1.0 - (double) maiorBlocoLivre() / livre;
    }

    public Arvore234<Bloco.PorTamanho> getLivresPorTamanho() { return livresPorTamanho; }

    public Arvore234<Bloco.PorEndereco> getLivresPorEndereco() { return livresPorEndereco; }

    /**
     * Invariantes do alocador: as duas árvores válidas e com os mesmos blocos;
     * blocos livres sem sobreposição e SEM dois livres colados (a fusão foi
     * feita); livre + alocado = capacidade.
     */
    public void verificarInvariantes() {
        livresPorTamanho.verificarInvariantes();
        livresPorEndereco.verificarInvariantes();
        if (livresPorTamanho.tamanho() != livresPorEndereco.tamanho()) {
            throw new IllegalStateException("as duas árvores têm tamanhos diferentes");
        }
        List<Bloco.PorEndereco> livres = livresPorEndereco.emOrdem();
        long somaLivre = 0;
        for (int i = 0; i < livres.size(); i++) {
            Bloco b = livres.get(i).getBloco();
            if (!livresPorTamanho.contem(b.porTamanho())) {
                throw new IllegalStateException("bloco " + b + " ausente na árvore por tamanho");
            }
            if (b.getEndereco() < inicio || b.getFim() > inicio + capacidade) {
                throw new IllegalStateException("bloco " + b + " fora da memória");
            }
            if (i > 0) {
                Bloco a = livres.get(i - 1).getBloco();
                if (a.getFim() > b.getEndereco()) {
                    throw new IllegalStateException("blocos livres sobrepostos: " + a + " e " + b);
                }
                if (a.getFim() == b.getEndereco()) {
                    throw new IllegalStateException("blocos livres adjacentes não fundidos: " + a + " e " + b);
                }
            }
            somaLivre += b.getTamanho();
        }
        long somaAlocada = 0;
        for (long t : alocados.values()) {
            somaAlocada += t;
        }
        if (somaLivre + somaAlocada != capacidade) {
            throw new IllegalStateException("livre (" + somaLivre + ") + alocado (" + somaAlocada
                    + ") != capacidade (" + capacidade + ")");
        }
    }
}
