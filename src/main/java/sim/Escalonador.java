package sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import rbtree.ArvoreRubroNegra;

/**
 * Escalonador simplificado "estilo CFS" (Completely Fair Scheduler).
 *
 * <p>Ideia: cada processo acumula um tempo virtual de execução (vruntime).
 * O próximo a rodar é sempre o de MENOR vruntime, ou seja, o nó MAIS À
 * ESQUERDA da árvore rubro-negra. Depois de rodar uma fatia, o vruntime
 * cresce (mais devagar para quem tem mais peso) e o processo é reinserido.</p>
 *
 * <p>Simplificações em relação ao Linux real (dizer na apresentação):
 * não há múltiplas CPUs, grupos de controle, preempção por wake-up, nem o
 * cache do nó mais à esquerda (o Linux guarda esse ponteiro em
 * {@code rb_root_cached}; aqui recalculamos em O(log n)). A partir do
 * Linux 6.6 começou a transição para EEVDF, que continua usando uma
 * rubro-negra (aumentada).</p>
 *
 * <p>Estrutura auxiliar: um {@link HashMap} pid → processo, só para achar
 * um processo pelo PID (a árvore é ordenada por vruntime, não por PID).
 * Ele NÃO participa da ordenação nem do balanceamento.</p>
 */
public class Escalonador {

    /** Período alvo em que todos os processos prontos deveriam rodar uma vez. */
    private final long periodoAlvo;
    /** Fatia mínima, para não trocar de processo o tempo todo. */
    private final long granularidadeMinima;

    private final ArvoreRubroNegra<Processo> filaProntos = new ArvoreRubroNegra<>();
    private final Map<Integer, Processo> porPid = new HashMap<>();
    private final List<Processo> finalizados = new ArrayList<>();

    private long minVruntime;
    private long somaPesos;
    private long relogio;

    public Escalonador(long periodoAlvo, long granularidadeMinima) {
        if (periodoAlvo <= 0 || granularidadeMinima <= 0) throw new IllegalArgumentException("período e granularidade devem ser positivos");
        this.periodoAlvo = periodoAlvo;
        this.granularidadeMinima = granularidadeMinima;
    }

    public Escalonador() {
        this(48, 4);
    }

    /** Registro de uma fatia executada (para log e testes). */
    public static final class Execucao {
        public final Processo processo;
        public final long inicio;
        public final long duracao;
        public final long vruntimeAntes;
        public final long vruntimeDepois;
        public final boolean terminou;

        Execucao(Processo p, long inicio, long duracao, long antes, long depois, boolean terminou) {
            this.processo = p;
            this.inicio = inicio;
            this.duracao = duracao;
            this.vruntimeAntes = antes;
            this.vruntimeDepois = depois;
            this.terminou = terminou;
        }

        @Override
        public String toString() {
            return String.format("t=%4d  P%-3d roda %3d  vruntime %5d -> %5d%s",
                    inicio, processo.getPid(), duracao, vruntimeAntes, vruntimeDepois,
                    terminou ? "  [TERMINOU]" : "");
        }
    }

    /**
     * Coloca um processo novo na fila. Como no CFS, um recém-chegado começa
     * com vruntime = minVruntime: assim ele não "fura a fila" para sempre
     * (vruntime 0) e também não fica para trás.
     */
    public void adicionar(Processo p) {
        if (p == null || p.terminou()) {
            throw new IllegalArgumentException("processo deve existir e ter trabalho restante");
        }
        if (porPid.containsKey(p.getPid())) {
            throw new IllegalArgumentException("PID " + p.getPid() + " já existe");
        }
        p.definirVruntime(Math.max(p.getVruntime(), minVruntime));
        filaProntos.inserir(p);
        porPid.put(p.getPid(), p);
        somaPesos += p.getPeso();
    }

    /** Próximo a executar: nó mais à esquerda (menor vruntime, desempate por PID). */
    public Processo proximo() {
        return filaProntos.minimo();
    }

    /** Fatia proporcional ao peso: periodo * peso / somaDosPesos (com piso). */
    long fatiaPara(Processo p) {
        long fatia = periodoAlvo * p.getPeso() / Math.max(1, somaPesos);
        return Math.max(granularidadeMinima, fatia);
    }

    /**
     * Um "tick" do escalonador: retira o mais à esquerda, executa uma fatia,
     * atualiza o vruntime e reinsere (ou finaliza).
     * @return o que aconteceu, ou null se não há processos prontos.
     */
    public Execucao executarFatia() {
        Processo p = filaProntos.removerMinimo();       // 1. tira da árvore
        if (p == null) {
            return null;
        }
        long antes = p.getVruntime();
        long fatia = Math.min(fatiaPara(p), p.getTempoRestante());
        long inicio = relogio;
        p.avancar(fatia);                                // 2. muda a chave FORA da árvore
        relogio += fatia;

        boolean terminou = p.terminou();
        if (terminou) {
            porPid.remove(p.getPid());
            somaPesos -= p.getPeso();
            finalizados.add(p);
        } else {
            filaProntos.inserir(p);                      // 3. reinsere com a nova chave
        }
        atualizarMinVruntime(p);
        return new Execucao(p, inicio, fatia, antes, p.getVruntime(), terminou);
    }

    /** minVruntime só cresce (monotônico), como no kernel. */
    private void atualizarMinVruntime(Processo ultimo) {
        Processo mais = filaProntos.minimo();
        long candidato = (mais == null) ? ultimo.getVruntime() : mais.getVruntime();
        minVruntime = Math.max(minVruntime, candidato);
    }

    /** Remove um processo (ex.: "kill") pelo PID. */
    public boolean encerrar(int pid) {
        Processo p = porPid.remove(pid);
        if (p == null) {
            return false;
        }
        filaProntos.remover(p);
        somaPesos -= p.getPeso();
        atualizarMinVruntime(p);
        return true;
    }

    /** Executa até {@code passos} fatias e devolve o histórico. */
    public List<Execucao> simular(int passos, Consumer<Execucao> aCadaPasso) {
        List<Execucao> historico = new ArrayList<>();
        for (int i = 0; i < passos; i++) {
            Execucao e = executarFatia();
            if (e == null) {
                break;
            }
            historico.add(e);
            if (aCadaPasso != null) {
                aCadaPasso.accept(e);
            }
        }
        return historico;
    }

    public Processo buscarPorPid(int pid) { return porPid.get(pid); }

    public ArvoreRubroNegra<Processo> getFilaProntos() { return filaProntos; }

    public List<Processo> getFinalizados() { return finalizados; }

    public int quantidadeProntos() { return filaProntos.tamanho(); }

    public long getMinVruntime() { return minVruntime; }

    public long getRelogio() { return relogio; }
}
