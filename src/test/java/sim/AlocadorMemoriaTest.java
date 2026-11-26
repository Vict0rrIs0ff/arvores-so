package sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AlocadorMemoriaTest {

    @Test
    @DisplayName("best-fit escolhe o MENOR bloco livre que cabe")
    void bestFit() {
        AlocadorMemoria m = new AlocadorMemoria(0, 1000);
        long a = m.alocar(100);  // [0,100)
        long b = m.alocar(50);   // [100,150)
        long c = m.alocar(200);  // [150,350)
        long d = m.alocar(30);   // [350,380)
        long e = m.alocar(10);   // [380,390)   resto livre: [390,1000) = 610
        m.liberar(b);            // buraco de 50 em 100
        m.liberar(d);            // buraco de 30 em 350
        m.verificarInvariantes();
        assertEquals(3, m.quantidadeBlocosLivres());
        // pedido de 25: cabem 30, 50 e 610 => best-fit pega o de 30 (endereço 350)
        assertEquals(350, m.alocar(25));
        // pedido de 40: cabem 50 e 610 => pega o de 50 (endereço 100)
        assertEquals(100, m.alocar(40));
        m.verificarInvariantes();
        assertEquals(0, a);
        assertEquals(150, c);
        assertEquals(380, e);
    }

    @Test
    @DisplayName("liberar funde com os vizinhos da esquerda e da direita")
    void fusao() {
        AlocadorMemoria m = new AlocadorMemoria(0, 300);
        long a = m.alocar(100);
        long b = m.alocar(100);
        long c = m.alocar(100);
        assertEquals(0, m.quantidadeBlocosLivres());
        m.liberar(a);
        m.liberar(c);
        assertEquals(2, m.quantidadeBlocosLivres());
        m.liberar(b);           // b está entre dois livres => vira um bloco só
        assertEquals(1, m.quantidadeBlocosLivres());
        assertEquals(300, m.maiorBlocoLivre());
        m.verificarInvariantes();
    }

    @Test
    @DisplayName("double free é detectado")
    void doubleFree() {
        AlocadorMemoria m = new AlocadorMemoria(0, 100);
        long a = m.alocar(10);
        m.liberar(a);
        assertThrows(IllegalArgumentException.class, () -> m.liberar(a));
    }

    @Test
    @DisplayName("fragmentação externa: há memória livre, mas nenhum bloco cabe")
    void fragmentacao() {
        AlocadorMemoria m = new AlocadorMemoria(0, 100);
        List<Long> ends = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            ends.add(m.alocar(10));
        }
        for (int i = 0; i < 10; i += 2) {
            m.liberar(ends.get(i));
        }
        assertEquals(50, m.memoriaLivre());
        assertEquals(-1, m.alocar(20));
        assertTrue(m.fragmentacaoExterna() > 0.7);
    }

    @Test
    @DisplayName("mais de 21 blocos livres na 2-3-4 e simulação aleatória")
    void aleatorio() {
        Random r = new Random(7);
        AlocadorMemoria m = new AlocadorMemoria(0, 100_000);
        List<Long> vivos = new ArrayList<>();
        int maxLivres = 0;
        for (int op = 0; op < 5_000; op++) {
            if (vivos.isEmpty() || r.nextInt(10) < 6) {
                long end = m.alocar(1 + r.nextInt(400));
                if (end >= 0) {
                    vivos.add(end);
                }
            } else {
                m.liberar(vivos.remove(r.nextInt(vivos.size())));
            }
            maxLivres = Math.max(maxLivres, m.quantidadeBlocosLivres());
            if (op % 25 == 0) {
                m.verificarInvariantes();
            }
        }
        assertTrue(maxLivres >= 21, "máximo de blocos livres: " + maxLivres);
        for (long end : vivos) {
            m.liberar(end);
        }
        m.verificarInvariantes();
        assertEquals(1, m.quantidadeBlocosLivres());
        assertEquals(100_000, m.memoriaLivre());
    }
    @Test void rejeitaFaixaDeEnderecoInvalida() {
      assertThrows(IllegalArgumentException.class, () -> new AlocadorMemoria(-1, 10));
      assertThrows(IllegalArgumentException.class, () -> new AlocadorMemoria(Long.MAX_VALUE - 4, 10));
    }
}
