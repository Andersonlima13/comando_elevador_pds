# Skills.md — Guia Arquitetural Obrigatório

## Fonte normativa

Este documento consolida as regras arquiteturais que não podem ser violadas durante o desenvolvimento do projeto **PPS 20262 — Central de Comando de Elevador**.

Documentos de referência:

- `[PPS]-20262-projeto-elevador.md`
- `VALIDACAO_ARQUITETURA.md`
- `diagrama.png`

Em caso de dúvida, aplicar nesta ordem:

1. Requisitos funcionais do PPS 20262.
2. Regras desta arquitetura.
3. Validação arquitetural.
4. Implementação concreta.

Nenhuma implementação pode contradizer uma regra abaixo.

---

## Procedimento obrigatório antes de implementar

Antes de criar ou alterar qualquer código:

1. Identificar o requisito funcional relacionado.
2. Identificar o padrão responsável pela alteração.
3. Confirmar que a responsabilidade pertence à classe correta.
4. Ler as classes envolvidas antes da edição.
5. Verificar se a regra já foi implementada.
6. Alterar o menor conjunto possível de classes.
7. Compilar e executar a simulação após a alteração.
8. Confirmar que não houve bypass de camadas ou dependência circular.

É proibido implementar regras diretamente no método `main`.

---

## R1 — Instância e estado inicial

- O sistema controla um único elevador.
- A quantidade de pavimentos é fixa após a construção da `GaiolaElevador`.
- A instância inicial fica no andar 0.
- A instância inicial usa `ElevadorParado`.
- A instância inicial mantém a porta aberta.
- Somente a gaiola ou seus estados concretos executam transições deliberadas.
- O usuário não cria, substitui ou altera estados diretamente.

Validação obrigatória: quantidade válida, andar inicial 0, estado parado e porta aberta.

---

## R2 — Proxy e fluxo de interação

O fluxo obrigatório é:

```text
Usuario -> PainelComandos -> CentralComandos -> RequisitarElevador -> GaiolaElevador
```

Regras concretas:

- `Usuario` é objeto cliente passivo.
- `Usuario` não conhece `CentralComandos`, `GaiolaElevador` ou `RegrasElevador`.
- `Usuario` não chama métodos de seleção, abertura ou fechamento.
- `PainelComandos` concentra as operações disponíveis ao usuário e delega à central.
- `CentralComandos` implementa o proxy real de `RequisitarElevador`.
- `GaiolaElevador` implementa o serviço real da interface.
- Usuário, painel e `Main` não podem burlar o proxy e alterar diretamente o estado da gaiola.

É proibido:

- criar métodos de requisição em `Usuario`;
- fazer `Usuario` referenciar `GaiolaElevador`;
- fazer `PainelComandos` alterar diretamente andar ou estado;
- fazer a gaiola validar entrada humana no lugar da central.

---

## R3 — Central e fila

A `CentralComandos` deve:

- validar o andar usando `RegrasElevador`;
- rejeitar andar negativo;
- rejeitar andar acima do último pavimento;
- armazenar destinos internos;
- armazenar chamadas externas com andar e direção;
- impedir duplicação da mesma solicitação pendente;
- não permitir cancelamento por usuário;
- delegar somente requisições válidas ao serviço real;
- remover uma solicitação após seu atendimento.

Registro de requisições:

- Destino interno possui direção `PARADO` no momento do registro.
- Chamada externa possui `SUBINDO` ou `DESCENDO`.
- Solicitação aceita não pode ser removida por cancelamento.
- Requisições internas e externas compartilham a fila da central.

---

## R4 — Singleton de regras

`RegrasElevador` é a instância única das regras básicas.

Regras concretas:

- acesso mediante `RegrasElevador.getInstance()`;
- validação de limites de pavimentos;
- validação de prioridade por sentido;
- validação de movimento com porta aberta;
- regras da porta;
- seleção de próximo destino pode usar métodos puros do Singleton;
- o Singleton não mantém estado da gaiola;
- o Singleton não mantém fila da central;
- o Singleton não mantém componentes gráficos;
- métodos de regra devem ser determinísticos.

É proibido duplicar regras de andar ou porta em outras classes.

---

## R5 — Porta automática

A porta deve seguir as regras:

- estado parado: porta aberta;
- início de subida ou descida: porta fechada antes do movimento;
- não deslocar com porta aberta;
- chegada ao destino: porta aberta;
- operações manuais de porta respeitam o estado atual;
- fechamento não pode causar movimento inválido;

A decisão deve usar `RegrasElevador`; o estado físico deve permanecer em `GaiolaElevador`.

---

## R6 — State da gaiola

`GaiolaElevador` é o contexto do padrão State.

Estados válidos:

- `ElevadorParado`;
- `ElevadorSubindo`;
- `ElevadorDescendo`.

Transições:

