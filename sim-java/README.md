# Fronteiras de Fogo — núcleo de simulação em Java

Motor headless da batalha do Fortim Atalaia. **Não é o jogo** — o jogo é o
HTML+Phaser na raiz deste repositório, e continua sendo. Este módulo existe
por duas razões declaradas:

1. **Medir o equilíbrio.** Em toda a história deste projeto, os números de
   balanceamento foram ajustados a partir de uma ou duas corridas no
   navegador, e **nenhuma batalha completa jamais foi rodada até o fim**.
   Um motor que roda sem desenhar permite o lote.
2. **Ser o núcleo do futuro porte para desktop.** É por isso que ele é
   escrito como núcleo de jogo — passo determinístico, nenhuma entrada ou
   saída no modelo — e não como script de análise.

## Rodar

```bash
cd sim-java
mvn test                                  # 23 testes, inclusive o espelhamento
mvn -q compile
java -Dstdout.encoding=UTF-8 -cp target/classes fronteiras.sim.Main linha
java -Dstdout.encoding=UTF-8 -cp target/classes fronteiras.sim.Main relogio
java -Dstdout.encoding=UTF-8 -cp target/classes fronteiras.sim.Main racao
```

Requer JDK 21. Nenhuma dependência de produção; JUnit 5 só em teste.

## Desenho

| classe | o que é |
| --- | --- |
| `Batalha` | o passo da simulação. Sem I/O: quem quer ver, lê o estado |
| `Despensa` | alimento, madeira, semente, ração e fome de **um** lado |
| `Unidade` | pessoa ou prédio. Prédio é unidade, como no jogo |
| `Tipo` | os atributos da planilha de personagens |
| `Receita` | o que cada prédio forma, e por quanto |
| `Constantes` | os números do jogo, num lugar só |
| `Config` | terreno, lado, dificuldade e **semente** |
| `Main` | o único lugar que imprime |

Três decisões que não são óbvias:

- **Passo de tempo fixo** (`Batalha.PASSO_MS`, 60 por segundo). O jogo em JS
  recebe o `delta` variável do navegador; aqui não, porque com passo
  variável a mesma semente dá batalhas diferentes em máquinas diferentes — e
  aí não há lote reproduzível hoje nem replay no desktop depois. Um renderer
  que rode a 60 ou a 144 quadros acumula o tempo e chama `passo()` o número
  inteiro de vezes que couber.
- **A semente é obrigatória** em `Config`. Resultado que não se repete não
  serve para comparar antes e depois de uma mudança.
- **Nada de I/O no núcleo.** É o que deixa a mesma classe servir ao runner
  de lote hoje e ao renderer amanhã.

## O guarda-corpo contra a segunda cópia dos números

Este motor **copia** os números do jogo, e cópia de número é a coisa que
mais apodrece num projeto: alguém mexe num lado, esquece o outro, e daí em
diante as medições descrevem um jogo que não existe.

`EspelhamentoTest` lê `cenas/06-batalha-atalaia.html` e compara valor por
valor: as 14 constantes escalares, os objetos `RESERVA` / `ALDEIA_INICIAL` /
`ALDEIA`, os cinco atributos de **todos** os 16 tipos de unidade, as
receitas de `FORMACAO` prédio por prédio e na ordem, as três fórmulas de
estoque inicial de `heranca()`, os efetivos e as três dificuldades.

Mexer num número no JS sem mexer aqui **quebra o build**. Verificado: com
`RACAO` alterada de 0,000024 para 0,000030 e o arqueiro de 65 para 70 de
alimento, o teste falhou apontando os dois, com o valor de cada lado.

O que ele **não** cobre, e é bom saber: a geometria do mapa, e o
comportamento (escolha de frente, caminho, combate, catequese, cura). Ele
garante que os **números** não divergem, não que os **modelos** concordam —
a segunda garantia é do harness que roda o próprio jogo.

## Estado: fatia 2 de N — a economia e a coleta

**Está de pé — fatia 1, a economia:** ração e fome nos dois lados,
despensas independentes, queima das fogueiras, formação de gente nos prédios
(pagamento na entrada, cancelamento com devolução, um de cada vez, porta que
gira), efetivo inicial com o fator de dificuldade aplicado só ao lado do
jogador, e o ritmo da dificuldade no passo de tempo.

**Está de pé — fatia 2, a coleta:** as frentes semeadas no mapa nos dois
lados, a viagem até a frente e a volta com a carga, a escolha de frente por
urgência contra a reserva, a frente que esgota (e quem estava nela procurando
outra), e o portão como condição de alcance — fechado, o fortim só chega às
duas roças de dentro da paliçada.

**Não está:** colisão e desvio de obstáculo, combate, paliçada como barreira
de tiro, névoa de guerra, ondas do assalto, catequese e cura. Enquanto isso
não existir, `desfecho()` diz **quem acabou**, não quem venceu — dizer
"vitória" seria inventar um resultado que este motor não calculou.

### Duas coisas medidas que a fatia atual já mostra

**A ração bate exatamente.** 51 bocas, 1,224 por segundo medido contra
1,224 previsto, erro de 3·10⁻¹³ — e 1,224/s é o mesmo número cronometrado no
Chromium, no jogo rodando.

**No fácil a fome chega mais cedo.** Sem ninguém colher, o paiol seca em
143,7 s no fácil, 163,4 s no médio e 189,4 s no difícil. O motivo é que o
fator de dificuldade multiplica os combatentes **do jogador**: no fácil são
+7 bocas, e mais bocas comem mais rápido. Ninguém havia notado essa
interação, e ela é real no jogo — o ajuste que dá vantagem em combate cobra
no relógio da despensa.

### E uma que NÃO era conclusão sobre o jogo — e a fatia 2 provou que não era

Na fatia 1, rodando sem ninguém colher, a aldeia acabava antes do fortim (a
coluna kaingang colapsava perto dos 199 s). Ela guarda 170 contra as 200 do
paiol, e a gente dela é mais frágil — 40 de vida no índio de mãos e 60 no
arqueiro, contra 60 do soldado e 100 do dragão. Ficou registrado por escrito
que aquilo era **artefato da fatia que faltava, não desequilíbrio**, porque
no jogo os coletores da aldeia procuram serviço sozinhos.

**A fatia 2 modelou a coleta, e a previsão se confirmou:** a aldeia passou a
se sustentar, e quem passa fome é o fortim do jogador, que espera ordem.
`BatalhaTest.assimetriaEhArtefato` continua no lugar, agora **invertido** —
fica assim de propósito, porque é a prova de que o aviso estava certo, e do
que um teste bem escrito faz quando o modelo cresce.
