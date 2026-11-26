package equivalencia;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import equivalencia.RubroNegraPara234.Grupo;
import rbtree.ArvoreRubroNegra;
import tree234.Arvore234;

/**
 * Prova "na prática" da equivalência: inserindo a MESMA sequência nas duas
 * árvores, a leitura 2-3-4 da rubro-negra (preto + filhos vermelhos) é
 * idêntica, nó a nó, à árvore 2-3-4 com split na subida.
 *
 * <p>Obs.: a igualdade exata vale para INSERÇÕES. Na exclusão as duas
 * implementações fazem escolhas diferentes (sucessor x antecessor, fundir
 * antes de descer), então ambas continuam válidas, mas podem ficar com
 * formatos diferentes.</p>
 */
class EquivalenciaTest {

    private static int profundidadeFolhas(Grupo<Integer> g) {
        if (g.filhos.isEmpty()) {
            return 1;
        }
        int p = profundidadeFolhas(g.filhos.get(0));
        for (Grupo<Integer> f : g.filhos) {
            assertEquals(p, profundidadeFolhas(f), "folhas em níveis diferentes");
        }
        assertEquals(g.chaves.size() + 1, g.filhos.size());
        return p + 1;
    }

    @Test
    @DisplayName("exemplo da apresentação: 10, 20, 30, 15, 25, 5, 1, 40, 50")
    void exemploFixo() {
        int[] seq = {10, 20, 30, 15, 25, 5, 1, 40, 50};
        ArvoreRubroNegra<Integer> rb = new ArvoreRubroNegra<>();
        Arvore234<Integer> t = new Arvore234<>();
        for (int v : seq) {
            rb.inserir(v);
            t.inserir(v);
            Grupo<Integer> g1 = RubroNegraPara234.converter(rb);
            Grupo<Integer> g2 = RubroNegraPara234.converter(t);
            assertTrue(RubroNegraPara234.mesmaEstrutura(g1, g2),
                    "após inserir " + v + ": RB=" + g1 + " 234=" + g2);
        }
    }

    @Test
    @DisplayName("1.000 sequências aleatórias: mesma estrutura após cada inserção")
    void aleatorio() {
        Random r = new Random(123);
        for (int rodada = 0; rodada < 1_000; rodada++) {
            ArvoreRubroNegra<Integer> rb = new ArvoreRubroNegra<>();
            Arvore234<Integer> t = new Arvore234<>();
            int n = 1 + r.nextInt(60);
            for (int i = 0; i < n; i++) {
                int v = r.nextInt(200);
                assertEquals(rb.inserir(v), t.inserir(v));
                Grupo<Integer> g1 = RubroNegraPara234.converter(rb);
                assertTrue(RubroNegraPara234.mesmaEstrutura(g1, RubroNegraPara234.converter(t)));
                profundidadeFolhas(g1);
            }
        }
    }

    @Test
    @DisplayName("depois de exclusões, a leitura 2-3-4 da rubro-negra continua sendo uma 2-3-4 válida")
    void exclusoesMantemForma234() {
        Random r = new Random(9);
        ArvoreRubroNegra<Integer> rb = new ArvoreRubroNegra<>();
        for (int i = 0; i < 3_000; i++) {
            int v = r.nextInt(300);
            if (r.nextBoolean()) {
                rb.inserir(v);
            } else {
                rb.remover(v);
            }
            Grupo<Integer> g = RubroNegraPara234.converter(rb);
            if (g != null) {
                profundidadeFolhas(g);
                assertTrue(g.chaves.size() >= 1 && g.chaves.size() <= 3);
            }
        }
    }
}
