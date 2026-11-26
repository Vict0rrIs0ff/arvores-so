# Árvores balanceadas em um simulador de Sistema Operacional

Trabalho de Estruturas de Dados: **Árvores Binárias, Rubro-Negra, 2-3-4 e k-D aplicadas a problemas de Sistemas Operacionais**.

**Equipe:** Victor de Pinho Sampaio · Icaro Sousa Santos · Luan Ramiro

| Árvore | Problema de SO | O que foi feito |
|---|---|---|
| **Rubro-Negra** | Escalonador de processos estilo **CFS**: o próximo a rodar é o nó mais à esquerda, com chave `(vruntime, pid)` | Implementação completa: inserção, exclusão, busca e validação de invariantes |
| **2-3-4** | **Alocador de memória**: best-fit e fusão de blocos livres adjacentes | Implementação completa: inserção com split, exclusão com fusão/empréstimo, busca, teto/piso |
| **k-D** | **Firewall / classificação de pacotes** (origem, destino, porta, protocolo) | Explicação detalhada com exemplo numérico: [`docs/kd-tree.md`](docs/kd-tree.md) |

> **Nenhuma biblioteca de árvore foi usada.** As árvores são nós encadeados escritos à mão (`rbtree/No.java`, `tree234/No234.java`). Detalhes em [`docs/decisoes.md`](docs/decisoes.md).

---

## 1. Requisitos

- **JDK 17 ou superior** (`java -version`)
- **Maven 3.8+** (`mvn -version`). Opcional: veja a seção 4 para rodar só com `javac`.
- **Graphviz** (opcional, para gerar as imagens PNG): comando `dot`
  - Windows: `winget install graphviz` (depois reabra o terminal)
  - Ubuntu/Debian: `sudo apt install graphviz`
  - macOS: `brew install graphviz`

Sem o Graphviz, o programa gera só os arquivos `.dot`, que podem ser colados em https://dreampuf.github.io/GraphvizOnline para ver o desenho.

## 2. Como executar

```bash
# compilar e rodar todos os testes (JUnit 5)
mvn test

# demonstrações (os arquivos gráficos vão para a pasta saida/)
mvn -q compile exec:java -Dexec.args="escalonador"   # rubro-negra no escalonador
mvn -q compile exec:java -Dexec.args="alocador"      # 2-3-4 no alocador de memória
mvn -q compile exec:java -Dexec.args="equivalencia"  # rubro-negra x 2-3-4, passo a passo
mvn -q compile exec:java -Dexec.args="tudo"          # os três acima
mvn -q compile exec:java -Dexec.args="interativo"    # console para a banca testar ao vivo
```

**Modo interativo** (aplica cada comando nas duas árvores ao mesmo tempo):

```
i 10 20 30   insere         r 20   remove       b 15   busca
a 25         insere 25 números aleatórios       v      mostra       s   sair
```

A cada comando, ele imprime as duas árvores no terminal e atualiza `saida/interativo/atual_rb.png` e `atual_234.png`.

> **Acentos estranhos no terminal do Windows?** Rode `chcp 65001` antes do programa.

## 3. O que cada demonstração gera

| Pasta | Conteúdo |
|---|---|
| `saida/escalonador/1_insercoes/` | Uma imagem **por passo** (inserção, cada recoloração, cada rotação) dos 25 processos |
| `saida/escalonador/2_fila_inicial.png` | Fila de prontos com 25 nós (e uma versão com as folhas NIL) |
| `saida/escalonador/3_ticks/` | A árvore depois de cada fatia de CPU (remove o mais à esquerda e reinsere) |
| `saida/escalonador/4_remocoes/` | "kill" de processos: exclusão com os casos de rebalanceamento |
| `saida/alocador/` | As duas 2-3-4 (por tamanho e por endereço) com 23 blocos livres, passo a passo do best-fit, splits, fusões e empréstimos |
| `saida/equivalencia/` | Para cada inserção: (a) rubro-negra, (b) rubro-negra agrupada como 2-3-4, (c) 2-3-4 real |

## 4. Rodar sem Maven (só com o JDK)

```bash
# Linux/macOS
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
java -cp out app.Main tudo
```

```powershell
# Windows PowerShell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src/main/java -Filter *.java).FullName
java -cp out app.Main tudo
```

