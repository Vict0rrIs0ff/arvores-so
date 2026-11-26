package app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;

import rbtree.ArvoreRubroNegra;
import sim.AlocadorMemoria;
import sim.Bloco;
import sim.Escalonador;
import sim.Processo;
import tree234.Arvore234;
import viz.ExportadorDot;
import viz.GravadorPassos;
import viz.ImpressoraTexto;

/**
 * Ponto de entrada das demonstrações.
 *
 * <pre>
 *   mvn -q exec:java -Dexec.args="escalonador"
 *   mvn -q exec:java -Dexec.args="alocador"
 *   mvn -q exec:java -Dexec.args="equivalencia"
 *   mvn -q exec:java -Dexec.args="tudo"
 *   mvn -q exec:java -Dexec.args="interativo"
 * </pre>
 * Os arquivos .dot (e .png, se o Graphviz estiver instalado) vão para {@code saida/}.
 */
public final class Main {

    private static final Path SAIDA = Path.of("saida");
    private static final boolean GRAPHVIZ = ExportadorDot.graphvizDisponivel();

    private Main() { }

    public static void main(String[] args) throws IOException {
        String modo = (args.length == 0) ? "ajuda" : args[0].toLowerCase();
        switch (modo) {
            case "escalonador" -> demoEscalonador();
            case "alocador" -> demoAlocador();
            case "equivalencia" -> demoEquivalencia();
            case "tudo" -> {
                demoEscalonador();
                demoAlocador();
                demoEquivalencia();
            }
            case "interativo" -> interativo();
            default -> ajuda();
        }
    }

    private static void ajuda() {
        System.out.println("""
                Uso: mvn -q exec:java -Dexec.args="<modo>"
                  escalonador   rubro-negra no escalonador estilo CFS (25 processos)
                  alocador      2-3-4 no alocador de memória (best-fit + fusão)
                  equivalencia  a mesma sequência na rubro-negra e na 2-3-4, lado a lado
                  tudo          os três acima
                  interativo    console para inserir/remover/buscar ao vivo
                Saída gráfica em: saida/  (PNG exige Graphviz instalado: comando 'dot')""");
    }

    private static void titulo(String t) {
        System.out.println();
        System.out.println("=".repeat(72));
        System.out.println("  " + t);
        System.out.println("=".repeat(72));
    }

    private static void salvarERenderizar(String dot, Path arquivo) throws IOException {
        ExportadorDot.salvar(dot, arquivo);
        if (GRAPHVIZ) {
            ExportadorDot.renderizar(arquivo, "png");
        }
    }

    private static void limpar(Path pasta) throws IOException {
        if (Files.exists(pasta)) {
            try (var arquivos = Files.walk(pasta)) {
                arquivos.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                        .forEach(p -> p.toFile().delete());
            }
        }
        Files.createDirectories(pasta);
    }

    // =====================================================================
    //                 1) RUBRO-NEGRA NO ESCALONADOR (CFS)
    // =====================================================================

