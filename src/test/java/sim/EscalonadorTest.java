package sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EscalonadorTest {

    @Test
    @DisplayName("chave (vruntime, pid): mesmo vruntime é desempatado pelo PID")
    void desempatePorPid() {
        Processo a = new Processo(7, "a", 0, 100);
        Processo b = new Processo(3, "b", 0, 100);
        assertTrue(b.compareTo(a) < 0);
        assertTrue(a.compareTo(b) > 0);
        assertEquals(0, a.compareTo(a));
    }

    @Test
    @DisplayName("o próximo é sempre o de menor vruntime (nó mais à esquerda)")
    void proximoEhOMaisAEsquerda() {
        Escalonador e = new Escalonador();
        for (int pid = 1; pid <= 25; pid++) {
            e.adicionar(new Processo(pid, "p" + pid, 0, 1_000));
        }
        assertEquals(25, e.quantidadeProntos());
        for (int i = 0; i < 300; i++) {
            Processo esperado = e.getFilaProntos().emOrdem().get(0);
            Escalonador.Execucao ex = e.executarFatia();
            assertSame(esperado, ex.processo);
            e.getFilaProntos().verificarInvariantes();
        }
    }

    @Test
    @DisplayName("justiça: processos de mesmo nice recebem CPU parecida")
    void justica() {
        Escalonador e = new Escalonador();
        for (int pid = 1; pid <= 22; pid++) {
            e.adicionar(new Processo(pid, "p" + pid, 0, 1_000_000));
        }
        e.simular(2_000, null);
        long min = Long.MAX_VALUE;
        long max = 0;
        for (int pid = 1; pid <= 22; pid++) {
            long t = e.buscarPorPid(pid).getTempoExecutado();
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        assertTrue(max - min <= 10, "diferença de CPU " + (max - min));
    }

    @Test
    @DisplayName("nice menor (mais peso) recebe mais CPU")
    void prioridade() {
        Escalonador e = new Escalonador();
        e.adicionar(new Processo(1, "importante", -5, 1_000_000));
        e.adicionar(new Processo(2, "normal", 0, 1_000_000));
        e.adicionar(new Processo(3, "background", 5, 1_000_000));
        e.simular(3_000, null);
        long t1 = e.buscarPorPid(1).getTempoExecutado();
        long t2 = e.buscarPorPid(2).getTempoExecutado();
        long t3 = e.buscarPorPid(3).getTempoExecutado();
        assertTrue(t1 > t2 && t2 > t3, t1 + " " + t2 + " " + t3);
    }

    @Test
    @DisplayName("processos terminam, saem da árvore e kill remove pelo PID")
    void terminoEKill() {
        Escalonador e = new Escalonador();
        for (int pid = 1; pid <= 21; pid++) {
            e.adicionar(new Processo(pid, "p" + pid, 0, 10 * pid));
        }
        assertTrue(e.encerrar(21));
        assertFalse(e.encerrar(21));
        List<Escalonador.Execucao> h = e.simular(100_000, null);
        assertEquals(0, e.quantidadeProntos());
        assertEquals(20, e.getFinalizados().size());
        assertTrue(h.stream().anyMatch(x -> x.terminou));
        e.getFilaProntos().verificarInvariantes();
    }

    @Test
    @DisplayName("processo novo entra com vruntime = minVruntime (não fura a fila)")
    void recemChegado() {
        Escalonador e = new Escalonador();
        e.adicionar(new Processo(1, "velho", 0, 1_000_000));
        e.adicionar(new Processo(2, "velho2", 0, 1_000_000));
        e.simular(50, null);
        Processo novo = new Processo(99, "novo", 0, 100);
        e.adicionar(novo);
        assertTrue(novo.getVruntime() >= e.getMinVruntime());
        assertTrue(novo.getVruntime() > 0);
        assertThrows(IllegalArgumentException.class, () -> e.adicionar(new Processo(99, "dup", 0, 1)));
    }
    @Test void rejeitaFatiaInvalida() {assertThrows(IllegalArgumentException.class, () -> new Escalonador(0, 0));}
    @Test void rejeitaProcessoSemTrabalho() {assertThrows(IllegalArgumentException.class, () -> new Processo(55, "vazio", 0, 0));}
    @Test
    void rejeitaProcessoFinalizado() {
        Escalonador e = new Escalonador();
        Processo p = new Processo(1, "curto", 0, 1);
        e.adicionar(p);
        e.executarFatia();
        assertThrows(IllegalArgumentException.class, () -> e.adicionar(p));
        assertEquals(0, e.quantidadeProntos());
    }

    @Test
    void killAtualizaMinVruntime() {
        Escalonador e = new Escalonador();
        e.adicionar(new Processo(1, "a", 0, 100, 10));
        e.adicionar(new Processo(2, "b", 0, 100, 50));
        assertTrue(e.encerrar(1));
        assertEquals(50L, e.getMinVruntime());
        e.adicionar(new Processo(3, "c", 0, 100));
        assertEquals(50L, e.buscarPorPid(3).getVruntime());
        e.getFilaProntos().verificarInvariantes();
    }
}
