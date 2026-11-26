# Rubro-Negra ↔ 2-3-4: a mesma árvore vista de dois jeitos

> Todo o passo a passo abaixo foi **gerado pelo programa** (`mvn -q exec:java -Dexec.args="equivalencia"`) e conferido automaticamente pelo teste `EquivalenciaTest`. As imagens correspondentes ficam em `saida/equivalencia/`.

## 1. A regra de tradução

Agrupe cada nó **PRETO** com os filhos **VERMELHOS** que ele tiver. Cada grupo é **um nó da 2-3-4**:

| Rubro-negra | 2-3-4 |
|---|---|
| Preto sem filhos vermelhos | **nó-2** `[b]` |
| Preto + 1 filho vermelho | **nó-3** `[a\|b]` ou `[b\|c]` |
| Preto + 2 filhos vermelhos | **nó-4** `[a\|b\|c]` |
| "Não há dois vermelhos seguidos" | um nó nunca passa de 3 chaves |
| Mesma **altura preta** em todo caminho | **todas as folhas no mesmo nível** |

| Operação na rubro-negra | Operação equivalente na 2-3-4 |
|---|---|
| Inserção, **caso 1** (tio vermelho → recolorir) | **Split** de um nó-4: a chave do meio sobe |
| Inserção, **casos 2 e 3** (tio preto → rotações) | Um nó-3 recebe uma chave e vira nó-4 (a rotação só escolhe quem fica preto: a chave do meio) |
| Raiz pintada de preto depois de um caso 1 | Split da raiz: **a altura cresce** |
| Remoção, **caso 2** (irmão e sobrinhos pretos → recolorir) | **Fusão** (merge) |
| Remoção, **caso 4** (rotação no pai) | **Empréstimo** (rotação de chave pelo pai) |
| Remoção, **caso 1** (irmão vermelho) | Nenhuma mudança na 2-3-4: só troca a "inclinação" de um nó-3 |

> **Por que a rubro-negra existe, se a 2-3-4 já resolve?** Porque a rubro-negra usa **nós binários de tamanho fixo** (1 chave, 2 filhos, 1 bit de cor). A 2-3-4 precisa de nós com vetores de até 3 chaves e 4 filhos e de lógica para mexer neles. O kernel prefere a rubro-negra: o nó (`struct rb_node`) cabe dentro da estrutura do processo, do timer etc., sem alocação extra.

## 2. Passo a passo: inserindo 10, 20, 30, 15, 25, 5, 1, 40, 50

Notação da rubro-negra deitada: `[P]` = preto, `(V)` = vermelho; o filho direito aparece em cima.

### Inserir 10
```
RB:   [P] 10                  2-3-4:  [10]
```
Primeira chave: entra vermelha e a raiz é pintada de preto.

### Inserir 20
```
RB:   ┌── (V) 20              2-3-4:  [10|20]      (nó-3)
      [P] 10
```
O pai é preto: nada a corrigir.

### Inserir 30: casos 2/3 da rubro-negra = nó-3 vira nó-4
```
RB:   ┌── (V) 30              2-3-4:  [10|20|30]   (nó-4)
      [P] 20
      └── (V) 10
```
30 e 20 ficariam vermelhos seguidos, e o tio é preto (NIL). É o **caso 3** (linha reta): recolorir e **rotacionar à esquerda em 10**. Na 2-3-4, só a chave entrou no nó.

### Inserir 15: caso 1 = SPLIT, e a altura cresce
```
RB:   ┌── [P] 30              2-3-4:        [20]
      [P] 20                              /      \
      │  ┌── (V) 15                   [10|15]    [30]
      └── [P] 10
```
O tio (30) é vermelho: **caso 1, recolorir** (10 e 30 ficam pretos, 20 fica vermelho; como 20 é a raiz, volta a preto).
Na 2-3-4: o nó-4 `[10|20|30]` **sofre split**, **20 sobe** (vira a nova raiz) e 15 entra em `[10]`.

### Inserir 25
```
2-3-4:        [20]
            /      \
        [10|15]   [25|30]
```
O pai (30) é preto: sem correção.

### Inserir 5
```
2-3-4:        [20]
            /      \
      [5|10|15]   [25|30]
```
O pai (10) é preto: sem correção. `[5|10|15]` virou um nó-4 (preto 10 com dois filhos vermelhos).

### Inserir 1: caso 1 = SPLIT sem aumentar a altura
```
RB:   ┌── [P] 30              2-3-4:        [10|20]
      │  └── (V) 25                       /    |    \
      [P] 20                          [1|5]  [15]  [25|30]
      │  ┌── [P] 15
      └── (V) 10
         └── [P] 5
            └── (V) 1
```
O tio de 1 (15) é vermelho: **caso 1**. Agora 10 fica vermelho, ou seja, **10 "sobe" e se junta à raiz**, que vira `[10|20]`.
Na 2-3-4: split de `[5|10|15]`, 10 sobe para o pai e 1 entra em `[5]`.

### Inserir 40
```
2-3-4:        [10|20]
            /    |    \
        [1|5]  [15]  [25|30|40]
```

### Inserir 50: mais um split
```
RB:         ┌── (V) 50        2-3-4:         [10|20|30]
         ┌── [P] 40                      /    |    |    \
      ┌── (V) 30                     [1|5]  [15] [25] [40|50]
      │  └── [P] 25
      [P] 20
      │  ┌── [P] 15
      └── (V) 10
         └── [P] 5
            └── (V) 1
```
Split de `[25|30|40]`: 30 sobe e a raiz vira o nó-4 `[10|20|30]`. Na rubro-negra, a raiz 20 tem **dois filhos vermelhos** (10 e 30), que é exatamente o nó-4.

## 3. O que o programa comprova

- `EquivalenciaTest.exemploFixo`: a sequência acima, conferida **depois de cada inserção**.
- `EquivalenciaTest.aleatorio`: **1.000 sequências aleatórias**, em que a leitura 2-3-4 da rubro-negra é igual, nó a nó, à árvore 2-3-4 real.
- `EquivalenciaTest.exclusoesMantemForma234`: depois de remoções, a leitura 2-3-4 da rubro-negra continua sendo uma 2-3-4 válida (folhas no mesmo nível, 1 a 3 chaves por nó).

**Observação honesta:** a igualdade **exata** vale para **inserções**, porque a nossa 2-3-4 faz o split na subida (bottom-up), igual à rubro-negra. Na **remoção**, as duas implementações fazem escolhas diferentes (a rubro-negra usa o sucessor; a 2-3-4 corrige os nós na descida, no estilo do livro do Cormen). As duas continuam válidas, mas o formato final pode diferir.
