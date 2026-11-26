# Árvore k-D (k-dimensional tree): explicação e exemplo

> A lauda pede para a k-D **apenas explicação detalhada com demonstração de exemplo**, sem implementação. Este documento é o material dessa parte.

## 1. O que é

Uma **árvore k-D** é uma árvore binária de busca para **pontos com k coordenadas** (k dimensões). A diferença para a BST comum é **qual coordenada é comparada em cada nível**:

| Nível | Dimensão comparada (k = 4) |
|---|---|
| 0 (raiz) | dimensão 0 |
| 1 | dimensão 1 |
| 2 | dimensão 2 |
| 3 | dimensão 3 |
| 4 | volta para a dimensão 0 (ciclo: `nível mod k`) |

Regra de cada nó: quem tem a coordenada da dimensão atual **menor** que a do nó vai para a **esquerda**; quem tem **maior ou igual** vai para a **direita**. Cada nó corta o espaço por um **hiperplano** perpendicular a um eixo.

**Elementos repetidos:** empate (`==`) na dimensão do nó vai para a **direita**. Um ponto idêntico em todas as coordenadas é **rejeitado**, a mesma política da rubro-negra e da 2-3-4.

## 2. Contexto honesto: firewall e classificação de pacotes

**Até onde pesquisamos, o kernel Linux não usa árvore k-D no código principal (mainline).** Firewalls reais resolvem a classificação de pacotes com outras estruturas:

- **nftables** (Linux) usa conjuntos (*sets*) implementados com **hash**, **rubro-negra** (para intervalos) e **pipapo** (para intervalos em vários campos ao mesmo tempo). Conferir em `net/netfilter/nft_set_*.c` no elixir.bootlin.com.
- Na literatura acadêmica aparecem **árvores de decisão que cortam o espaço multidimensional**, como **HiCuts** e **HyperCuts**. Elas são "primas" da k-D: também dividem o espaço de (IP origem, IP destino, porta, protocolo) em regiões.

Por isso, na apresentação dizemos: *"usamos o firewall como cenário didático, porque um pacote é naturalmente um ponto em 4 dimensões"*. Dois usos fazem sentido:

1. **Consulta por faixa (range query):** em um log de pacotes, "quais pacotes casam com a regra R?" (a regra é uma caixa em 4D).
2. **Vizinho mais próximo:** "este pacote suspeito é mais parecido com qual pacote conhecido?" (ideia usada em detecção de anomalias).

## 3. Os dados do exemplo

Cada pacote é um ponto `(origem, destino, porta, protocolo)`. Para a conta caber no slide:

- **origem** e **destino**: último octeto de `192.168.1.x` (0 a 255);
- **porta**: porta de destino;
- **protocolo**: 6 = TCP, 17 = UDP.

| Pacote | origem | destino | porta | proto | Significado |
|---|---|---|---|---|---|
| A | 10 | 200 | 80 | 6 | HTTP |
| B | 45 | 200 | 443 | 6 | HTTPS |
| C | 12 | 50 | 53 | 17 | DNS |
| D | 90 | 120 | 22 | 6 | SSH |
| E | 60 | 200 | 53 | 17 | DNS |
| F | 30 | 120 | 8080 | 6 | HTTP alternativo |
| G | 75 | 50 | 123 | 17 | NTP |

## 4. Construção balanceada (pela mediana)

Algoritmo: no nível `d`, ordene os pontos pela dimensão `d mod k`, escolha a **mediana** como nó e repita recursivamente com a metade esquerda e a direita. Com a mediana, a árvore sai balanceada (altura ≈ log₂ n). Com empates na dimensão de corte, a regra estrita esquerda < e direita ≥ pode impedir metades iguais; nesse caso a garantia de altura depende da distribuição ou de uma política consistente de desempate. Os sete pontos deste exemplo não têm empates nas dimensões usadas para dividir grupos. Custo: O(n log² n) ordenando a cada nível, ou O(n log n) com seleção da mediana em tempo linear.

**Nível 0, dimensão `origem`:** ordenando por origem fica A(10), C(12), F(30), **B(45)**, E(60), G(75), D(90). A mediana é **B**.
- Esquerda: {A, C, F}. Direita: {E, G, D}.

**Nível 1, dimensão `destino`:**
- {A, C, F} por destino fica C(50), **F(120)**, A(200). A mediana é **F**: C vai para a esquerda e A para a direita.
- {E, G, D} por destino fica G(50), **D(120)**, E(200). A mediana é **D**: G vai para a esquerda e E para a direita.

**Nível 2, dimensão `porta`:** C, A, G, E viram folhas.

```
                    B (45,200,443,6)        [corta por ORIGEM = 45]
                  /                  \
     F (30,120,8080,6)            D (90,120,22,6)     [corta por DESTINO = 120]
       /          \                 /          \
 C (12,50,53,17)  A (10,200,80,6)  G (75,50,123,17)  E (60,200,53,17)   [cortariam por PORTA]
```

## 5. Busca exata

Buscar **E = (60, 200, 53, 17)**:

1. Em B, a dimensão é origem: 60 ≥ 45, então vai para a **direita**.
2. Em D, a dimensão é destino: 200 ≥ 120, então vai para a **direita**.
3. Em E, todas as coordenadas são iguais: **encontrado** com 3 comparações (log₂ 7 ≈ 2,8).

Custo: O(log n) em árvore balanceada.

## 6. Consulta por faixa (a "regra do firewall")

**Regra R:** *"TCP vindo de origem 0 a 40 para destino 100 a 255, qualquer porta"*. Isso é uma caixa em 4D:
`origem ∈ [0,40]`, `destino ∈ [100,255]`, `porta ∈ [0,65535]`, `proto ∈ [6,6]`.

