# Como o mod funciona por dentro

Para quem vai mexer no código. O código-fonte do Brasfoot não está aqui: a montagem abre o executável, liga o jogo ao mod e grava uma cópia nova.

## Pastas

| Pasta | O que tem |
| --- | --- |
| `tools/src` | O mod, que entra no jogo como pacote `mods` |
| `tools/patch` | `PatchTransfers`, que altera as classes do jogo para chamar o mod |
| `tools/tests` | Os testes, que usam as classes reais do jogo |
| `tools/legacy` | Correções únicas de setembro de 2026, já aplicadas. Ficam como registro |

## Montar e testar

É preciso o JDK 19 em `C:\Program Files\Java\jdk-19`. Na pasta do projeto:

```powershell
powershell -ExecutionPolicy Bypass -File tools/build.ps1
```

O executável novo e as imagens de conferência ficam em `tools/build`. O jogo instalado não é alterado: só troque o `Brasfoot Enhanced.exe` se todos os testes passarem. Montar de novo sobre um executável já montado não duplica nada.

Os nomes abaixo (`a.iA`, `best.F`...) são os do jogo, que vem com o código embaralhado. Foram confirmados por inspeção do bytecode.

## Quando alguma coisa trava

O jogo anota em `erros.log`, na pasta dele, todo erro que não trata. Um botão que não responde quase sempre deixa uma linha ali. Se o arquivo não existe, o jogo não deu erro: alguma condição dele impediu o passo seguinte.

## Começar e abrir carreiras

`CareerStart.java` corrige três botões que não saíam do lugar. Os defeitos já vinham nesta versão do Brasfoot:

- `c.a.c(String, boolean)` ("Carregar"): só abria a carreira se `best.n.db()` fosse nulo, ou seja, se a janela principal nunca tivesse sido criada. Depois de "Novo jogo" e "Voltar ao início" ela existe, escondida, e nada acontecia. A condição saiu, e `mainWindow` só cria a janela quando ela falta.
- `f.q.ya()` ("Iniciar Jogo"): sem os grupos reais de 2026, a Copa da 1ª temporada era sorteada entre os classificados das eliminatórias, que ainda não existem. `firstWorldCup` completa a lista com as três sedes e as vagas de cada continente, pelo sorteio do próprio jogo (`best.Z.a`).
- `f.L.a(...)` ("Iniciar" do torneio amistoso): `f.SuperWorldCupCalendarPatch` reserva todo ano os dias do torneio (tipo 15) para o Super Mundial (tipo 1500), que só acontece de quatro em quatro anos. `friendlyCup` devolve os dias vazios ao torneio. No ano do Super Mundial, usa dias livres (tipo 0).

`CareerStartTest.java` passa pelas telas reais do jogo, com os times reais, numa janela que nunca aparece.

## Transferências

O módulo está em `NegotiationRules.java` (regras), `TransferNegotiation.java` (ligação com o jogo e pausa de 14 dias) e `NegotiationScreens.java` (telas).

Entradas no jogo:

- `a.iA`: mercado; `FN` = Comprar, `MK` = Fazer oferta; `sG()` atualiza disponibilidade; `sA()` abre oferta, preservando verificação de registro `c.a.vL()`.
- `a.cz`: diálogo de oferta; `oL()` avalia valor e exige salário; o booleano `CZ` diferencia empréstimos.
- `a.jm`: ofertas recebidas; `Nw` é valor, `Nu` comprador, `uz` jogador, `Nx` empréstimo; `qX()` efetiva aceite; `Nv` sinaliza resultado ao chamador.
- `best.F.fg()` clube; `fk()` valor de mercado; `fl()` preço pedido; `ft()` à venda; `fi()` força; `fj()` salário; `ae(int)` atualiza salário.
- `best.F.fR()` dias restantes de contrato; `a(long, boolean)` define prazo em dias a partir da data do jogo quando boolean=true.
- `best.F.a(best.ah,int,boolean,boolean,boolean)` transfere, registra histórico e movimenta finanças dos clubes humanos; redefine contrato, portanto prazo/salário acordados precisam ser aplicados depois.
- `best.ah.getReputacao()` reputação; `kb()` caixa; `kc()` elenco; `jZ()` controle humano; `lk()` identificador.

Comportamento implementado:

- Mercado `a.iA`: Comprar quando à venda; Fazer Proposta nos demais casos. Mantém a verificação de registro para ofertas fora da lista.
- Fluxos `a.cz` e `a.jm`: negociação de compra e de ofertas recebidas; os caminhos de empréstimo existentes são preservados.
- Elenco de até 35 jogadores (`best.ah.lh()`, a regra do próprio jogo). Com o elenco cheio, a proposta fica desligada e a pausa de 14 dias não começa.
- Quatro rodadas por etapa. Cada lado possui alvo, limite e paciência: contrapropostas cedem progressivamente quando a outra parte melhora a oferta, mas propostas fracas, repetidas ou abusivas podem encerrar a conversa.
- Bloqueio de 14 dias pelo calendário da carreira, armazenado em `mods/negociacoes.properties` e isolado pelo nome estável do save.
- Método nativo efetiva mudança de elenco e histórico; caixa dos clubes da IA é ajustado uma vez, pois o método original só contabiliza os humanos.
- Satisfação é um modelo novo estimado por utilização na temporada, salário relativo, prazo contratual e lista de venda. Utilização usa partidas, não minutos. Potencial é estimado por idade e força. Reputação nativa de 1–5 é normalizada para 0–100.

Limitações explícitas desta versão:

- Rivalidade, classificação exata na temporada e qualificação continental ainda não estão conectadas ao contexto; divisão é usada como sinal de oportunidade esportiva.
- Negociação contratual do comprador IA usa uma oferta calculada e contrato de um ano; o usuário negocia salário/prazo quando ele é o comprador.
- O teste de integração usa classes reais do jogo com dados sintéticos, sem carregar uma carreira real. Validação manual numa carreira continua necessária.
- Bônus, cláusulas e empréstimos não foram ampliados nesta etapa.

Testes: rejeição/contraproposta/aceite, influência de salário e reputação, orçamento, limite de rodadas, transferência nativa, débito/crédito único, prazo e salário, bloqueio persistente por save e expiração após 14 dias.

## Patrocínio

O contrato usa `save:<nome do save>#club:<id>` em `mods/patrocinios.properties`. O texto da partida/rodada deixa de compor a identidade, e uma carreira nova não herda o contrato de outra. Nenhum campo é adicionado às classes serializadas do jogo, preservando saves antigos.

## Interface

O jogo inteiro usa uma janela só e um visual só. O Brasfoot continua criando as próprias telas, com os campos, tabelas e botões dele. Antes de aparecer, cada uma é remontada com um desenho novo. Como os componentes são os mesmos, com os mesmos dados e as mesmas ações, as regras do jogo não mudam.

O caminho de uma tela:

1. O jogo cria o painel (por exemplo `a.L`, o calendário), coloca num `JDialog` e chama `setVisible(true)`.
2. Essa chamada foi trocada pela montagem: vai para `Shell.setVisible`, e o `JDialog` nunca aparece.
3. `Screens` procura quem redesenha aquela classe e entrega o painel a esse método, junto com uma `View` vazia.
4. O método pega os componentes do painel (`Ui.field(tela, "campo")`), dá a cada um o seu papel (título, botão principal, tabela) e monta o novo desenho.
5. A `View` entra na janela principal, e quem chamou continua esperando ela fechar, como antes.
6. Até a tela nova ficar pronta, o `Painter` mantém na janela a última imagem completa.

| Arquivo | Papel |
| --- | --- |
| `Theme` | Cores, letras e tamanhos. Os pedidos de cor do jogo passam por aqui e viram a cor equivalente do tema, sempre legível. Usa a biblioteca FlatLaf |
| `Shell` | A janela única: abre, fecha e empilha as telas, e mostra perguntas e avisos |
| `Painter` | Segura a pintura durante a troca: a janela passa de uma tela completa para outra completa |
| `View` | Uma tela: página, cartão no meio ou janela inteira. Cuida do cabeçalho, do X, do Esc e do Enter |
| `Nav` | Barra do alto, abas de cada seção e teclas de atalho |
| `Screens` | A lista de quem redesenha cada tela |
| `Ui` e `Flex` | As peças (cartão, botão, campo, abas, estado vazio) e o sistema de linhas e colunas |
| `Tables` | O desenho de todas as tabelas: colunas, títulos, largura, cabeçalho |
| `Game` | Escudo, bandeira, valores, e como jogadores, clubes e confrontos são apresentados |
| `Icons`, `Range`, `ColorPicker` | Ícones em linha, controle de duas pontas e seletor de cor |
| `MainDashboard` e os arquivos `*Screens` | As telas, por assunto |