    private static void demoEscalonador() throws IOException {
        titulo("RUBRO-NEGRA no escalonador estilo CFS — chave (vruntime, pid)");
        Path pasta = SAIDA.resolve("escalonador");
        limpar(pasta);

        Escalonador esc = new Escalonador(48, 4);
        ArvoreRubroNegra<Processo> fila = esc.getFilaProntos();
        Function<Processo, String> rot = Processo::rotulo;

        // a) inserção dos 25 processos, gravando cada rotação/recoloração
        GravadorPassos insercoes = new GravadorPassos(pasta.resolve("1_insercoes"),
                t -> ExportadorDot.rubroNegra(fila, rot, t, false));
        fila.setObservador(p -> {
            System.out.println("   . " + p);
            insercoes.passo(p);
        });
        String[] nomes = {"systemd", "kworker", "bash", "sshd", "chrome", "code", "java", "python",
                          "nginx", "postgres", "cron", "dbus", "Xorg", "pulseaudio", "firefox",
                          "docker", "containerd", "vim", "htop", "gcc", "make", "node", "redis",
                          "spotify", "slack"};
        int[] nices = {-5, -10, 0, 0, 0, 0, 0, 0, -2, -2, 5, 0, -5, 0, 0,
                       0, 0, 0, 0, 5, 5, 0, -2, 10, 3};
        // vruntimes iniciais variados para a árvore não ficar trivial (desempate por PID quando iguais)
        long[] vrIniciais = {0, 0, 12, 8, 30, 30, 4, 22, 16, 40, 2, 26, 10, 36, 6,
                             18, 34, 14, 28, 20, 38, 24, 32, 44, 42};
        for (int i = 0; i < nomes.length; i++) {
            Processo p = new Processo(i + 1, nomes[i], nices[i], 40 + 13L * i, vrIniciais[i]);
            System.out.println("inserir " + p);
            esc.adicionar(p);
        }
        fila.verificarInvariantes();
        fila.setObservador(null);
        System.out.println();
        System.out.println("Fila de prontos com " + fila.tamanho() + " processos, altura "
                + fila.altura() + ", altura preta " + fila.verificarInvariantes() + ":");
        System.out.println(ImpressoraTexto.rubroNegra(fila, rot));
        salvarERenderizar(ExportadorDot.rubroNegra(fila, rot, "Fila de prontos inicial (25 processos)", false),
                pasta.resolve("2_fila_inicial.dot"));
        salvarERenderizar(ExportadorDot.rubroNegra(fila, rot, "Mesma fila com as folhas NIL", true),
                pasta.resolve("2b_fila_inicial_com_nil.dot"));

        // b) busca
        Processo alvo = esc.buscarPorPid(15);
        System.out.println("busca de " + alvo + " na árvore: "
                + (fila.buscar(alvo) == alvo ? "ENCONTRADO" : "não encontrado"));

        // c) simulação: o mais à esquerda roda, vruntime cresce, reinsere
        System.out.println();
        System.out.println("Simulação (cada linha: remove o mais à esquerda, executa, reinsere):");
        GravadorPassos ticks = new GravadorPassos(pasta.resolve("3_ticks"),
                t -> ExportadorDot.rubroNegra(fila, rot, t, false));
        esc.simular(30, e -> {
            System.out.println("  " + e + "   próximo: "
                    + (esc.proximo() == null ? "-" : "P" + esc.proximo().getPid()));
            ticks.passo("tick P" + e.processo.getPid() + " " + e.vruntimeAntes + " para " + e.vruntimeDepois);
        });
        fila.verificarInvariantes();

        // d) exclusão com rebalanceamento: "kill" de 5 processos
        System.out.println();
        GravadorPassos remocoes = new GravadorPassos(pasta.resolve("4_remocoes"),
                t -> ExportadorDot.rubroNegra(fila, rot, t, false));
        fila.setObservador(p -> {
            System.out.println("   . " + p);
            remocoes.passo(p);
        });
        for (int pid : new int[] {5, 12, 1, 20, 9}) {
            Processo p = esc.buscarPorPid(pid);
            if (p != null) {
                System.out.println("kill " + p);
                esc.encerrar(pid);
                fila.verificarInvariantes();
            }
        }
        fila.setObservador(null);
        System.out.println();
        System.out.println("Fila final (" + fila.tamanho() + " processos):");
        System.out.println(ImpressoraTexto.rubroNegra(fila, rot));
        salvarERenderizar(ExportadorDot.rubroNegra(fila, rot, "Fila depois da simulação e dos kills", false),
                pasta.resolve("5_fila_final.dot"));

        int img = insercoes.renderizarTodos() + ticks.renderizarTodos() + remocoes.renderizarTodos();
        relatorioSaida(pasta, img);
    }

    // =====================================================================
    //                 2) 2-3-4 NO ALOCADOR DE MEMÓRIA
    // =====================================================================

