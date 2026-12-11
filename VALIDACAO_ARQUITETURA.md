# Validação da Arquitetura e dos Padrões de Projeto — Sistema de Elevador

## 1. Finalidade deste documento

Este documento confronta a arquitetura representada em `diagrama.png` com o problema descrito em `2024.1-projeto-elevador.pdf`. O objetivo é verificar se os quatro padrões selecionados — **Singleton, State, Observer e Proxy** — respondem aos objetivos estabelecidos e demonstrar como o fluxo principal resolve os requisitos funcionais.

## 2. Síntese da solução proposta

A arquitetura separa responsabilidades em três grandes níveis:

1. **Interface de interação:** `Usuario`, `PainelComandos` e `CentralComandos`.
2. **Núcleo do domínio:** `RegrasElevador`, `GaiolaElevador` e os estados concreto `Elevador parado`, `Elevador subindo` e `Elevador descendo`.
3. **Comunicação entre componentes:** interface `ObservadorElevador` e observadores concretos, como `painel notificador`.

O `Singleton` concentra/representa as regras da central. O `State` altera o comportamento da gaiola conforme o estado atual. O `Observer` mantém o painel sincronizado com mudanças da gaiola. O `Proxy` impede que o usuário acesse diretamente a central e faz a interação passar pelo painel.

## 3. Objetivos do problema e relação com a arquitetura

| Objetivo/requisito | Padrão ou componente | Como é atendido | Situação |
|---|---|---|---|
| Permitir ao usuário escolher pavimentos dentro da gaiola | Proxy + `PainelComandos` | O usuário solicita destinos por meio do painel; o painel chama a central sem expor diretamente o objeto central | **Atendido na arquitetura** |
| Não permitir cancelamento de pavimento já acionado | `CentralComandos`/`RegrasElevador` | Uma solicitação aceita deve ser armazenada sem operação de remoção ou cancelamento por parte do usuário | **Atendido como regra a implementar** |
| Permitir múltiplos destinos internos | `CentralComandos.requisitarElevador()` e fila | Cada chamada de destino é incluída no conjunto ou fila de solicitações | **Atendido na estrutura** |
| Disponibilizar abrir e fechar portas | Painel + central + estados | Abrir/fechar deve produzir ações da central sobre a gaiola; a execução automática deve prevalecer durante deslocamentos | **Parcial; operações externas precisam de preservação das regras** |
| Instanciar parado no térreo | `Elevador parado` + inicialização da `GaiolaElevador` | Instância recebe a quantidade de pavimentos e inicia a gaiola no estado parado, porta aberta e andar 0 | **Atendido desde que a inicialização seja garantida** |
| Permanecer parado aguardando solicitações | State | O estado `Elevador parado` não inicia movimento e mantém a porta aberta até uma nova requisição válida | **Atendido** |
| Subir ou descer conforme destino e solicitação vigente | State | `Elevador subindo` e `Elevador descendo` executam algoritmos próprios de movimento; o contexto delega o comportamento a `subir()`, `descer()` e `estadoAtual()` | **Atendido** |
| Fechar porta ao iniciar subida ou descida | Estado concreto + central | Na transição para subir ou descer, o estado chama a regra de fechamento antes da mudança de posição | **Atendido na regra de transição** |
| Informar deslocamento, andar atual e fila | Observer + `painel notificador` | A gaiola notifica observadores após mudar estado ou posição; o painel transforma o evento em status, andar e fila | **Atendido** |
| Abrir porta ao chegar ao destino | State + regras da central | Ao detectar o andar solicitado no estado ativo, a gaiola executa a parada, atualiza estado para parado e abre a porta | **Atendido na regra de chegada** |
| Permitir chamadas externas de subir/descer | `RequisitarElevador` com `chamarElevador()` | Usuários de um pavimento usam o painel para chamar o elevador; a central registra o pavimento e a direção | **Atendido na estrutura**, desde que direção seja registrada |
| Priorizar pavimentos acima durante subida | Singleton/`RegrasElevador` + estado subindo | A central seleciona o próximo destino considerando direção atual e retorna chamadas internas/acima antes da mudança de direção | **Atendido se implementado pelo escalonamento da fila** |
| Priorizar pavimentos abaixo durante descida | Singleton/`RegrasElevador` + estado descendo | A central seleciona os destinos abaixo antes de aceitar uma nova direção oposta | **Atendido se implementado pelo escalonamento da fila** |
| Ficar parado no último pavimento atendido | State + central | Após tratar todas as solicitações, o contexto transita para `Elevador parado` no andar atual | **Atendido** |

