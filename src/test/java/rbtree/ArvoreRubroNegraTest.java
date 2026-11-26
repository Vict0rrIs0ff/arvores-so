package rbtree;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testes da rubro-negra. ORÁCULO: uma lista ordenada simples (ArrayList +
 * busca binária), que NÃO é árvore — evitamos TreeMap/TreeSet de propósito.
 */
class ArvoreRubroNegraTest {

    /** Oráculo: lista sempre ordenada, sem repetidos. */
    private static final class ListaOrdenada {
        final List<Integer> itens = new ArrayList<>();

        boolean inserir(int v) {
            int i = Collections.binarySearch(itens, v);
            if (i >= 0) {
                return false;
            }
            itens.add(-i - 1, v);
            return true;
        }

        boolean remover(int v) {
            int i = Collections.binarySearch(itens, v);
            if (i < 0) {
                return false;
            }
            itens.remove(i);
            return true;
        }
    }

    @Test
    @DisplayName("árvore vazia é válida e não acha nada")
    void vazia() {
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        assertTrue(a.estaVazia());
        assertEquals(0, a.verificarInvariantes());
        assertNull(a.buscar(5));
        assertNull(a.minimo());
        assertNull(a.removerMinimo());
        assertFalse(a.remover(5));
    }

    @Test
    @DisplayName("inserção crescente 1..100 (pior caso de uma BST comum) continua balanceada")
    void insercaoCrescente() {
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        for (int i = 1; i <= 100; i++) {
            assertTrue(a.inserir(i));
            a.verificarInvariantes();
        }
        assertEquals(100, a.tamanho());
        // limite teórico: altura <= 2*log2(n+1)
        assertTrue(a.altura() <= 2 * (Math.log(101) / Math.log(2)), "altura " + a.altura());
        assertEquals(1, a.minimo());
        assertEquals(100, a.maximo());
    }

    @Test
    @DisplayName("duplicatas são rejeitadas sem alterar a árvore")
    void duplicatas() {
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        for (int v : new int[] {50, 30, 70, 30, 50}) {
            a.inserir(v);
        }
        assertEquals(3, a.tamanho());
        assertFalse(a.inserir(70));
        assertEquals(List.of(30, 50, 70), a.emOrdem());
        a.verificarInvariantes();
    }

    @Test
    @DisplayName("mínimo de 21 nós exigido pela lauda: insere 25, remove 10, valida a cada passo")
    void vinteEUmNos() {
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        int[] valores = {41, 38, 31, 12, 19, 8, 45, 50, 3, 27, 33, 60, 1, 22, 15,
                         70, 55, 48, 9, 25, 36, 64, 5, 17, 29};
        for (int v : valores) {
            assertTrue(a.inserir(v));
            a.verificarInvariantes();
        }
        assertTrue(a.tamanho() >= 21);
        for (int i = 0; i < 10; i++) {
            assertTrue(a.remover(valores[i]));
            a.verificarInvariantes();
        }
        assertEquals(15, a.tamanho());
        for (int i = 10; i < valores.length; i++) {
            assertEquals(valores[i], a.buscar(valores[i]));
        }
        for (int i = 0; i < 10; i++) {
            assertNull(a.buscar(valores[i]));
        }
    }

    @Test
    @DisplayName("operações aleatórias comparadas com o oráculo (20.000 operações)")
    void aleatorioContraOraculo() {
        Random r = new Random(2026);
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        ListaOrdenada oraculo = new ListaOrdenada();
        for (int op = 0; op < 20_000; op++) {
            int v = r.nextInt(500);
            switch (r.nextInt(3)) {
                case 0, 1 -> assertEquals(oraculo.inserir(v), a.inserir(v));
                default -> assertEquals(oraculo.remover(v), a.remover(v));
            }
            if (op % 50 == 0) {
                a.verificarInvariantes();
                assertEquals(oraculo.itens, a.emOrdem());
            }
        }
        a.verificarInvariantes();
        assertEquals(oraculo.itens, a.emOrdem());
        // esvazia tudo, removendo sempre o mínimo
        while (!a.estaVazia()) {
            assertEquals(oraculo.itens.remove(0), a.removerMinimo());
            a.verificarInvariantes();
        }
    }

    @Test
    @DisplayName("o observador recebe rotações e recolorações (usado na plotagem)")
    void observador() {
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        List<String> passos = new ArrayList<>();
        a.setObservador(passos::add);
        a.inserir(10);
        a.inserir(20);
        a.inserir(30);   // linha reta à direita => caso 3 => rotação à esquerda em 10
        assertTrue(passos.stream().anyMatch(p -> p.contains("rotação à ESQUERDA em 10")), passos.toString());
        a.inserir(40);   // tio vermelho => caso 1 (recoloração)
        assertTrue(passos.stream().anyMatch(p -> p.startsWith("caso 1")), passos.toString());
        assertEquals(20, a.getRaiz().getValor());
    }

    @Test
    @DisplayName("um validador que detecta árvore quebrada (teste do próprio teste)")
    void validadorDetectaErro() {
        ArvoreRubroNegra<Integer> a = new ArvoreRubroNegra<>();
        for (int i = 1; i <= 10; i++) {
            a.inserir(i);
        }
        a.getRaiz().cor = No.Cor.VERMELHO; // sabotagem proposital
        assertFalse(a.ehValida());
    }
}