    private static void demoAlocador() throws IOException {
        titulo("2-3-4 no alocador de memória — best-fit + fusão de blocos adjacentes");
        Path pasta = SAIDA.resolve("alocador");
        limpar(pasta);

        AlocadorMemoria mem = new AlocadorMemoria(0, 4096);
        Arvore234<Bloco.PorTamanho> porTam = mem.getLivresPorTamanho();
        Arvore234<Bloco.PorEndereco> porEnd = mem.getLivresPorEndereco();
        Function<Bloco.PorTamanho, String> rotTam = Bloco.PorTamanho::toString;
        Function<Bloco.PorEndereco, String> rotEnd = Bloco.PorEndereco::toString;
        mem.setLog(s -> System.out.println("  " + s));

        // a) aloca 44 blocos de tamanhos variados
        int[] tamanhos = {64, 32, 96, 16, 48, 80, 24, 56, 40, 72, 8, 88, 36, 60, 20, 44, 28, 52,
                          12, 68, 76, 84, 34, 58, 18, 42, 26, 50, 14, 66, 30, 62, 22, 46, 38, 54,
                          10, 70, 74, 90, 33, 57, 21, 45};
        List<Long> enderecos = new ArrayList<>();
        System.out.println("Alocando " + tamanhos.length + " blocos:");
        mem.setLog(null);
        for (int t : tamanhos) {
            enderecos.add(mem.alocar(t));
        }
        System.out.println("  ok. livres: " + mem.quantidadeBlocosLivres() + " bloco(s)");

        // b) libera os de índice par: buracos NÃO adjacentes => ~22 blocos livres
        System.out.println("Liberando os blocos de índice par (cria buracos separados):");
        for (int i = 0; i < enderecos.size(); i += 2) {
            mem.liberar(enderecos.get(i));
        }
        mem.verificarInvariantes();
        System.out.printf("  %d blocos livres, %d unidades livres, maior bloco %d, fragmentação externa %.0f%%%n",
                mem.quantidadeBlocosLivres(), mem.memoriaLivre(), mem.maiorBlocoLivre(),
                100 * mem.fragmentacaoExterna());
        System.out.println();
        System.out.println("Árvore 2-3-4 por (tamanho, endereço) — usada no best-fit:");
        System.out.println(ImpressoraTexto.arvore234(porTam, rotTam));
        System.out.println("Árvore 2-3-4 por endereço — usada na fusão:");
        System.out.println(ImpressoraTexto.arvore234(porEnd, rotEnd));
        salvarERenderizar(ExportadorDot.arvore234(porTam, rotTam, "Livres por (tamanho@endereço) — best-fit"),
                pasta.resolve("1_livres_por_tamanho.dot"));
        salvarERenderizar(ExportadorDot.arvore234(porEnd, rotEnd, "Livres por endereço — fusão"),
                pasta.resolve("1_livres_por_endereco.dot"));

        // c) passo a passo: cada operação gera uma imagem da árvore por tamanho
        GravadorPassos gTam = new GravadorPassos(pasta.resolve("2_passos_por_tamanho"),
                t -> ExportadorDot.arvore234(porTam, rotTam, t));
        GravadorPassos gEnd = new GravadorPassos(pasta.resolve("3_passos_por_endereco"),
                t -> ExportadorDot.arvore234(porEnd, rotEnd, t));
        porTam.setObservador(s -> {
            System.out.println("     [por tamanho]  " + s);
            gTam.passo(s);
        });
        porEnd.setObservador(s -> {
            System.out.println("     [por endereço] " + s);
            gEnd.passo(s);
        });
        mem.setLog(s -> System.out.println("  >> " + s));

        System.out.println("Best-fit: pedidos de 30, 60 e 9 unidades");
        long a = mem.alocar(30);
        mem.alocar(60);
        mem.alocar(9);
        System.out.println("Liberando blocos vizinhos de buracos (dispara FUSÃO):");
        mem.liberar(enderecos.get(1));      // entre os buracos 0 e 2
        mem.liberar(enderecos.get(5));      // entre os buracos 4 e 6
        mem.liberar(a);
        System.out.println("Pedido grande (500): só cabe no bloco final");
        mem.alocar(500);
        mem.verificarInvariantes();

        porTam.setObservador(null);
        porEnd.setObservador(null);
        System.out.println();
        System.out.println("Estado final por tamanho:");
        System.out.println(ImpressoraTexto.arvore234(porTam, rotTam));
        salvarERenderizar(ExportadorDot.arvore234(porTam, rotTam, "Final — livres por tamanho"),
                pasta.resolve("4_final_por_tamanho.dot"));
        salvarERenderizar(ExportadorDot.arvore234(porEnd, rotEnd, "Final — livres por endereço"),
                pasta.resolve("4_final_por_endereco.dot"));
        relatorioSaida(pasta, gTam.renderizarTodos() + gEnd.renderizarTodos());
    }

    // =====================================================================
    //                 3) EQUIVALÊNCIA RUBRO-NEGRA <-> 2-3-4
    // =====================================================================

    private static void demoEquivalencia() throws IOException {
        titulo("EQUIVALÊNCIA: rubro-negra lida como 2-3-4 x árvore 2-3-4 real");
        Path pasta = SAIDA.resolve("equivalencia");
        limpar(pasta);
        int[] seq = {10, 20, 30, 15, 25, 5, 1, 40, 50};
        ArvoreRubroNegra<Integer> rb = new ArvoreRubroNegra<>();
        Arvore234<Integer> t = new Arvore234<>();
        List<String> passosRb = new ArrayList<>();
        rb.setObservador(passosRb::add);
        t.setObservador(s -> System.out.println("   2-3-4: " + s));
        Function<Integer, String> rot = String::valueOf;

        int k = 0;
        for (int v : seq) {
            k++;
            passosRb.clear();
            System.out.println();
            System.out.println("--- inserir " + v + " ---");
            rb.inserir(v);
            t.inserir(v);
            passosRb.forEach(p -> System.out.println("   RB:    " + p));
            System.out.print(ImpressoraTexto.rubroNegra(rb, rot));
            System.out.print(ImpressoraTexto.arvore234(t, rot));
            String pre = String.format("%02d_inserir_%d_", k, v);
            salvarERenderizar(ExportadorDot.rubroNegra(rb, rot, "Rubro-negra após inserir " + v, true),
                    pasta.resolve(pre + "a_rubronegra.dot"));
            salvarERenderizar(ExportadorDot.rubroNegraComo234(rb, rot,
                    "Rubro-negra agrupada (preto + vermelhos) após " + v), pasta.resolve(pre + "b_rb_como_234.dot"));
            salvarERenderizar(ExportadorDot.arvore234(t, rot, "Árvore 2-3-4 real após inserir " + v),
                    pasta.resolve(pre + "c_234.dot"));
            boolean igual = equivalencia.RubroNegraPara234.mesmaEstrutura(
                    equivalencia.RubroNegraPara234.converter(rb), equivalencia.RubroNegraPara234.converter(t));
            System.out.println("   mesma estrutura? " + (igual ? "SIM" : "NÃO"));
        }
        relatorioSaida(pasta, 0);
    }