## 4. Contribuição dos padrões aos problemas objetivos

### 4.1. Singleton — regras centrais

O `Singleton` é usado para centralizar o acesso às principais regras em `RegrasElevador` e, implicitamente, à central de controle. Ele resolve o problema da inconsistência entre decisões espalhadas em várias classes ao fornecer um ponto único para:

- validar andares;
- verificar limites do percurso;
- aceitar ou rejeitar chamadas;
- ordenar ou selecionar a próxima solicitação;
- controlar a porta;
- decidir a mudança de direção;
- evitar que existam diferentes interpretadores das regras do sistema.

Essa centralização é coerente para o exercício por existir um único elevador e uma única central de controle.

**Limitação importante:** Singleton não resolve sozinho sincronização, concorrência, fila ou transições. Ele apenas garante uma instância central. As regras devem ser implementadas de modo puro, determinístico e independente de estados específicos. Se o Singleton acumular lógica da fila, da gaiola e da interface ao mesmo tempo, viola a separação de responsabilidades e cria uma classe excessivamente grande.

### 4.2. State — estados da gaiola

O padrão `State` representa adequadamente a máquina de estados do domínio:

- **Parado:** porta aberta e aguardando solicitação.
- **Subindo:** porta fechada e posição crescendo progressivamente.
- **Descendo:** porta fechada e posição diminuindo regressivamente.

A solução evita condicionais centralizadas do tipo “se subindo... senão se descendo... senão”. A gaiola mantém `estadoAtual`; cada estado concreto implementa seu próprio comportamento. Isso resolve o problema de estados contraditórios: por exemplo, a porta não deve ficar aberta enquanto ocorre deslocamento.

A transição ocorre em momentos explícitos:

1. parada -> subir ou descer após existência de destino;
2. subir/descer -> parado ao atender todas as requisições ou ao chegar a um destino que encerre o percurso;
3. parado -> parado ao continuar aguardando, sem alterar estado.

**Limitação:** a figura não explicita todas as transições e parâmetros dos métodos. A transição para novos estados precisa ser determinada pelo estado corrente e pelas regras da central, não apenas por chamadas diretas da interface.

### 4.3. Observer — painel atualizado

A gaiola atua como **observável** e o painel atua como **observador**. Sempre que houver uma mudança relevante — estado, andar ou fila — a gaiola publica uma notificação. O painel é atualizado sem que a central precise conhecer detalhes de interface gráficos específicos.

Isso resolve diretamente o requisito de o painel exibir em tempo real:

- status atual;
- andar atual;
- fila de solicitações ainda pendentes.

O padrão também evita que o objeto principal consulte manualmente todos os observadores em cada operação. A definição de quais eventos serão enviados é essencial: posição alterada, estado alterado e fila alterada são eventos mínimos.

**Limitação:** a notificação deve conter dados suficientes ou o observador deve consultar um método seguro da gaiola. A interface desenhada usa `adicionar()`, `remover()` e `atualizarPainel()`, mas não define claramente como o painel recebe o novo estado. Isso precisa ser definido na implementação.

### 4.4. Proxy — proteção da interação

O `Proxy` é representado pela relação entre `Usuario -> PainelComandos -> CentralComandos` e pela classe `CentralComandos` visível apenas como representação intermediária. O usuário não chama o elevador ou a central diretamente.

Ele resolve dois problemas:

1. **Encapsulamento:** apresenta uma interface simples e específica ao usuário.
2. **Controle de entrada:** permite validar a solicitação antes da central mudar o estado interno.

Na prática, o painel recebe o andar ou o pedido de abrir/fechar porta e delega uma operação da central. Assim, a central permanece responsável pelas regras e não pela entrada humana.