- parado -> subindo para destino acima;
- parado -> descendo para destino abaixo;
- subindo -> parado ao atender o destino ou finalizar o sentido;
- descendo -> parado ao atender o destino ou finalizar o sentido;
- subindo -> descendo somente após atender prioridades acima;
- descendo -> subindo somente após atender prioridades abaixo.

Implementação:

- `GaiolaElevador` mantém `estadoAtual`;
- cada estado concreto implementa seu comportamento;
- a gaiola delega `subir()`, `descer()` e consulta de estado;
- é proibido centralizar toda transição em condicionais espalhados;
- fila vazia resulta em elevador parado no andar atual.

---

## R7 — Observer

`GaiolaElevador` é observável.

`PainelNotificador` implementa `ObservadorElevador`.

Eventos mínimos:

- mudança de estado;
- mudança de andar;
- mudança da porta;
- alteração da fila;
- chegada ao destino.

Regras:

- observadores são registrados e removidos pela gaiola;
- mudanças relevantes notificam todos os observadores;
- `PainelNotificador` apenas apresenta dados;
- o painel não altera estado diretamente;
- a central não conhece detalhes gráficos;
- o painel informa status, andar, porta e fila.

É proibido usar `System.out.println` em classes de domínio, regras ou estados. A classe `Main` pode controlar a apresentação da simulação.

---

## R8 — Escalonamento

A central não pode depender de FIFO simples quando houver prioridade por sentido.

Estratégias previstas:

- FCFS: ordem de chegada;
- SSTF: menor distância ao andar atual;
- SCAN: mantém sentido e atende destinos no percurso.

Implementação obrigatória:

- fila única com andares internos e externos;
- cada requisição contém andar e direção;
- durante subida, atender primeiro destinos no sentido atual acima;
- durante descida, atender primeiro destinos no sentido atual abaixo;
- usar uma interface ou classe de estratégia;
- configurar o algoritmo sem alterar o código da central;
- a central referenciar uma estratégia selecionável.

---

## R9 — Cobertura dos requisitos funcionais

| RF | Obrigação |
|---|---|
| 1 | Um elevador, pavimentos configuráveis e estado inicial térreo/parado |
| 2 | Múltiplos destinos internos |
| 3 | Controles numéricos e controles de porta |
| 4 | Elevador parado aguarda requisições |
| 5 | Elevador parado mantém porta aberta |
| 6 | Elevador sobe ou desce conforme requisição |
| 7 | Porta fecha ao iniciar subida ou descida |
| 8 | Porta abre/fecha automaticamente |
| 9 | Painel mostra status, andar e fila |
| 10 | Chegada ao destino abre porta e atualiza painel |
| 11 | Chamadas externas incluem andar e direção |
| 12 | Subida prioriza destinos acima |
| 13 | Algoritmos de escalonamento podem ser adotados |
| 14 | Estratégia selecionável sem alterar central |
| 15 | Fila vazia mantém elevador parado no andar atual |
| 16 | Novo requisito relevante exige novo padrão documentado |

---

## R10 — Requisitos não funcionais

Toda implementação deve:

- aderir aos princípios SOLID;
- promover encapsulamento;
- manipular exceções;
- reutilizar classes e interfaces;
- evitar acoplamento desnecessário;
- não usar impressão de console em métodos de domínio;
- manter execução simples pela classe `Main`;
- suportar cenário organizado de simulação;
- manter pelo menos cinco padrões ao final.

Padrões mínimos:

- Singleton;
- State;
- Observer;
- Proxy;
- Strategy para escalonamento ou padrão adicional definido pelo RF16.

Qualquer padrão adicional deve ser escolhido e registrado antes da implementação.

---

## R11 — Validação final

Nenhuma alteração é concluída sem:

- compilação Java bem-sucedida;
- execução da classe `Main`;
- instância inicial no térreo com porta aberta;
- demonstração de requisição interna;
- demonstração de chamada externa;
- demonstração de mudança de estado;
- demonstração de abertura/fechamento da porta;
- atualização do painel;
- remoção das solicitações atendidas;
- estado final parado sem fila pendente;
- ausência de marcadores de merge;
- README atualizado.

---

## R12 — Proibições arquiteturais

A implementação deve ser rejeitada se ocorrer:

- `Usuario` chamar `GaiolaElevador` diretamente;
- `Usuario` chamar `CentralComandos` diretamente;
- `CentralComandos` alterar campos físicos fora da interface;
- `GaiolaElevador` conter entrada humana ou acesso gráfico;
- `RegrasElevador` armazenar fila ou estado da gaiola;
- `PainelNotificador` alterar andar, estado ou porta;
- estados executarem entrada do usuário;
- `Main` implementar regras de escalonamento;
- impressão gráfica aparecer em domínio ou estados;
- solicitação aceita ser cancelada;
- movimento ocorrer com porta aberta;
- porta permanecer fechada após chegada ao destino;
- porta permanecer aberta durante deslocamento;
- algoritmo ser escolhido alterando a central;
- existir mais de uma fonte independente para limites de pavimentos.
