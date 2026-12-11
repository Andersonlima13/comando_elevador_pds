# Central de Comando de Elevador

Simulação Java de um elevador único, configurável pela quantidade de pavimentos, com fila central de solicitações, priorização de paradas, estados de movimento e atualização observável do painel. A aplicação atual é executada no terminal.

## Objetivos

- Controlar um elevador que atende pavimentos de `0` até `n - 1`.
- Registrar múltiplas solicitações em uma única fila central.
- Priorizar paradas sem acoplar a central a um algoritmo concreto.
- Simular porta, andar atual e estado durante o deslocamento.
- Atualizar o painel quando ocorrer mudança de andar, porta ou estado.
- Permitir substituir o mecanismo de priorização sem alterar a central.

## Fluxo arquitetural

```text
Main / Usuário
   │ usa somente RequisitarElevador
   ▼
CentralComandos (Proxy)
   │ valida o acesso e encaminha solicitações
   ▼
ControladorCabine
   │ mantém a fila, controla a cabine e calcula prioridade
   ├──► OperacaoElevador ─► MecanismoElevador ─► MecanismoScan
   ▼ delega a execução ordenada
PainelComandos (serviço real da cabine)
   ▼ delega a movimentação simulada
ServicoElevador (executor interno)
   ▼
CabineElevador ─► GaiolaElevador
                     │ notifica alterações
                     ▼
          ObservadorPainel ─► PainelNotificador
```

`Main` representa o cenário de interação: coleta ID, nome, andar atual e destino; cria a central; injeta `PainelComandos` no controlador da cabine; e envia cada pedido pela interface `RequisitarElevador`. Ele não cria `RequisicaoElevador` nem registra itens diretamente na fila.

### Ciclo de uma solicitação

1. O usuário informa dados e destino no terminal.
2. O cliente chama `RequisitarElevador.requisitarElevador(nome, andar)`. A referência usada é a `CentralComandos`.
3. A central verifica se existe um controlador de cabine. Caso não exista, ele cria uma `CabineElevador` com os pavimentos configurados; caso exista, reutiliza a mesma instância.
4. O controlador cria, valida e adiciona a `RequisicaoElevador` à fila da cabine.
5. O controlador pede à `OperacaoElevador` a ordem de atendimento. A operação usa o mecanismo ativo, por padrão `MecanismoScan`.
6. Para cada solicitação ordenada, o controlador atualiza o contexto de atendimento e chama o serviço real, `PainelComandos`.
7. O painel usa `ServicoElevador` somente como executor interno para alterar a `GaiolaElevador`.
8. A gaiola fecha a porta, muda para subida ou descida e atualiza o andar progressivamente. Ao chegar, fica parada e abre a porta.
9. A gaiola publica um `EventoElevador` imutável; `ObservadorPainel` encaminha a mudança ao `PainelNotificador`, que exibe o percurso no terminal.

## Responsabilidades das classes

