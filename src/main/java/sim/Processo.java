package sim;

/**
 * Processo do simulador de SO (genérico, não usa nada do kernel real).
 *
 * <p>A ORDEM NATURAL é a chave composta {@code (vruntime, pid)}:
 * primeiro o menor vruntime; empate é resolvido pelo menor PID. Como o PID é
 * único, dois processos distintos nunca são "iguais" para a árvore, e o
 * desempate é sempre o mesmo (determinístico) — útil para repetir a demo.</p>
 *
 * <p><b>Cuidado didático:</b> o vruntime faz parte da chave. Ele SÓ pode mudar
 * enquanto o processo está FORA da árvore (o escalonador remove, executa,
 * atualiza e reinsere). Alterar a chave de um nó que está dentro da árvore
 * quebraria a ordem da árvore de busca. Por isso {@link #avancar} é
 * package-private.</p>
 */
public final class Processo implements Comparable<Processo> {

    /** Peso de um processo com nice 0 (mesmo valor de referência do Linux). */
    public static final int PESO_NICE_0 = 1024;

    private final int pid;
    private final String nome;
    private final int nice;
    private final int peso;
    private long vruntime;
    private long tempoExecutado;
    private long tempoRestante;

    /**
     * @param pid identificador único
     * @param nome nome legível
     * @param nice prioridade de -20 (mais CPU) a 19 (menos CPU)
     * @param tempoTotal tempo de CPU de que o processo precisa (unidades simuladas)
     */
    public Processo(int pid, String nome, int nice, long tempoTotal) {
        this(pid, nome, nice, tempoTotal, 0);
    }

    /**
     * Versão com vruntime inicial (usada na demo para a árvore não começar
     * com todos empatados). O escalonador ainda aplica max(vruntime, minVruntime).
     */
    public Processo(int pid, String nome, int nice, long tempoTotal, long vruntimeInicial) {
        if (tempoTotal <= 0) throw new IllegalArgumentException("tempoTotal deve ser positivo");
        this.vruntime = vruntimeInicial;
        if (nice < -20 || nice > 19) {
            throw new IllegalArgumentException("nice deve estar entre -20 e 19");
        }
        this.pid = pid;
        this.nome = nome;
        this.nice = nice;
        this.peso = pesoDoNice(nice);
        this.tempoRestante = tempoTotal;
    }

    /**
     * Aproximação da tabela de pesos do Linux: cada nível de nice muda o peso
     * em cerca de 25% (peso = 1024 / 1,25^nice). Não copiamos a tabela real;
     * a ideia é a mesma: mais peso => vruntime cresce mais devagar => mais CPU.
     */
    static int pesoDoNice(int nice) {
        return (int) Math.max(1, Math.round(PESO_NICE_0 / Math.pow(1.25, nice)));
    }

    /** Executa {@code delta} unidades de CPU real e atualiza o vruntime ponderado. */
    void avancar(long delta) {
        long efetivo = Math.min(delta, tempoRestante);
        tempoExecutado += efetivo;
        tempoRestante -= efetivo;
        vruntime += Math.max(1, efetivo * PESO_NICE_0 / peso);
    }

    void definirVruntime(long novo) {
        this.vruntime = novo;
    }

    public boolean terminou() { return tempoRestante <= 0; }

    public int getPid() { return pid; }

    public String getNome() { return nome; }

    public int getNice() { return nice; }

    public int getPeso() { return peso; }

    public long getVruntime() { return vruntime; }

    public long getTempoExecutado() { return tempoExecutado; }

    public long getTempoRestante() { return tempoRestante; }

    @Override
    public int compareTo(Processo outro) {
        int c = Long.compare(this.vruntime, outro.vruntime);
        return (c != 0) ? c : Integer.compare(this.pid, outro.pid);
    }

    /** Rótulo curto para gráficos: "P7 vr=120". */
    public String rotulo() {
        return "P" + pid + " vr=" + vruntime;
    }

    @Override
    public String toString() {
        return "P" + pid + "(" + nome + ", nice=" + nice + ", vruntime=" + vruntime + ")";
    }
}
