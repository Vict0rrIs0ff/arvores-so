# Decisões de projeto (o que a lauda pede para "apontar explicitamente")

## 1. Elementos repetidos

| Árvore | Chave | Política para repetidos |
|---|---|---|
| Rubro-negra (escalonador) | `(vruntime, pid)` | **Rejeita** duplicata (`inserir` devolve `false`). Dois processos com o **mesmo vruntime não são duplicatas**: o PID (único) desempata de forma determinística, e o menor PID fica à esquerda. |
| 2-3-4 por tamanho (best-fit) | `(tamanho, endereço)` | **Rejeita** duplicata. Dois blocos de mesmo tamanho são desempatados pelo endereço, que é único entre blocos livres. |
| 2-3-4 por endereço (fusão) | `endereço` | **Rejeita** duplicata. Endereços livres nunca se repetem. |
| k-D (só explicação) | `(origem, destino, porta, proto)` | Empate na dimensão do nó vai para a **direita**; ponto idêntico em tudo é **rejeitado**. |

**Por que rejeitar, e não contar repetições nem permitir chaves iguais?** Porque, nos dois problemas, uma chave repetida seria um **erro**: o mesmo PID duas vezes na fila, ou o mesmo bloco livre duas vezes (um *double free*). A chave composta garante que as repetições "legítimas" (mesmo vruntime, mesmo tamanho) não colidam.

## 2. Inserção: como cada árvore insere

| | Rubro-negra | 2-3-4 |
|---|---|---|
| Onde entra | Como folha, pela busca binária comum, **pintada de VERMELHO** | Sempre numa **folha** |
| Correção | **Na subida** (bottom-up, CLRS): casos 1, 2 e 3 | **Na subida** (bottom-up): split do nó-4 e promoção da chave do meio |
| Remoção | Sucessor em ordem + correção na subida (casos 1 a 4) | **Na descida** (top-down, CLRS): garante pelo menos 2 chaves no filho antes de descer (empréstimo ou fusão) |

Escolhemos o split bottom-up na 2-3-4 para que a inserção ficasse **idêntica, passo a passo, à da rubro-negra** (veja `equivalencia-rb-234.md`).

## 3. Estruturas de dados usadas (a lauda pede para apresentar as "outras")

**Nas árvores (proibido usar biblioteca):**
- `No<T>`: nó com referências para **esquerda, direita e pai**, no estilo lista duplamente encadeada, mais 1 campo de cor. As folhas apontam para um **sentinela NIL** único (preto), como no CLRS.
- `No234<T>`: nó com **vetor fixo de 3 chaves** e **vetor fixo de 4 filhos**, mais um contador `n`.

**Apoio, fora da lógica das árvores (explicar na apresentação):**

| Estrutura (Java) | Onde | Para quê | Participa do balanceamento? |
|---|---|---|---|
| `HashMap<Integer, Processo>` | `Escalonador` | Achar um processo pelo PID (para o "kill") | Não |
| `HashMap<Long, Long>` | `AlocadorMemoria` | Saber o tamanho de um bloco **alocado** na hora do `liberar` | Não |
| `ArrayList` | Percursos em ordem, histórico | Devolver listas | Não |
| `ArrayDeque` | `ImpressoraTexto` | Fila do percurso em largura (imprimir a 2-3-4 por nível) | Não |

**Não usamos:** `TreeMap`, `TreeSet`, `PriorityQueue`, `ConcurrentSkipListMap` nem qualquer biblioteca de árvore. Nos testes, o **oráculo** é uma `ArrayList` mantida ordenada com busca binária, e não um `TreeMap`.

## 4. Correção importante: o alocador usa DUAS árvores 2-3-4

A ideia inicial era "uma 2-3-4 com chave endereço **ou** (tamanho, endereço)". Na prática, **precisamos das duas ao mesmo tempo**:

- O **best-fit** precisa da ordem por **tamanho** ("menor bloco ≥ pedido" = operação *teto*).
- A **fusão de blocos adjacentes** precisa da ordem por **endereço** ("quem está colado em mim?" = *antecessor* e *sucessor*).