**Limitação:** no diagrama, o painel parece também receber diretamente `RequisitarElevador` e `escadaExterna`, o que pode gerar duas versões do mesmo proxy. Para uma implementação clara, o painel pode ser o proxy de todas as operações de usuário e delegar ao mesmo objeto central do sistema.

## 5. Fluxo de funcionamento validado

### 5.1. Inicialização

1. O programa cria a `GaiolaElevador` com o número de pavimentos.
2. A `GaiolaElevador` inicia no térreo, estado parado e porta aberta.
3. Inicializa-se o `Singleton RegrasElevador`.
4. A central instancia ou registra o painel observador.
5. Nenhuma solicitação é considerada pendente.

Resultado: atende às considerações do PDF sobre estado inicial e informação da quantidade de pavimentos.

### 5.2. Requisição interna

1. O usuário pressiona um andar no painel da gaiola.
2. `PainelComandos` delega a operação a `CentralComandos` por meio do proxy.
3. A central consulta `RegrasElevador` para validar o pavimento e verificar repetição/cancelamento.
4. Se válida, a solicitação entra na fila ou conjunto de requisições.
5. A central informa à gaiola que existe uma nova solicitação.
6. Se a gaiola estava parada e não estava no andar solicitado, ela transita para subida ou descida.
7. A gaiola notifica o painel, que remove ou mantém informações conforme as solicitações pendentes.

O painel não permite cancelamento porque não existe uma operação pública de remoção por solicitação interna.

### 5.3. Movimento em subida

1. O contexto delega a operação ao estado `Elevador subindo`.
2. A porta é fechada antes do início do movimento.
3. A posição avança pavimento por pavimento.
4. Em cada andar, o estado informa à central se existe chamada ou destino correspondente.
5. Todos os destinos e chamadas acima são atendidos antes de uma mudança para descida.
6. A central atualiza a fila após cada atendimento.
7. O painel recebe o novo andar, o status “subindo” e a fila restante.

Isso atende ao requisito de dar prioridade aos pavimentos superiores durante a subida.

### 5.4. Chegada ao pavimento

1. Quando a gaiola alcança o próximo destino, ela para naquele pavimento.
2. A solicitação é removida da fila de pendências.
3. A porta é aberta automaticamente.
4. A gaiola muda para `Elevador parado`.
5. A gaiola notifica todos os observadores.
6. O painel atualiza o status para parado e mostra o andar atual e a fila restante.

Se houver outra solicitação no sentido atual, o elevador continua sem ficar parado. Caso contrário, permanece parado até uma nova requisição.

### 5.5. Movimento em descida

1. O estado descendo fecha a porta ao iniciar o movimento, quando necessário.
2. A posição diminui pavimento por pavimento.
3. Chamadas e destinos abaixo recebem prioridade.
4. Ao chegar a um andar requerido, o elevador para, abre a porta e atualiza o painel.
5. Quando não há mais solicitações ou nenhuma solicitação pode ser atendida no sentido atual, passa para parado.

### 5.6. Chamadas externas

1. Um usuário em outro pavimento solicita subir ou descer por meio de uma interface externa.
2. O painel/proxy registra o andar e a direção na central.
3. `RegrasElevador` verifica se a chamada é válida para o sistema e a incorpora à fila.
4. A central decide se atende imediatamente ou após solicitações de sentido prioritário.
5. O evento é comunicado à gaiola e ao painel.

A direção deve ser mantida como parte da solicitação externa; caso contrário, a chamada externa não pode ser usada corretamente para decidir prioridade.

## 6. Problemas parcialmente resolvidos ou não resolvidos pelo diagrama

### 6.1. Implementação da fila

A arquitetura indica o uso de fila, mas não mostra se ela é uma fila comum, conjunto ou estrutura com ordenação por sentido. O requisito diz que a ordem da fila não precisa ser obedecida e que o sentido atual deve ser prioritário. Portanto, a implementação precisa usar uma seleção dinâmica, não um `FIFO` simples.

