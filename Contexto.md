# Contexto Atual do Projeto

## Objetivo

Este documento descreve o estado atual da implementação da **Central de Comando de Elevador**, desenvolvida em Java para o projeto **PPS-20262**.

O projeto já possui execução por terminal, múltiplas solicitações, fila central única, movimentação por estados, notificações por Observer, proxy da central e seleção estratégica encapsulada na operação de priorização.

## Estrutura principal

### Pacotes

- `app`: ponto de entrada da aplicação, leitura das solicitações e execução da simulação.
- `apresentacao`: `Usuario`, `PainelComandos` e `PainelNotificador`.
- `dominio`: central, cabine, serviço, solicitações, regras e algoritmos.
- `estado`: estados concreto parado, subindo e descendo.
- `observador`: contrato e intermediário das notificações.

## Fluxo de execução atual

```text
Main
  -> coleta usuários e solicitações
  -> solicita o número de pavimentos
  -> cria CentralComandos com andar inicial
  -> instancia GaiolaElevador/CabineElevador
  -> registra observadores

Usuario
  -> PainelComandos
  -> CentralComandos
  -> fila central de RequisicaoElevador

CentralComandos
  -> OperacaoElevador
  -> MecanismoElevador
  -> MecanismoScan ou outra implementação

CentralComandos
  -> atenderRequisicaoElevador
  -> ServicoElevador
  -> CabineElevador/GaiolaElevador
  -> mudanças de andar, porta e estado
  -> notificação ao PainelNotificador via Observer
```

A `CentralComandos` é responsável pela comunicação com a operação e pela execução do atendimento. Ela não conhece implementações concretas de algoritmos.

A `Main` não decide prioridade nem calcula a movimentação. Ela apenas coleta dados, configura a central e dispara o processamento.

## Modelagem atual

### Usuário e solicitações

Cada usuário possui ID, nome e andar atual.

Uma solicitação contém:

- usuário;
- cabine associada;
- andar atual;
- andar desejado;
- direção;
- identificador único.

O sistema permite cadastrar vários usuários e vários destinos para o mesmo usuário antes do término das solicitações.

Os termos `fim` ou `parar` encerram a coleta.

## CentralComandos

A central:

- mantém a única fila pendente de `RequisicaoElevador`;
- instancia a cabine quando necessário;
- valida quantidade de pavimentos e andares;
- evita requisições fora da quantidade configurada;
- registra destinos internos e chamadas externas;
- delega o cálculo da ordem para `OperacaoElevador`;
- delega o deslocamento para `ServicoElevador`;
- remove cada requisição atendida da fila central;
- mantém histórico de interações;
- permite trocar o mecanismo por outra implementação de `MecanismoElevador`.

Os métodos FIFO legados e a fila duplicada do painel foram removidos.

### PainelComandos

O painel:

- recebe solicitações do usuário;
- cria `RequisicaoElevador`;
- registra a requisição na central;
- delega o processamento à central;
- expõe a fila central;
- não calcula o algoritmo de prioridade.

## Operação e mecanismos de prioridade

A arquitetura usa `MecanismoElevador` como interface Strategy.

A cadeia atual é:

```text
CentralComandos
  -> OperacaoElevador
  -> MecanismoElevador
  -> implementar mecanismo concreto
```

A classe `OperacaoElevador`:

- recebe a lista central de requisições;
- identifica andar atual e sentido;
- mantém o mecanismo ativo;
- permite trocar o mecanismo em tempo de execução;
- usa o método do mecanismo para calcular a sequência de atendimento.

A central não importa nem cria `MecanismoScan` diretamente.

### MecanismoScan

`MecanismoScan` é a implementação padrão do Elevator Algorithm.

O mecanismo mantém o sentido atual e atende as solicitações no caminho:

- subindo: atende os próximos andares superiores;
- quando não há mais destino acima: calcula-se a inversão para descida;
- descendo: atende os próximos andares inferiores;
- ao terminar no sentido descendente, permanece preparado para novas solicitações.

Exemplo a partir do andar 5 com destinos 8, 3, 1 e 7:

```text
5 -> 7 -> 8 -> 3 -> 1
```

Resultado validado:

- primeiro atende 7;
- depois atende 8;
- inverte para descida;
- atende 3;
- atende 1.

Implementações futuras, como FCFS ou SSTF, podem criar novas classes sem alterar `CentralComandos`.

### MecanismoSubidaPrimeiro

A classe existe como mecanismo anterior ou alternativo. Ela não deve ser tratada como fonte única de prioridade. O mecanismo ativo padrão atualmente é `MecanismoScan`.

