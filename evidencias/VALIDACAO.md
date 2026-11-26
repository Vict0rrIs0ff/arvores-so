# Validação da versão final — 26/11/2026

- JDK 21.0.12.1, compilação com `javac --release 17`.
- 32/32 métodos de teste passaram usando executor alternativo e asserções compatíveis, **não JUnit oficial**.
- `app.Main tudo` e modo interativo executados; 157 PNG e 157 DOT no conjunto das duas execuções.
- Graphviz 2.42.4.
- Maven ausente e acesso ao Maven Central indisponível por falha de DNS. Executar `mvn clean test` no computador da equipe antes da entrega.
- Nenhum import de TreeMap, TreeSet, PriorityQueue ou ConcurrentSkipListMap encontrado.
- GitHub e apresentação final não verificados.

## Alterações
- Validação de período, granularidade, tempo total e faixa de memória (incluindo overflow).
- Rejeição de processo já finalizado; atualização de minVruntime após kill.
- Plugin de compilação Maven explicitamente configurado para Java 17.
- Correções do README, roteiro e documentação k-D e de fatos do kernel.
- Cinco testes de regressão adicionais em relação aos 27 originais.

## Entrega
Publicar os fontes e a documentação no GitHub. A pasta de imagens é gerada pelo programa e está ignorada no Git; use o ZIP separado de imagens na montagem da apresentação. Ensaiar o roteiro de 11min30s. Não apresentar o executor alternativo como JUnit oficial.