| Componente | Responsabilidade |
| --- | --- |
| `Main` | Compõe os objetos, coleta o cenário e atua como cliente da interface do proxy. |
| `Usuario` | Representa ID, nome e andar atual informado. |
| `RequisitarElevador` | Contrato de requisição, chamada e operação de portas; evita dependência do cliente em classes concretas. |
| `CentralComandos` | Proxy de entrada: valida o acesso e delega solicitações ao controlador da cabine. |
| `ControladorCabine` | Coordena uma cabine: mantém fila, prioridade, contexto de atendimento e execução. |
| `RequisicaoElevador` | Pedido imutável com identificador, usuário, origem, destino, direção e cabine associada. |
| `PainelComandos` | Serviço real atrás do proxy. Implementa `RequisitarElevador` e traduz a operação em movimentação do elevador. |
| `ServicoElevador` | Executor interno de movimento: abre/fecha porta, define subida/descida e atualiza andares. Não é o serviço exposto pelo proxy. |
| `GaiolaElevador` | Modelo abstrato: pavimentos, andar, porta, estado e observadores. Garante transições e publica mudanças. |
| `CabineElevador` | Implementação concreta da gaiola utilizada pelo sistema. |
| `RegrasElevador` | Regras compartilhadas de validação de pavimentos, andares e porta. |
| `OperacaoElevador` | Contexto de priorização; mantém o mecanismo ativo, cria estratégias por nome e calcula a ordem de pendências. |
| `MecanismoElevador` | Contrato dos algoritmos de priorização. |
| `MecanismoScan` | Estratégia padrão (SCAN): atende pedidos no sentido atual, vai ao extremo físico (`0` ou `n - 1`) antes de inverter quando há pendências no sentido oposto e para ao esvaziar a fila. |
| `MecanismoFcfs` | Estratégia FCFS: atende as requisições na ordem exata de chegada. |
| `MecanismoSstf` | Estratégia SSTF: atende sempre a requisição mais próxima do andar atual. |
| `MecanismoSubidaPrimeiro` | Estratégia alternativa (estilo LOOK): atende no sentido atual e inverte sem ir ao extremo físico. |
| `EstadoElevador`, `ElevadorParado`, `ElevadorSubindo`, `ElevadorDescendo` | Representam os estados possíveis da gaiola. |
| `EventoElevador` | Fotografia imutável do estado da cabine enviada aos observadores. |
| `ObservadorElevador` | Contrato de atualização por evento imutável da gaiola. |
| `ObservadorPainel` | Intermediário que evita repetição e encaminha mudanças aos inscritos. |
| `PainelNotificador` | Assinante concreto: mantém o estado exibido e imprime percurso e chegada. |

## Padrões de projeto e problemas resolvidos

### Proxy — `CentralComandos`

**Problema:** o cliente não deve acessar cabine, fila, algoritmo ou movimentação diretamente. A central também precisa verificar se já existe uma cabine antes de aceitar pedidos.

**Implementação:** `CentralComandos` implementa `RequisitarElevador`, a mesma interface usada pelo cliente. Ela recebe o pedido e o encaminha ao `ControladorCabine`, que cria a gaiola quando necessário, mantém a fila e delega o deslocamento ao `PainelComandos`.

**Desacoplamento:** o cliente depende apenas de `RequisitarElevador`, não de `PainelComandos`, `ServicoElevador` ou `GaiolaElevador`. O controle de acesso, fila e ciclo de vida fica centralizado em uma única classe.

### Strategy — `MecanismoElevador` e `OperacaoElevador`

**Problema:** a prioridade pode mudar entre SCAN, FCFS, SSTF ou outro algoritmo sem exigir alteração da central.

**Implementação:** `OperacaoElevador` recebe fila, posição e sentido; delega a escolha de cada próxima solicitação a `MecanismoElevador`. `MecanismoScan` é o padrão e pode ser trocado em tempo de execução por `CentralComandos.configurarMecanismoElevador(...)` ou por configuração via `elevador.algoritmo` em `elevador.properties` (`SCAN`, `FCFS`, `SSTF`, `SUBIDA_PRIMEIRO`), resolvido por `OperacaoElevador.criarMecanismo(...)`.

**Desacoplamento:** a central conhece a abstração, não a implementação. Um algoritmo novo só precisa implementar a interface, preservando o fluxo de registro e execução.

### Observer — gaiola e painel notificador

**Problema:** o movimento deve atualizar a apresentação sem a gaiola conhecer terminal, interface gráfica ou telemetria.

**Implementação:** `GaiolaElevador` mantém observadores `ObservadorElevador` e publica um `EventoElevador` imutável ao mudar andar, porta ou estado. `ObservadorPainel` filtra mudanças repetidas e encaminha os eventos para `PainelNotificador`.

**Desacoplamento:** a gaiola publica estado, mas não sabe quem o exibirá. Uma nova saída pode ser adicionada como observador sem modificar a lógica do elevador.