(Os testes JUnit exigem o Maven, que baixa o JUnit automaticamente.)

## 5. Estrutura do projeto

```
src/main/java/
  rbtree/        No.java, ArvoreRubroNegra.java         rubro-negra (CLRS, sentinela NIL)
  tree234/       No234.java, Arvore234.java             2-3-4 (split na subida, correção na descida)
  sim/           Processo.java, Escalonador.java        escalonador estilo CFS
                 Bloco.java, AlocadorMemoria.java       best-fit + fusão com 2 árvores 2-3-4
  equivalencia/  RubroNegraPara234.java                 lê uma rubro-negra como 2-3-4
  viz/           ExportadorDot.java, GravadorPassos.java, ImpressoraTexto.java
  app/           Main.java                              demonstrações e modo interativo
src/test/java/   32 testes JUnit 5 (invariantes, oráculo, escalonador, alocador, equivalência)
docs/
  kd-tree.md               explicação da k-D com exemplo numérico no firewall
  equivalencia-rb-234.md   tradução rubro-negra <-> 2-3-4, passo a passo
  decisoes.md              repetidos, estruturas auxiliares, fatos do kernel a conferir
  roteiro-apresentacao.md  divisão das falas nos 12 minutos
```

## 6. Requisitos da lauda: onde estão atendidos

| Requisito | Onde |
|---|---|
| Nós encadeados, sem biblioteca de árvore | `rbtree/No.java` (esq/dir/pai), `tree234/No234.java` |
| Inserção + balanceamento | `ArvoreRubroNegra.inserir` / `corrigirInsercao`; `Arvore234.inserir` / `encaixar` (split) |
| Exclusão + balanceamento | `ArvoreRubroNegra.remover` / `corrigirRemocao`; `Arvore234.remover` / `fundir` / `emprestar*` |
| Busca | `buscar` nas duas árvores (mais `teto`, `piso`, `sucessor`, `antecessor` na 2-3-4) |
| Mínimo de 21 nós | Escalonador com 25 nós reais; testes com 21+. A 2-3-4 tem 23 chaves na demo (não necessariamente 23 nós). |
| Método para repetidos declarado | Javadoc das classes e [`docs/decisoes.md`](docs/decisoes.md) |
| Plotagem dos procedimentos | Graphviz (`.dot` → `.png`), um arquivo por passo |
| k-D explicada com exemplo | [`docs/kd-tree.md`](docs/kd-tree.md) |
| Diferenças entre os balanceamentos | [`docs/equivalencia-rb-234.md`](docs/equivalencia-rb-234.md) e a seção 9 da k-D |

## 7. Testes

`mvn test` roda 32 testes, entre eles:

- **Invariantes** da rubro-negra (raiz preta, sem vermelho seguido de vermelho, altura preta igual, ordem, ponteiros de pai) e da 2-3-4 (1 a 3 chaves por nó, folhas no mesmo nível, ordem) em cenários sequenciais e periodicamente nos testes aleatórios.
- **20.000 operações aleatórias** comparadas com um oráculo simples (lista ordenada, **não** `TreeMap`).
- Escalonador: o próximo é sempre o de menor vruntime; justiça entre processos de mesmo nice; nice menor ganha mais CPU.
- Alocador: best-fit escolhe o menor bloco que cabe; fusão com os vizinhos; detecção de *double free*; fragmentação externa.
- **Equivalência**: em 1.000 sequências aleatórias, a rubro-negra agrupada (preto + vermelhos) é idêntica, nó a nó, à 2-3-4.

## Política de repetidos

As árvores rejeitam chaves idênticas. No escalonador, a ordem é `(vruntime, pid)`; no alocador, `(tamanho, endereço)` para best-fit e `endereço` para fusão. Na k-D, empates na dimensão de corte vão à direita e pontos idênticos são rejeitados.

## Estado da validação

A compilação Java 17 e os testes com executor alternativo foram verificados. Execute `mvn test` para validar com JUnit 5 oficial; Maven não estava disponível no ambiente de revisão.


## Imagens e evidências

As imagens PNG e arquivos DOT de referência estão em [`docs/demonstracoes/`](docs/demonstracoes/). A pasta `saida/` é gerada durante a execução e não é versionada. Consulte [`evidencias/VALIDACAO.md`](evidencias/VALIDACAO.md) para as limitações dos testes executados.