Para redesenhar uma tela, registre a classe do painel no `register()` do arquivo do assunto: `Screens.add("a.L", AgendaScreens::calendar)`. Uma tela sem registro, ou que falhe ao ser montada, abre com o painel original dentro de um cartão do tema, e o motivo fica em `mods/interface-erros.log`.

Cuidados que valem para todas:

- O jogo ainda muda os componentes depois que a tela abre. Use o próprio componente, ou uma cópia que o acompanhe (`Ui.mirror`).
- Fechar passa sempre pelo botão ou método original, porque às vezes ele salva alguma coisa.
- Os desenhos de célula do jogo recebem o número original da coluna, mesmo com colunas escondidas ou trocadas de lugar.
- Na tabela do elenco (`b.Q`), toda célula traz o jogador inteiro (`best.F`), e não o valor da coluna. Quem desenha a célula escolhe o dado: a coluna Energia usa `fp()`, de 0 a 100.

Os ícones são do projeto Lucide, guardados em `tools/resources/icons.txt` como linhas. As fotos de `tools/resources/img` foram geradas por IA (Gemini) para o mod. As licenças ficam em `tools/resources/licencas`.

## Ligações com o jogo

`PatchTransfers` faz três tipos de troca nas classes do jogo:

- `ScreenRules`: todo pedido de cor, letra, borda, ícone ou janela passa pelo mod (`setBackground` vira `Theme.setBackground`, e assim por diante). A montagem para se o número de trocas mudar, sinal de que o jogo ou uma regra mudou.
- `Hooks`: chama um método do mod no começo (`begin`), no fim (`end`) ou no lugar (`replace`) de um método do jogo. A lista está em `tools/patch/hooks`, uma por linha: `a/eg qA()V end MainDashboard.refreshRoster`.
- As trocas de tela sem espera e as correções do começo de carreira, explicadas nesta página.

A tela antiga não pode aparecer nem por um instante. Por isso tudo é montado antes do primeiro desenho, nunca depois com um temporizador.

O mesmo vale para uma tela pela metade. Muita coisa só termina alguns eventos depois de a tela entrar na janela: textos que quebram em linhas, cartões que dependem da linha escolhida, o foco. O `Painter` ignora os pedidos de pintura desde a saída da tela anterior e pinta tudo de uma vez quando a fila de eventos esvazia, ou no máximo 0,4 segundo depois. Não há tempo fixo de espera. Quem precisa pintar na hora, como o salvamento automático, chama `Painter.now`. O `InterfaceTest` fotografa cada pintura e reprova a tela que ainda muda logo depois de aparecer, ou uma troca pelo menu que passe por outra tela.

## Trocas de tela sem espera

`GameSpeed.java` tira as esperas que o próprio Brasfoot coloca em cada troca de tela. O `PatchTransfers` só redireciona chamadas que já existiam, com os mesmos argumentos e o mesmo retorno. Regras do jogo e formato dos arquivos não mudam:

- `ImageIO.read` em `paintComponent` (`components.E`, `F`, `N`, `c`, `a.cD` e `a.dz`): o fundo de 1978x1166 era relido do disco a cada redesenho. `readImage` guarda a imagem até o arquivo mudar.
- `Clip.close()` em `a.dV.qb()`: fechar um som no trecho final trava com a thread que o toca até o limite de 2 s do Java. `closeClip` para o som na hora e libera o resto em segundo plano.
- `a.eg.ru()` chamado por `best.f.ap()` (salvamento automático): `autoSave` pinta a tela principal antes de salvar. O aviso "Salvando jogo..." continua bloqueando o jogo, mas só aparece se o salvamento passar de 600 ms. No salvamento manual ele aparece sempre.
- `JFrame.setVisible` em `best.S`: a janela principal espera a primeira tela e abre já pintada. Antes, a área de trabalho aparecia entre o menu inicial e a carreira.
- `ObjectInputStream` em `best.U` e `d.av`: os mais de 800 arquivos de times são lidos em blocos, e não de poucos em poucos bytes.
- `getResourceAsStream` nos construtores de `best.M`: dois textos eram reabertos para cada nome de jogador inventado.

Enquanto o menu inicial está aberto, `GameSpeed.warmUp` traz para a memória classes, imagens, ícones, letras e os leitores do save. As classes são só ligadas, nunca inicializadas, então nada do jogo roda antes da hora. A lista fica em `mods/warm-up.txt`, gerada pelo `PatchTransfers`.

`GameSpeedTest.java` verifica cada um desses pontos.
