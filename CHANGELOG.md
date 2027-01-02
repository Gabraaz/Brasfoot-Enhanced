# Histórico de mudanças

## 2.0.1 (02/01/2027)

**Corrigido**
- Ao trocar de aba pelo menu do alto, a tela do Elenco piscava entre uma aba e outra.
- Algumas telas apareciam pela metade e se ajeitavam em seguida, como a partida, o Patrocínio e o ranking de técnicos. Agora toda tela já aparece pronta.

## 2.0.0 (02/01/2027)

O jogo inteiro foi redesenhado e agora tem um visual só. As telas antigas do Brasfoot não aparecem mais.

**Novo**
- **Uma janela só:** tudo abre dentro da janela principal, com um menu no alto. Esc fecha a tela em que você está.
- **Menu inicial:** "Continuar" abre direto a sua última carreira.
- **Calendário:** mostra o mês inteiro, com o adversário e o resultado em cada dia. Clique num dia para ver o jogo, a súmula ou marcar um amistoso.
- **Amistosos:** escolha a data e veja na hora quem aceita, quem recusa e quanto cada time cobra.
- **Procura:** a lista muda enquanto você digita ou mexe nos filtros.
- **Escalação:** arraste os jogadores no campo para trocar. Enter começa a partida.
- **Partida:** placar grande, lances, números e energia na mesma tela. Dá para pausar, e a velocidade muda pelos botões ou pelas teclas F1 a F6.
- **Tabelas:** jogos de cada rodada ao lado da classificação e chaves do mata-mata.
- **Resultados e fim de temporada:** classificação e destaques da rodada, e um resumo do seu ano.
- **Seleção:** convocação com filtros, arrastar e soltar e "Desfazer".
- **Editor de times:** a busca encontra times e jogadores enquanto você digita.

**Corrigido**
- Textos que não dava para ler, como os nomes pretos no fundo preto da Procura.
- O Editor trocava, sem avisar, a idade de quem tinha uma idade fora do comum.
- No Editor, transferir o último jogador de um time parava no meio, antes de gravar.
- As opções de cor do placar e de mandante em negrito voltaram a funcionar.
- Com 30 a 34 jogadores no elenco, toda compra era recusada. O limite agora é 35, como no resto do jogo.

## 1.2.2 (01/01/2027)

**Corrigido**
- "Carregar" não fazia nada para quem tinha aberto "Novo jogo" e voltado ao menu. Agora o jogo salvo sempre abre.
- "Iniciar Jogo" não respondia com a opção "Usar grupos da Copa do Mundo de 2026" desmarcada. Agora o jogo sorteia as 48 seleções da Copa.
- "Iniciar" não respondia no torneio amistoso de começo de temporada, mesmo com todos os times escolhidos. O torneio voltou a funcionar.

## 1.2.1 (01/01/2027)

**Corrigido**
- A coluna Energia mostrava 0% para todo o elenco. Agora mostra a energia real de cada jogador: verde a partir de 80%, amarelo a partir de 50% e vermelho abaixo disso.
- Quem baixava o jogo pelo GitHub não conseguia salvar: o jogo parecia salvar, mas nada era gravado.

**Projeto**
- O jogo passou a se chamar `Brasfoot Enhanced.exe`. Antes era `bf 26-27 - patrocinio.exe`.
- Página de apresentação, este histórico e pastas separadas para código, testes e documentação.
- Patrocínios e registros de quem joga não vão mais para o GitHub.

## 1.2.0 (31/12/2026)

**Melhorado**
- Trocas de tela quase instantâneas. Voltar de uma partida podia travar o jogo por 2 segundos.
- Carregar um jogo salvo leva cerca de metade do tempo. Abrir "Novo jogo" e o Editor, cerca de um terço.
- O aviso "Salvando jogo..." do salvamento automático só aparece quando ele demora.

**Corrigido**
- A tela antiga do Brasfoot piscava antes da nova.
- A área de trabalho aparecia por um instante ao carregar um jogo.

## 1.1.0 (18/09/2026)

**Novo**
- Visual escuro no menu inicial, nos patrocínios e nas negociações.
- Tela principal redesenhada, que aproveita todo o tamanho do monitor.

**Corrigido**
- Fundos claros apareciam no meio das telas escuras.

## 1.0.0 (12/09/2026)

**Novo**
- Patrocínios com propostas de três marcas.
- Negociação de compra e venda em rodadas, com salário e prazo de contrato.

**Corrigido**
- Era possível assinar outro patrocínio com um contrato ainda valendo.
- Uma carreira nova herdava o patrocínio de outra.
