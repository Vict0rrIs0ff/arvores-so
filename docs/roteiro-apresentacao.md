# Roteiro da apresentação: 12 minutos, 3 integrantes

**Equipe:** Victor de Pinho Sampaio · Icaro Sousa Santos · Luan Ramiro
**Limite:** 12 min (tolerância até 15). Meta: **terminar em 11:30** para sobrar fôlego.
**Regra da lauda:** todos falam, com conceitos, implementação e demonstração.

> A divisão abaixo é uma sugestão. Troquem os blocos se alguém dominar melhor outro assunto, mas mantenham os tempos.

## Visão geral

| Tempo | Quem | Bloco | Slides |
|---|---|---|---|
| 0:00 – 1:00 | **Victor** | Contexto: onde há árvores num SO | 1–2 |
| 1:00 – 4:00 | **Victor** | Rubro-negra: conceitos + demo do escalonador | 3–6 |
| 4:00 – 7:00 | **Icaro** | 2-3-4: conceitos + demo do alocador | 7–10 |
| 7:00 – 8:00 | **Icaro** | Equivalência rubro-negra ↔ 2-3-4 | 11–12 |
| 8:00 – 10:00 | **Luan** | k-D no firewall (explicação + exemplo) | 13–15 |
| 10:00 – 11:30 | **Luan** | Comparação dos balanceamentos, repositório, testes, conclusão | 16–18 |

Cada um fala cerca de 4 minutos.

---

## VICTOR (0:00 – 4:00)

### Slide 1–2 · Contexto (1 min)
- "Escolhemos sistemas operacionais porque o SO é cheio de árvores balanceadas."
- **Correção que vale dizer:** o sistema de arquivos *não* é árvore binária. A hierarquia de pastas é n-ária na hierarquia de diretórios; links podem criar referências adicionais e ciclos. Índices internos variam: ext4 usa HTree por hash; outros sistemas usam variantes B-tree/B+ tree.
- As árvores **binárias balanceadas** aparecem nas estruturas em memória do kernel: escalonador, timers, epoll e, até o Linux 6.1, o mapa de memória dos processos.
- "Nosso programa é um **simulador genérico** em Java, sem nenhuma função real do kernel."

### Slide 3–4 · Rubro-negra: conceitos (1 min 15 s)
- As 5 propriedades; foco em duas: **sem vermelho seguido de vermelho** e **mesma altura preta**, o que garante altura ≤ 2·log₂(n+1).
- Inserção: entra **vermelho**; se o pai também for vermelho:
  - **tio vermelho → recolorir** (o problema sobe dois níveis);
  - **tio preto → rotação** (joelho: duas rotações; linha reta: uma).
- Exclusão: se saiu um nó **preto**, falta um preto num caminho. São 4 casos (irmão vermelho; irmão preto com sobrinhos pretos; sobrinho interno vermelho; sobrinho externo vermelho).
- Repetidos: **chave `(vruntime, pid)`**. O mesmo vruntime é desempatado pelo PID; duplicata de verdade é rejeitada.

### Slide 5–6 · Demo do escalonador (1 min 45 s)
- Rodar: `mvn -q compile exec:java -Dexec.args="escalonador"` (**ou** mostrar as imagens já geradas, que é mais seguro).
- Mostrar `2_fila_inicial.png`: **25 processos** (lauda: mínimo de 21). Apontar o **nó mais à esquerda = próximo a rodar**.
- Mostrar 2 ou 3 imagens de `1_insercoes/`: um **caso 1** (recoloração) e um **caso 3** (rotação).
- Mostrar o log da simulação: "remove o mais à esquerda, roda, o vruntime cresce, reinsere". Quem tem nice menor (mais peso) ganha vruntime mais devagar.
- Mostrar uma imagem de `4_remocoes/` (o kill do P12 dispara os casos 3 e 4).
- **Frase de passagem:** "Agora o Icaro mostra a 2-3-4, que, como vão ver, é a mesma árvore com outra roupa."

---

## ICARO (4:00 – 8:00)

### Slide 7–8 · 2-3-4: conceitos (1 min 15 s)
- Nós com **1, 2 ou 3 chaves** (nó-2, nó-3, nó-4) e **todas as folhas no mesmo nível**.
- **Inserção:** sempre na folha; se o nó já é um nó-4, faz **split**: a chave do meio **sobe**. A árvore **cresce pela raiz**, e é por isso que as folhas ficam alinhadas.
- **Exclusão:** antes de descer para um filho com 1 chave, faz **empréstimo** de um irmão (rotação de chave pelo pai) ou **fusão** com um irmão. A árvore **encolhe pela raiz**.
- Implementação: **vetor fixo de 3 chaves e 4 filhos** por nó (dizer que é uma estrutura auxiliar dentro do nó).

### Slide 9–10 · Demo do alocador (1 min 45 s)
- Problema: memória livre fragmentada; pedido de N unidades → **best-fit** (menor bloco que caiba).
- **Ponto-chave de modelagem:** são **duas** 2-3-4 sobre os mesmos blocos, uma por **(tamanho, endereço)** para o best-fit e outra por **endereço** para a fusão. "Uma árvore só é rápida na ordem em que está organizada."
- Mostrar `1_livres_por_tamanho.png` (23 blocos livres) e o log: `alocar(30)` escolhe o bloco de 30; `liberar` **funde** com os vizinhos da esquerda e da direita.
- Apontar no log um **split**, uma **fusão** e um **empréstimo**.
- Dizer: "a 2-3-4 no alocador é **escolha didática**; não há 2-3-4 dedicada no kernel."