### State — `EstadoElevador`

**Problema:** as regras mudam conforme o elevador está parado, subindo ou descendo; espalhar condicionais de estado tornaria a evolução difícil.

**Implementação:** `GaiolaElevador` mantém instâncias de `ElevadorParado`, `ElevadorSubindo` e `ElevadorDescendo`, alternando seu estado durante o movimento. `ServicoElevador` solicita as transições adequadas e a gaiola impede abertura de porta em deslocamento.

**Desacoplamento:** o modelo de estado fica separado da fila e da apresentação. Regras específicas de cada estado podem evoluir nas classes que implementam `EstadoElevador`.

### Singleton — `RegrasElevador`

**Problema:** limites de pavimentos, andares e regras de porta precisam ser consistentes em todo o domínio.

**Implementação:** `RegrasElevador.getInstance()` fornece a única instância usada pela central, gaiola e executor de movimento.

**Desacoplamento:** evita duplicar validações. Uma alteração de regra possui fonte única, reduzindo divergências entre registro e movimentação.

## Decisões técnicas

| Decisão | Por que foi tomada e qual desacoplamento produz |
| --- | --- |
| Fila única por `ControladorCabine` | Evita filas concorrentes em painel e gaiola. Cada cabine possui uma fonte de verdade para suas pendências. |
| Instanciação lazy pelo controlador | O cliente não controla ciclo de vida nem configuração do elevador; a central apenas delega à cabine correspondente. |
| `PainelComandos` injetado como serviço real | O controlador delega a execução ao painel, sem que o Proxy conheça detalhes de movimentação. |
| `ServicoElevador` como executor interno | A central não conhece porta, laços de deslocamento ou atualização de andar; o painel mantém a fronteira do serviço real. |
| Cliente depende de `RequisitarElevador` | Torna possível substituir proxy ou serviço sem alterar a entrada da aplicação. |
| Estratégia fora da central | Elimina condicionais por algoritmo na central e permite evolução independente do escalonamento. |
| Observer entre gaiola e apresentação | Evita lógica de apresentação no domínio e permite vários consumidores do estado. |
| Cópias da fila e histórico | `getRequisicoes()` e `getHistoricoInteracoes()` não expõem coleções internas para alteração externa. |

## Regras implementadas

- O térreo é o andar `0`.
- A quantidade de pavimentos é definida na criação da central e não muda para a gaiola criada.
- Andares fora do intervalo configurado são rejeitados.
- A porta fecha antes de subir ou descer e abre ao chegar.
- Após atender uma solicitação, o elevador fica parado com porta aberta.
- O andar é atualizado passo a passo, gerando notificações intermediárias.
- A fila é esvaziada à medida que cada pedido é atendido.

## Estrutura de pacotes

```text
src/main/java/br/com/elevador/
├── app/           # ponto de entrada
├── apresentacao/  # usuário, painel de comandos e painel notificador
├── dominio/       # proxy, fila, cabine, regras, serviço e estratégias
├── estado/        # contrato e estados do elevador
└── observador/    # contrato e intermediário de observação
```

## Como executar

Requer JDK no `PATH`. No PowerShell, na raiz do projeto:

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
java -cp out br.com.elevador.app.Main
```

O programa permite escolher entre entrada manual pelo terminal (`1`) ou leitura automática do `Solicitacoes.csv` (`2`), usando as configurações de `elevador.properties` (como `elevador.pavimentos` e `elevador.algoritmo`). Na entrada manual, use `fim` ou `parar` para encerrar a coleta.

## Limitações e próximos passos

- Os estados concretos já representam os estados possíveis; regras específicas adicionais podem ser deslocadas gradualmente para seus métodos.
- Ainda podem ser adicionados testes automatizados em suíte dedicada (ex.: JUnit), seleção interativa de algoritmo no menu e interface gráfica.