## Singleton

`RegrasElevador` continua sendo Singleton e concentra validações comuns:

- quantidade de pavimentos maior que zero;
- andar não negativo;
- andar dentro do limite configurado;
- regras de porta;
- regra de abertura ao chegar;
- regra de fechamento ao iniciar subida ou descida;
- porte aberto enquanto parado.

A quantidade de pavimentos é parametrizável e não mais fixa em 15.

## Gaiola, cabina e serviço

`GaiolaElevador` é abstrata e `CabineElevador` é sua implementação concreta.

A gaiola mantém:

- andar atual;
- quantidade configurada de pavimentos;
- porta;
- estado atual;
- estados parado, subindo e descendo;
- observadores.

`ServicoElevador` representa o serviço real usado pela central/proxy.

No deslocamento:

- porta fechada ao iniciar;
- andar atualizado progressivamente;
- estado subindo ou descendo durante o percurso;
- porta aberta ao chegar;
- estado parado ao concluir.

## State

O padrão State está aplicado aos estados da gaiola:

- `ElevadorParado`;
- `ElevadorSubindo`;
- `ElevadorDescendo`.

A gaiola delega o estado atual e notifica o painel quando andar, estado ou porta são alterados.

## Observer

Fluxo observado:

```text
GaiolaElevador
  -> notifica ObservadorPainel
  -> encaminha para PainelNotificador
  -> monta a mensagem de percurso
```

O painel exibe:

- usuário em atendimento;
- andar intermediário;
- porta fechada ou aberta;
- estado subindo, descendo ou parado;
- chegada ao destino.

A `Main` não imprime cada passagem de andar. Essas mensagens são geradas pelas notificações observadas.

## Proxy e demais padrões

Padrões presentes:

- Singleton: `RegrasElevador`.
- State: estados da gaiola.
- Observer: gaiola, intermediário e painel notificador.
- Proxy: central e painel protegem o acesso ao serviço real.
- Strategy: mecanismo de priorização substituível.

Padrões ainda não adotados:

- falta adicionar o requisito extra definido pela equipe;
- falta escolher e documentar um padrão adicional para esse requisito;
- não há CSV automatizado ainda.

## Cobertura do PPS até o momento

### Implementado

- elevador único com quantidade de pavimentos configurável;
- pavimento térreo considerado 0;
- cabina com escolhas diretas de destino;
- chamadas externas por andar;
- usuários e múltiplas solicitações;
- fila central única;
- porta fechada ao iniciar o movimento;
- porta aberta ao chegar;
- estado parado ao finalizar;
- andar progressivo ou regressivo;
- painel notificador por Observer;
- SCAN como mecanismo padrão substituível;
- desacoplamento da central em relação às classes concretas de mecanismo;
- validações de andares inválidos;
- mensagem para usuário que solicitou andar fora da quantidade existente;
- cenário interativo no terminal.

### Parcial ou pendente

- percurso SCAN completo até o extremo físico antes da inversão precisa ser integrado ao mecanismo, se a equipe quiser representar o exemplo formal do PPS;
- seleção do algoritmo por menu/configuração ainda pode ser exposta na interface;
- FCFS e SSTF ainda não possuem implementações concretas completas;
- cenário por CSV ainda não foi implementado;
- o requisito funcional número 16 ainda não foi escolhido;
- diagrama de classes ainda não foi fechado;
- README ainda não foi finalizado;
- testes automatizados ainda não foram estruturados.

## Execução atual

O usuário informa:

1. ID e nome;
2. andar atual;
3. um ou mais destinos;
4. opção de outro usuário;
5. `fim` ou `parar` para encerrar;
6. quantidade de pavimentos.

Depois:

1. solicitações inválidas são identificadas;
2. solicitações válidas entram na fila central;
3. `CentralComandos` delega a ordem para `OperacaoElevador`;
4. `MecanismoScan` calcula a prioridade;
5. a central atende cada requisição;
6. `ServicoElevador` altera andar, estado e porta;
7. `PainelNotificador` exibe o percurso observado;
8. todas as solicitações válidas são removidas da fila;
9. o elevador termina parado com porta aberta.

## Restrições permanentes

- usuário não acessa diretamente central ou gaiola;
- toda requisição passa por painel e central;
- toda validação usa `RegrasElevador`;
- existe uma única fila central;
- central não conhece classes concretas de algoritmo;
- porta não fica aberta durante deslocamento;
- ao chegar ao destino, porta abre e estado fica parado;
- métodos de domínio não usam `System.out.println` como saída principal;
- fila e histórico são protegidos por encapsulamento.