Uma solução coerente é manter solicitações por andar e, ao avançar um pavimento, selecionar o próximo destino prioritário com base no estado atual.

### 6.2. Destino repetido

“Mais de um pavimento pode ser acionado”, mas não define se solicitar o mesmo andar duas vezes gera uma segunda ordem. Como não há cancelamento, o ideal é armazenar requisições únicas por andar ou manter uma contagem realista de ocorrências.

### 6.3. Limites de pavimento

A gaiola recebe o total de pavimentos. O diagrama não apresenta explicitamente validação quando o usuário informa um andar inválido. Essa validação deve estar em `RegrasElevador` e deve impedir números negativos ou superiores ao último pavimento.

### 6.4. Automações da porta

A abertura e fechamento automático aparecem como requisitos, mas o diagrama não apresenta claramente temporizações ou eventos de porta fechada/aberta. A central pode decidir essas ações, mas o estado deve garantir que movimento nunca ocorre com porta aberta.

### 6.5. Concorrrência e bloqueios

O diagrama não mostra concorrência entre solicitações internas e externas. Em uma simulação única, as chamadas podem ser processadas sequencialmente. Em uma aplicação real, seria necessário sincronizar a fila e as notificações.

### 6.6. Padrões distintos em uma arquitetura coerente

Observer, State e Proxy resolvem problemas diferentes e são complementares. Singleton resolve apenas a existência única da central/regras. Ele não substitui State, fila ou regras de prioridade. Usar um Singleton para toda a aplicação tenderia a acoplamento excessivo e dificultaria testes.

## 7. Validação contra os requisitos não-funcionais

- **Mínimo de três padrões:** o projeto supera o mínimo com quatro padrões explícitos.
- **Diagrama de classes:** existe `diagrama.png`, embora a implementação final deva completar assinaturas e relações conforme o código.
- **Programa principal:** ainda é necessário existir uma simulação que demonstre inicialização, requisições internas, chamadas externas, movimento e atualização do painel.
- **Visualização do funcionamento:** o programa principal deve imprimir ou apresentar painel após cada evento relevante.

A proposta é válida academicamente e o problema é resolvido em nível de arquitetura, mas a execução depende da implementação correta das regras e das transições ausentes no diagrama.

## 8. Grau de resolução por requisito

| Requisito | Resolução pela arquitetura | Evidência no fluxo |
|---|---|---|
| Painel interno e destinos | Resolvido | Usuário → painel → central → fila → gaiola |
| Múltiplas requisições | Resolvido estruturalmente | Fila/conjunto na central |
| Porta automática | Parcialmente especificado | Transições fecham na saída e abrem na chegada |
| Estado inicial | Resolvido | Gaiola no térreo, parada e porta aberta |
| Subida/descida | Resolvido | Estados concretos e delegação pelo contexto |
| Status no painel | Resolvido | Observer notifica mudanças da gaiola |
| Chamadas externas | Resolvido estruturalmente | Chamadas contêm pavimento e direção |
| Prioridade por sentido | Resolvido parcialmente | Requer algoritmo de seleção da próxima requisição |
| Parada final | Resolvido | Transição para estado parado após fila vazia |

## 9. Conclusão crítica

A arquitetura proposta é adequada ao problema porque relaciona cada responsabilidade a um padrão apropriado:

- `Proxy` controla a entrada do usuário;
- `Singleton` oferece uma origem única das regras da central;
- `State` modela os comportamentos distintos da gaiola;
- `Observer` mantém o painel atualizado sem acoplamento direto a uma interface gráfica.

Juntos, esses padrões resolvem a separação entre interface, domínio e estado, que é o principal objetivo do projeto OO. Porém, o diagrama demonstra uma **arquitetura candidata**, não uma prova automática de correção. Três pontos determinam o sucesso da implementação: a implementação da fila por sentido, a validação dos limites e solicitações válidas, e a garantia de que toda mudança relevante gere uma notificação ao painel.

A solução pode ser considerada completa somente depois que a simulação principal demonstrar, passo a passo, inicialização no térreo, fila interna, chamadas externas, mudança de estado, fechamento e abertura da porta, atendimento por prioridade e parada final.