Algoritmo: em cada nó, (a) teste se o ponto do nó está dentro da caixa; (b) desça para a esquerda **só se** o limite inferior da caixa na dimensão do nó for menor que o valor do nó; (c) desça para a direita **só se** o limite superior da caixa for maior ou igual ao valor do nó.

| Nó visitado | Dentro da caixa? | Para onde descer |
|---|---|---|
| B (origem 45) | não (45 > 40) | a caixa vai até 40 < 45: **só esquerda** (poda D, G, E) |
| F (destino 120) | **sim** | a caixa vai de 100 a 255 e contém 120: **os dois lados** |
| C | não (destino 50 fora de [100,255]) | folha |
| A | **sim** | folha |

**Resultado: {F, A}**, visitando 4 dos 7 nós. A subárvore inteira de D foi **podada** sem ser olhada.

**Limitação (vale mostrar):** uma regra cheia de curingas, como *"qualquer origem, qualquer destino, porta 53, UDP"*, não poda nada nos níveis de origem e destino. A k-D só ajuda quando a consulta restringe as dimensões que estão no topo da árvore. Esse é um dos motivos pelos quais classificadores reais usam outras estruturas.

## 7. Vizinho mais próximo (nearest neighbor)

Para a conta caber no slide, usamos **só 2 dimensões, (origem, destino)**. A árvore tem o mesmo formato da seção 4, com corte por origem e depois por destino. Em 4D o algoritmo é idêntico, mas as dimensões numéricas precisam de escala adequada (senão a porta, que vai até 65535, domina a distância). Protocolo é categórico e requer uma métrica apropriada; o número 17 não é intrinsecamente mais distante de 6.

**Consulta Q = (50, 190).** Usamos a distância ao quadrado, d² = Δorigem² + Δdestino².

| Passo | Nó | d²(Q, nó) | Melhor até agora | Decisão |
|---|---|---|---|---|
| 1 | B (45,200) | — | — | Desce: 50 ≥ 45, vai para a direita |
| 2 | D (90,120) | — | — | Desce: 190 ≥ 120, vai para a direita |
| 3 | E (60,200) | 10² + 10² = **200** | E (200) | É folha; começa a voltar |
| 4 | D (90,120) | 40² + 70² = 6500 | E (200) | Plano de D: (190 − 120)² = 4900 > 200, então **poda G** |
| 5 | B (45,200) | 5² + 10² = **125** | **B (125)** | Plano de B: (50 − 45)² = 25 < 125, então **precisa visitar a esquerda** |
| 6 | F (30,120) | 20² + 70² = 5300 | B (125) | Lado próximo: 190 ≥ 120, vai para A |
| 7 | A (10,200) | 40² + 10² = 1700 | B (125) | — |
| 8 | volta a F | — | B (125) | Plano de F: (190 − 120)² = 4900 > 125, então **poda C** |

**Resposta: B = (45, 200)**, a √125 ≈ 11,2. Foram visitados 5 nós (B, D, E, F, A) e podados 2 (G, C).

**A ideia-chave para a banca:** a poda acontece quando a distância de Q até o **plano de corte** já é maior que a melhor distância encontrada. Nesse caso, nada do outro lado pode ser mais próximo. Caso médio O(log n); pior caso O(n), principalmente em dimensões altas.

## 8. Remoção

1. Ache o nó `x` a remover (ele corta pela dimensão `d`).
2. Se `x` tem **subárvore direita**: ache nela o ponto com **menor coordenada `d`** (isso exige olhar os dois lados nos níveis que não cortam por `d`). Copie esse ponto para `x` e remova-o recursivamente da subárvore direita.
3. Se `x` só tem **subárvore esquerda**: ache nela o ponto com **menor** coordenada `d`, copie para `x`, remova-o recursivamente e **mova a subárvore esquerda para a direita** (para manter a regra "≥ vai à direita").
4. Se `x` é folha: basta retirá-lo.

**Exemplo:** remover **B** (raiz, corta por origem). Ache o menor `origem` na subárvore direita {D(90), G(75), E(60)}: é **E (60)**. E sobe para a raiz e é removido de lá; como é folha, sai direto. A nova raiz corta por origem = 60. Conferindo: à esquerda, F(30), C(12) e A(10) são todos < 60; à direita, D(90) e G(75) são ≥ 60. ✔

## 9. Balanceamento: por que a k-D é diferente

| | Rubro-negra | 2-3-4 | k-D |
|---|---|---|---|
| Como se balanceia | Rotações e recoloração a cada inserção ou remoção | Split e fusão/empréstimo | **Não se rebalanceia sozinha.** Fica balanceada se construída pela mediana |
| Rotação é possível? | Sim, preserva a ordem | Não se aplica | **Não**: cada nível corta por uma dimensão diferente, e rotacionar mistura essas dimensões |
| Depois de muitas inserções ou remoções | Continua O(log n) | Continua O(log n) | Pode degenerar; a solução clássica é **reconstruir** a árvore periodicamente |

Existem variantes dinâmicas (por exemplo, árvores k-D baseadas em reconstrução parcial, ou a **K-D-B tree**, que mistura k-D com B-tree), mas elas fogem do escopo do trabalho.

## 10. Resumo para o slide

- Uma árvore binária que alterna a dimensão comparada a cada nível.
- Construída pela mediana, fica balanceada: busca O(log n).
- A consulta por faixa e o vizinho mais próximo **podam** regiões inteiras do espaço.
- Não tem rotações; para rebalancear, reconstrói.
- No SO real, a classificação de pacotes usa hash, rubro-negra e pipapo (nftables). A k-D aqui é um **modelo didático**.