    // =====================================================================
    //                         4) MODO INTERATIVO
    // =====================================================================

    private static void interativo() throws IOException {
        ArvoreRubroNegra<Integer> rb = new ArvoreRubroNegra<>();
        Arvore234<Integer> t = new Arvore234<>();
        Function<Integer, String> rot = String::valueOf;
        rb.setObservador(p -> System.out.println("   RB: " + p));
        t.setObservador(p -> System.out.println("   2-3-4: " + p));
        Path pasta = SAIDA.resolve("interativo");
        Files.createDirectories(pasta);
        System.out.println("""
                Comandos (aplicados nas DUAS árvores):
                  i 10 20 30   insere      r 20   remove      b 15   busca
                  a 25         insere 25 números aleatórios (1..99)
                  v            mostra      s      sair
                A cada comando, saida/interativo/atual_rb.png e atual_234.png são atualizados.""");
        java.util.Random rnd = new java.util.Random();
        try (Scanner in = new Scanner(System.in)) {
            while (true) {
                System.out.print("> ");
                if (!in.hasNextLine()) {
                    break;
                }
                String[] p = in.nextLine().trim().split("\\s+");
                if (p[0].isEmpty()) {
                    continue;
                }
                try {
                    switch (p[0]) {
                        case "s" -> { return; }
                        case "i" -> {
                            for (int j = 1; j < p.length; j++) {
                                int v = Integer.parseInt(p[j]);
                                System.out.println("inserir " + v + ": RB=" + rb.inserir(v) + " 2-3-4=" + t.inserir(v));
                            }
                        }
                        case "a" -> {
                            int qtd = (p.length > 1) ? Integer.parseInt(p[1]) : 25;
                            rb.setObservador(null);
                            t.setObservador(null);
                            int inseridos = 0;
                            while (inseridos < qtd && rb.tamanho() < 99) {
                                int v = 1 + rnd.nextInt(99);
                                if (rb.inserir(v)) {
                                    t.inserir(v);
                                    inseridos++;
                                }
                            }
                            rb.setObservador(x -> System.out.println("   RB: " + x));
                            t.setObservador(x -> System.out.println("   2-3-4: " + x));
                        }
                        case "r" -> {
                            int v = Integer.parseInt(p[1]);
                            System.out.println("remover " + v + ": RB=" + rb.remover(v) + " 2-3-4=" + t.remover(v));
                        }
                        case "b" -> {
                            int v = Integer.parseInt(p[1]);
                            System.out.println("buscar " + v + ": RB=" + (rb.buscar(v) != null)
                                    + " 2-3-4=" + (t.buscar(v) != null));
                            continue;
                        }
                        case "v" -> { }
                        default -> {
                            System.out.println("comando desconhecido");
                            continue;
                        }
                    }
                } catch (RuntimeException e) {
                    System.out.println("entrada inválida: " + e.getMessage());
                    continue;
                }
                rb.verificarInvariantes();
                t.verificarInvariantes();
                System.out.println("Rubro-negra (" + rb.tamanho() + " nós, altura " + rb.altura() + "):");
                System.out.print(ImpressoraTexto.rubroNegra(rb, rot));
                System.out.println("2-3-4 (" + t.tamanho() + " chaves em " + t.quantidadeNos()
                        + " nós, altura " + t.altura() + "):");
                System.out.print(ImpressoraTexto.arvore234(t, rot));
                salvarERenderizar(ExportadorDot.rubroNegra(rb, rot, "Rubro-negra", false), pasta.resolve("atual_rb.dot"));
                salvarERenderizar(ExportadorDot.arvore234(t, rot, "2-3-4"), pasta.resolve("atual_234.dot"));
            }
        }
    }

    private static void relatorioSaida(Path pasta, int imagensPassos) {
        System.out.println();
        System.out.println("Arquivos gerados em " + pasta.toAbsolutePath()
                + (GRAPHVIZ ? " (PNG gerados com Graphviz)" : " (só .dot — instale o Graphviz para PNG)"));
    }
}
