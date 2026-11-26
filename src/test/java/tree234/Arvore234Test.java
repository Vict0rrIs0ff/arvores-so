package tree234;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Testes da 2-3-4. Oráculo: lista ordenada simples (não é árvore). */
class Arvore234Test {

    @Test
    @DisplayName("vazia")
    void vazia() {
        Arvore234<Integer> a = new Arvore234<>();
        assertEquals(0, a.verificarInvariantes());
        assertNull(a.buscar(1));
        assertFalse(a.remover(1));
        assertNull(a.teto(1));
        assertNull(a.minimo());
    }

    @Test
    @DisplayName("split na raiz: a 4ª chave faz a altura crescer")
    void splitNaRaiz() {
        Arvore234<Integer> a = new Arvore234<>();
        List<String> passos = new ArrayList<>();
        a.setObservador(passos::add);
        a.inserir(10);
        a.inserir(20);
        a.inserir(30);
        assertEquals(1, a.altura());
        assertEquals(List.of(10, 20, 30), a.getRaiz().getChaves());
        a.inserir(40);
        assertEquals(2, a.altura());
        assertEquals(List.of(20), a.getRaiz().getChaves());
        assertEquals(List.of(10), a.getRaiz().getFilhos().get(0).getChaves());
        assertEquals(List.of(30, 40), a.getRaiz().getFilhos().get(1).getChaves());
        assertTrue(passos.get(3).contains("split"), passos.toString());
        a.verificarInvariantes();
    }

    @Test
    @DisplayName("duplicatas são rejeitadas")
    void duplicatas() {
        Arvore234<Integer> a = new Arvore234<>();
        assertTrue(a.inserir(5));
        assertFalse(a.inserir(5));
        assertEquals(1, a.tamanho());
    }

    @Test
    @DisplayName("insere 1..200 em ordem e remove tudo validando a cada passo")
    void sequencial() {
        Arvore234<Integer> a = new Arvore234<>();
        for (int i = 1; i <= 200; i++) {
            assertTrue(a.inserir(i));
            a.verificarInvariantes();
        }
        assertTrue(a.altura() <= 8, "altura " + a.altura());
        for (int i = 1; i <= 200; i++) {
            assertEquals(i, a.buscar(i));
        }
        for (int i = 200; i >= 1; i -= 2) {
            assertTrue(a.remover(i));
            a.verificarInvariantes();
        }
        for (int i = 1; i <= 200; i += 2) {
            assertTrue(a.remover(i));
            a.verificarInvariantes();
        }
        assertTrue(a.estaVazia());
    }

    @Test
    @DisplayName("aleatório contra oráculo, incluindo teto/piso/sucessor/antecessor")
    void aleatorioContraOraculo() {
        Random r = new Random(42);
        Arvore234<Integer> a = new Arvore234<>();
        List<Integer> oraculo = new ArrayList<>();
        for (int op = 0; op < 20_000; op++) {
            int v = r.nextInt(600);
            int pos = Collections.binarySearch(oraculo, v);
            if (r.nextInt(3) < 2) {
                assertEquals(pos < 0, a.inserir(v));
                if (pos < 0) {
                    oraculo.add(-pos - 1, v);
                }
            } else {
                assertEquals(pos >= 0, a.remover(v));
                if (pos >= 0) {
                    oraculo.remove(pos);
                }
            }
            if (op % 50 == 0) {
                a.verificarInvariantes();
                assertEquals(oraculo, a.emOrdem());
                int q = r.nextInt(620) - 10;
                assertEquals(tetoOraculo(oraculo, q, false), a.teto(q));
                assertEquals(tetoOraculo(oraculo, q, true), a.sucessor(q));
                assertEquals(pisoOraculo(oraculo, q, false), a.piso(q));
                assertEquals(pisoOraculo(oraculo, q, true), a.antecessor(q));
            }
        }
        a.verificarInvariantes();
        assertEquals(oraculo, a.emOrdem());
    }

    private static Integer tetoOraculo(List<Integer> l, int q, boolean estrito) {
        for (int v : l) {
            if (estrito ? v > q : v >= q) {
                return v;
            }
        }
        return null;
    }

    private static Integer pisoOraculo(List<Integer> l, int q, boolean estrito) {
        for (int i = l.size() - 1; i >= 0; i--) {
            int v = l.get(i);
            if (estrito ? v < q : v <= q) {
                return v;
            }
        }
        return null;
    }

    @Test
    @DisplayName("remoção exercita fusão e empréstimo")
    void fusaoEEmprestimo() {
        Arvore234<Integer> a = new Arvore234<>();
        List<String> passos = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            a.inserir(i);
        }
        a.setObservador(passos::add);
        for (int i = 1; i <= 30; i += 3) {
            a.remover(i);
            a.verificarInvariantes();
        }
        String tudo = String.join("\n", passos);
        assertTrue(tudo.contains("fusão"), tudo);
        assertTrue(tudo.contains("empréstimo"), tudo);
    }
}