Com uma única árvore, uma das operações viraria uma varredura O(n). Com duas árvores sobre os mesmos blocos, ambas ficam O(log n). O custo é manter as duas sincronizadas, e `AlocadorMemoria.verificarInvariantes()` confere isso.

## 5. Simplificações do simulador (dizer na apresentação)

- É um simulador **genérico**: não usa nenhuma função real do kernel do Linux nem do Windows.
- Escalonador: uma CPU; sem cgroups; sem preempção por wake-up; os pesos são uma **aproximação** da tabela do Linux (`1024 / 1,25^nice`); o mais à esquerda é recalculado em O(log n), enquanto o Linux guarda esse ponteiro em cache (`rb_root_cached`).
- Alocador: memória contínua de 4096 unidades, sem alinhamento e sem páginas.

## 6. Fatos sobre o kernel: conferir antes de citar

Os nomes abaixo vieram de memória e **podem variar por versão**. Abram cada um em **https://elixir.bootlin.com/linux/latest/source** e confirmem antes de colocar no slide.

| Afirmação | Onde conferir | Status |
|---|---|---|
| Rubro-negra genérica do kernel (`rb_insert_color`, `rb_erase`) | `lib/rbtree.c`, `include/linux/rbtree.h` | conferir |
| CFS: fila de prontos em rubro-negra, chave vruntime | `kernel/sched/fair.c` | conferir |
| A transição para **EEVDF** começou no Linux 6.6. Em v6.6, a árvore é ordenada por `vruntime` e aumentada com `min_deadline` | `kernel/sched/fair.c` (procurar `__entity_less`, `min_vruntime`/`min_deadline`) | confirmado em v6.6 |
| Timers de alta resolução: `timerqueue` sobre rubro-negra | `lib/timerqueue.c` | conferir |
| epoll: rubro-negra de descritores monitorados | `fs/eventpoll.c` | conferir |
| VMAs migraram de rubro-negra para **maple tree** no **Linux 6.1** | `lib/maple_tree.c`, `mm/mmap.c` | conferir |
| nftables: sets com hash, rbtree e pipapo | `net/netfilter/nft_set_*.c` | conferir |
| Windows: árvore VAD (Virtual Address Descriptors); algoritmo AVL não confirmado por versão | Livro *Windows Internals* (capítulo de memória) | **conferir**: as fontes variam conforme a versão do Windows |
| Índices de sistemas de arquivos variam: ext4 usa HTree por hash; NTFS, XFS, Btrfs e APFS usam estruturas arbóreas próprias; a hierarquia de diretórios é n-ária; referências por links podem introduzir ciclos | Documentação de cada sistema de arquivos | ok como ideia geral |
| **Não existe** 2-3-4 dedicada nem k-D no kernel mainline | — | dizer "até onde pesquisamos" |

## 7. Perguntas para o professor (validar antes da entrega)

1. Usar **Graphviz** (programa externo, só desenha a partir de um arquivo de texto `.dot`) conta como "biblioteca de plotagem" permitida? Toda a lógica da árvore é nossa.
2. Os testes usam **JUnit 5**. O oráculo é uma `ArrayList` ordenada, **não** `TreeMap`. Está ok?
3. Na 2-3-4, "no mínimo 21 nós" vale só para as binárias? (A lauda diz "árvores binárias". Mesmo assim, a demo do alocador gera 23 blocos livres, ou seja, 23 chaves na 2-3-4.)

## Referências verificadas na revisão

- [CFS v6.5](https://docs.kernel.org/6.5/scheduler/sched-design-CFS.html)
- [EEVDF](https://docs.kernel.org/scheduler/sched-eevdf.html) e [fair.c v6.6](https://github.com/torvalds/linux/blob/v6.6/kernel/sched/fair.c).
- [Maple tree v6.1](https://www.kernel.org/doc/html/v6.1/core-api/maple_tree.html).
- [VAD Microsoft](https://learn.microsoft.com/en-us/windows-hardware/drivers/debuggercmds/-vad): não confirma AVL por versão.