### Slide 11–12 · Equivalência (1 min)
- Regra: **preto + filhos vermelhos = um nó 2-3-4**.
- Mostrar lado a lado `04_inserir_15_a/b/c.png`: o **caso 1 (recoloração) é o split** do nó-4 [10|20|30], com 20 subindo.
- Mostrar `09_inserir_50`: raiz preta com dois filhos vermelhos = nó-4 [10|20|30].
- "O teste automatizado comprova isso em **1.000 sequências aleatórias**."
- **Passagem:** "As duas são árvores de busca em **uma** dimensão. O Luan mostra uma que trabalha em várias."

---

## LUAN (8:00 – 11:30)

### Slide 13–15 · k-D no firewall (2 min)
- Um pacote é um ponto em 4D: (origem, destino, porta, protocolo). Cada nível compara **uma dimensão diferente**, em ciclo.
- Construção pela **mediana** (mostrar a árvore de 7 pacotes de `docs/kd-tree.md`, seção 4).
- **Consulta por faixa:** a regra "TCP de origem 0–40 para destino 100–255" devolve {F, A} visitando 4 de 7 nós, porque a **poda** descarta a subárvore de D inteira.
- **Vizinho mais próximo:** Q = (50, 190) dá **B**. Mostrar a poda: "a distância até o plano já é maior que a melhor distância, então nem olhamos o outro lado".
- Honestidade: "até onde pesquisamos, o kernel não usa k-D; o nftables usa hash, rubro-negra e pipapo. Na literatura de classificação de pacotes há árvores parecidas (HiCuts, HyperCuts)."

### Slide 16 · Diferenças entre os balanceamentos (45 s)

| | Rubro-negra | 2-3-4 | k-D |
|---|---|---|---|
| Ferramenta | Recoloração + rotação | Split, fusão, empréstimo | Nenhuma: mediana na construção |
| Cresce por | Qualquer ponto (rotações ajustam) | Raiz | Folhas (pode degenerar) |
| Garantia | Altura ≤ 2·log n | Altura ≤ log n | Só se reconstruída |

### Slide 17–18 · Repositório, testes e conclusão (45 s)
- GitHub: README com os comandos (`mvn test`, `exec:java`).
- **32 testes JUnit** incluem verificações periódicas de invariantes nos testes aleatórios, com 20.000 operações aleatórias comparadas a um oráculo que **não é árvore**.
- Sem biblioteca de árvore: nós escritos à mão (esq/dir/pai; vetores fixos na 2-3-4). Estruturas de apoio: `HashMap` (PID → processo; endereço → tamanho), `ArrayList`, `ArrayDeque`, nenhuma no balanceamento.
- Fecho: "a rubro-negra e a 2-3-4 são a mesma ideia; o kernel prefere a rubro-negra porque o nó binário tem tamanho fixo e cabe dentro da própria estrutura do processo."

---

## Preparação para perguntas da banca

| Pergunta provável | Resposta curta |
|---|---|
| "Por que o novo nó entra vermelho?" | Não muda a altura preta; só pode quebrar a regra "vermelho com pai vermelho", que é local e fácil de corrigir. |
| "Qual o custo de uma rotação?" | O(1): só troca de ponteiros. Inserção usa no máximo 2 rotações; exclusão, no máximo 3. |
| "E se dois processos têm o mesmo vruntime?" | A chave é (vruntime, pid); o PID desempata, e o de menor PID roda antes. |
| "Por que remover e reinserir o processo, e não só atualizar o vruntime?" | Mudar a chave de um nó dentro da árvore quebraria a ordem. O CFS real também tira o processo que está rodando da árvore. |
| "Por que duas árvores no alocador?" | Best-fit precisa da ordem por tamanho; fusão precisa da ordem por endereço. Com uma árvore só, uma das duas vira O(n). |
| "Usaram alguma biblioteca?" | Nenhuma de árvore. Graphviz só desenha a partir de um texto `.dot` que nós geramos; JUnit só nos testes. |
| "A k-D se rebalanceia?" | Não. Rotações misturariam as dimensões; a solução é reconstruir pela mediana. |
| "Linux ainda usa CFS?" | A transição para EEVDF iniciou no Linux 6.6; nessa versão a RB é ordenada por vruntime e aumentada com min_deadline. |

## Checklist do dia

- [ ] Gerar tudo antes (`exec:java -Dexec.args="tudo"`) e deixar as imagens nos slides. **Não depender só da demo ao vivo.**
- [ ] Notebook com JDK, Maven e Graphviz testados; `chcp 65001` no Windows.
- [ ] Conferir no elixir.bootlin.com os nomes de arquivos do kernel citados (tabela na seção 6 de `decisoes.md`).
- [ ] Ensaiar **duas vezes com cronômetro**; cada um treina a sua frase de passagem.
- [ ] Link do GitHub no último slide e na entrega do Classroom.
