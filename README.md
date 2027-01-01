# Brasfoot Enhanced

Mod para o Brasfoot 22-23, no Windows, com patrocínios, negociação de jogadores e visual novo.

![Tela principal, com o clube à esquerda e o elenco à direita](docs/imagens/tela-principal.png)

## O que muda no jogo

- **Patrocínios:** três marcas fazem propostas ao seu clube. O contrato vale por uma ou duas temporadas, e o dinheiro entra no caixa a cada uma.
- **Negociação de jogadores:** para comprar, você acerta o valor com o clube e depois o salário e o prazo com o jogador. Para vender, pode pedir mais do que ofereceram. Cada etapa tem até quatro rodadas. Se a conversa fracassar, só dá para tentar de novo depois de 14 dias no calendário do jogo.
- **Visual novo:** o menu inicial, a tela principal, os patrocínios e as negociações foram redesenhados. Muitas das outras telas ganharam botões e tabelas no mesmo estilo.
- **Trocas de tela rápidas:** voltar de uma partida podia travar o jogo por 2 segundos. Agora é quase instantâneo.

| Patrocínios | Negociação | Menu inicial |
| --- | --- | --- |
| ![Tela de patrocínio com as propostas das marcas](docs/imagens/patrocinio.png) | ![Tela de negociação com valor, salário e duração do contrato](docs/imagens/negociacao.png) | ![Menu inicial com Novo jogo, Jogo salvo e Editor](docs/imagens/menu.png) |

## Como jogar

1. Instale o Java 9 ou mais novo, por exemplo pelo [Adoptium](https://adoptium.net/). O mod foi testado com o Java 19.
2. No alto desta página, clique em **Code** e em **Download ZIP**. Extraia a pasta inteira.
3. Abra o `Brasfoot Enhanced.exe`.

Ao começar um jogo novo, deixe marcada a opção "Usar grupos da Copa do Mundo de 2026". Sem ela, o botão "Iniciar Jogo" não responde.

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

O Brasfoot foi criado por Emmanuel Santos, com todos os direitos reservados. Este é um projeto de fã, sem ligação com o [site oficial](https://www.brasfoot.com/).
