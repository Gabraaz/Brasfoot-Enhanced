# Brasfoot Enhanced

Mod para o Brasfoot 22-23, no Windows, com visual novo no jogo inteiro, patrocínios e negociação de jogadores.

![Tela principal, com o clube à esquerda e o elenco à direita](docs/imagens/tela-principal.png)

## O que muda no jogo

- **Visual novo no jogo inteiro:** todas as telas foram refeitas com as mesmas cores, letras e botões. Tudo abre numa janela só, e as telas antigas do Brasfoot não aparecem mais.
- **Partida:** placar, lances, números e energia na mesma tela. Dá para pausar e mudar a velocidade durante o jogo.
- **Escalação:** arraste os jogadores no campo para trocar.
- **Calendário e amistosos:** o mês inteiro com seus jogos e resultados. Para marcar um amistoso, escolha a data e veja na hora quem aceita e quanto cobra.
- **Patrocínios:** três marcas fazem propostas ao seu clube. O contrato vale por uma ou duas temporadas, e o dinheiro entra no caixa a cada uma.
- **Negociação de jogadores:** para comprar, você acerta o valor com o clube e depois o salário e o prazo com o jogador. Para vender, pode pedir mais do que ofereceram. Cada etapa tem até quatro rodadas. Se a conversa fracassar, só dá para tentar de novo depois de 14 dias no calendário do jogo.
- **Trocas de tela rápidas:** voltar de uma partida podia travar o jogo por 2 segundos. Agora é quase instantâneo.

| Partida | Escalação | Calendário |
| --- | --- | --- |
| ![Partida com placar, lances, números e os outros jogos da rodada](docs/imagens/partida.png) | ![Escalação com o campo, o banco e a tática](docs/imagens/escalacao.png) | ![Calendário do mês com adversários e resultados](docs/imagens/calendario.png) |

| Amistosos | Procura | Tabelas |
| --- | --- | --- |
| ![Amistosos com os times que aceitam, os que recusam e o preço](docs/imagens/amistosos.png) | ![Procura de jogadores com filtros ao lado da lista](docs/imagens/procura.png) | ![Classificação do campeonato ao lado dos jogos da rodada](docs/imagens/tabelas.png) |

| Patrocínios | Negociação | Menu inicial |
| --- | --- | --- |
| ![Propostas de patrocínio de três marcas](docs/imagens/patrocinio.jpg) | ![Negociação com valor, salário e duração do contrato](docs/imagens/negociacao.png) | ![Menu inicial com Continuar, Novo jogo, Jogos salvos e Editor](docs/imagens/menu.jpg) |

## Como jogar

1. Instale o Java 9 ou mais novo, por exemplo pelo [Adoptium](https://adoptium.net/). O mod foi testado com o Java 19.
2. No alto desta página, clique em **Code** e em **Download ZIP**. Extraia a pasta inteira.
3. Abra o `Brasfoot Enhanced.exe`.

Para trocar de versão sem perder nada, copie para a pasta nova:

- `sav`, com seus jogos salvos;
- `mods`, com seus patrocínios e negociações;
- `options.bcf`, com suas opções.

## O que tem em cada pasta

| Pasta | Conteúdo |
| --- | --- |
| `teams` e `selecoes` | Clubes e seleções, com escudos e camisas |
| `conf_ligas_nacionais` e `conf_estadual` | Times de cada liga e de cada estadual |
| `trofeus`, `img` e `sons` | Troféus, imagens de fundo e sons |
| `sav` | Seus jogos salvos |
| `docs` | Documentação e imagens desta página |
| `tools` | Código do mod, testes e montagem |

## Mais informações

- [O que mudou em cada versão](CHANGELOG.md)
- [Como o mod funciona por dentro](docs/como-funciona.md), para quem programa

Os ícones são do [Lucide](https://lucide.dev/) e a base do visual é a biblioteca [FlatLaf](https://www.formdev.com/flatlaf/). As fotos de estádio e vestiário foram geradas por IA para o mod. As licenças estão em `tools/resources/licencas`.

O Brasfoot foi criado por Emmanuel Santos, com todos os direitos reservados. Este é um projeto de fã, sem ligação com o [site oficial](https://www.brasfoot.com/).
