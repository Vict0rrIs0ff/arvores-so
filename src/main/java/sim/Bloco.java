package sim;

/**
 * Um bloco de memória livre: começa em {@code endereco} e tem {@code tamanho}
 * unidades (pense em bytes ou em páginas). Imutável.
 *
 * <p>O mesmo bloco precisa ser achado de DOIS jeitos diferentes, por isso há
 * duas "chaves" (duas ordens) para ele:</p>
 * <ul>
 *   <li>{@link PorTamanho}: ordem {@code (tamanho, endereco)} — para o
 *       BEST-FIT (menor bloco que caiba). O endereço desempata blocos de mesmo
 *       tamanho: assim nunca há duas chaves iguais.</li>
 *   <li>{@link PorEndereco}: ordem {@code endereco} — para achar os
 *       VIZINHOS e fundir blocos adjacentes. Endereços livres nunca se repetem.</li>
 * </ul>
 */
public final class Bloco {

    private final long endereco;
    private final long tamanho;

    public Bloco(long endereco, long tamanho) {
        if (tamanho <= 0) {
            throw new IllegalArgumentException("tamanho deve ser positivo");
        }
        this.endereco = endereco;
        this.tamanho = tamanho;
    }

    public long getEndereco() { return endereco; }

    public long getTamanho() { return tamanho; }

    /** Primeiro endereço DEPOIS do bloco. */
    public long getFim() { return endereco + tamanho; }

    public PorTamanho porTamanho() { return new PorTamanho(this); }

    public PorEndereco porEndereco() { return new PorEndereco(this); }

    @Override
    public String toString() {
        return "@" + endereco + "+" + tamanho;
    }

    /** Chave (tamanho, endereço) — usada pela árvore do best-fit. */
    public static final class PorTamanho implements Comparable<PorTamanho> {
        final Bloco bloco;

        PorTamanho(Bloco bloco) { this.bloco = bloco; }

        /** Chave de busca: "o menor bloco com pelo menos {@code tamanho}". */
        static PorTamanho consultaMinima(long tamanho) {
            return new PorTamanho(new Bloco(Long.MIN_VALUE, Math.max(1, tamanho)));
        }

        public Bloco getBloco() { return bloco; }

        @Override
        public int compareTo(PorTamanho o) {
            int c = Long.compare(bloco.tamanho, o.bloco.tamanho);
            return (c != 0) ? c : Long.compare(bloco.endereco, o.bloco.endereco);
        }

        @Override
        public String toString() { return bloco.tamanho + "@" + bloco.endereco; }
    }

    /** Chave endereço — usada pela árvore de fusão de vizinhos. */
    public static final class PorEndereco implements Comparable<PorEndereco> {
        final Bloco bloco;

        PorEndereco(Bloco bloco) { this.bloco = bloco; }

        static PorEndereco consulta(long endereco) {
            return new PorEndereco(new Bloco(endereco, 1));
        }

        public Bloco getBloco() { return bloco; }

        @Override
        public int compareTo(PorEndereco o) {
            return Long.compare(bloco.endereco, o.bloco.endereco);
        }

        @Override
        public String toString() { return "@" + bloco.endereco + "+" + bloco.tamanho; }
    }
}
