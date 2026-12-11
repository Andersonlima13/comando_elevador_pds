package br.com.elevador.app;

import br.com.elevador.apresentacao.PainelComandos;
import br.com.elevador.apresentacao.PainelNotificador;
import br.com.elevador.apresentacao.Usuario;
import br.com.elevador.dominio.CentralComandos;
import br.com.elevador.dominio.DirecaoElevador;
import br.com.elevador.dominio.EventoElevador;
import br.com.elevador.dominio.GaiolaElevador;
import br.com.elevador.dominio.OperacaoElevador;
import br.com.elevador.dominio.PortaElevador;
import br.com.elevador.dominio.RegrasElevador;
import br.com.elevador.dominio.RequisicaoElevador;
import br.com.elevador.dominio.RequisitarElevador;
import br.com.elevador.observador.ObservadorElevador;
import br.com.elevador.observador.ObservadorPainel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;
import java.util.Set;
import java.util.regex.Pattern;

public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final int PAUSA_ATUALIZACAO_MS = 350;

    private static final String ARQUIVO_PROPRIEDADES = "elevador.properties";
    private static final String ARQUIVO_CSV_PADRAO = "Solicitacoes.csv";
    private static final String SEPARADOR_PADRAO = ";";
    private static final String COMANDOS_PORTA_PADRAO = "p";

    private static class Solicitacao {
        private final Usuario usuario;
        private final int andarSolicitado;
        private final DirecaoElevador direcao;

        private Solicitacao(Usuario usuario, int andarSolicitado,
                DirecaoElevador direcao) {
            this.usuario = usuario;
            this.andarSolicitado = andarSolicitado;
            this.direcao = direcao;
        }
    }

    public static void main(String[] args) {
        Properties propriedades = carregarPropriedades();
        RegrasElevador regras = RegrasElevador.getInstance();
        System.out.println("=== Central de Comando do Elevador ===");

        boolean modoCsv = escolherModoEntrada();
        List<Solicitacao> solicitacoes;
        if (modoCsv) {
            String arquivo = propriedades.getProperty("elevador.csv.arquivo",
                    ARQUIVO_CSV_PADRAO).trim();
            String separador = propriedades.getProperty("elevador.csv.separador",
                    SEPARADOR_PADRAO);
            solicitacoes = carregarSolicitacoesCsv(Path.of(arquivo), separador);
            if (solicitacoes == null) {
                return;
            }
        } else {
            solicitacoes = coletarSolicitacoesManual();
        }

        if (solicitacoes.isEmpty()) {
            System.out.println("Nenhuma solicitação registrada.");
            return;
        }

        int quantidadePavimentos = obterQuantidadePavimentos(modoCsv, propriedades);
        if (quantidadePavimentos <= 0) {
            System.out.println("Número de pavimentos inválido.");
            return;
        }
        int ultimoAndar = quantidadePavimentos - 1;

        CentralComandos central;
        try {
            central = new CentralComandos(regras, quantidadePavimentos, 0);
            String algoritmo = propriedades.getProperty("elevador.algoritmo", "SCAN");
            central.configurarMecanismoElevador(OperacaoElevador.criarMecanismo(algoritmo));
        } catch (IllegalArgumentException erro) {
            System.out.println("Erro: " + erro.getMessage());
            return;
        }

        PainelNotificador painelNotificador = new PainelNotificador();
        ObservadorPainel observadorPainel = new ObservadorPainel();
        observadorPainel.adicionarSubscriber(painelNotificador);

        GaiolaElevador gaiola = central.garantirGaiolaInstanciada();
        gaiola.adicionarObservador(observadorPainel);
        gaiola.estadoAtual(gaiola);
        PainelComandos painelComandos = new PainelComandos(gaiola, painelNotificador);
        central.configurarServicoReal(painelComandos);
        RequisitarElevador elevador = central;

        System.out.println("Elevador instanciado: " + quantidadePavimentos
                + " pavimentos. Posição inicial: térreo (andar "
                + gaiola.getAndarAtual() + "), parado, porta "
                + gaiola.getPorta() + ".");

        if (modoCsv) {
            executarComandosPorta(elevador, gaiola, lerComandosPorta(propriedades));
        } else {
            operarPortaAntesDoProcessamento(elevador, gaiola);
        }

        List<Solicitacao> aceitas = new ArrayList<>();
        for (Solicitacao solicitacao : solicitacoes) {
            Usuario usuario = solicitacao.usuario;
            int andarSolicitado = solicitacao.andarSolicitado;

            if (usuario.getAndarAtual() < 0 || usuario.getAndarAtual() > ultimoAndar
                    || andarSolicitado < 0 || andarSolicitado > ultimoAndar) {
                System.out.println(usuario.getNome() + " não chegou ao destino "
                        + andarSolicitado + "; andar inválido para "
                        + quantidadePavimentos + " pavimentos.");
                continue;
            }

            aceitas.add(solicitacao);
            if (solicitacao.direcao == DirecaoElevador.PARADO) {
                elevador.requisitarElevador(usuario.getNome(), andarSolicitado);
            } else {
                elevador.chamarElevador(usuario.getNome(), andarSolicitado,
                        solicitacao.direcao);
            }
        }

        PainelVisual painelVisual = new PainelVisual(aceitas);
        observadorPainel.adicionarSubscriber(painelVisual);
        painelVisual.exibir(gaiola.getAndarAtual(), DirecaoElevador.PARADO,
                gaiola.getPorta(), null, null, null);

        central.processarFilaPrioritaria();

        System.out.println("Fila final:");
        imprimirFila(central.getRequisicoes());
        System.out.println("Ordem de chegada: " + painelVisual.getChegadas());
        System.out.println("Estado final do painel: " + painelNotificador);
    }

    // ------------------------------------------------------------------
    // Configuração
    // ------------------------------------------------------------------

    private static Properties carregarPropriedades() {
        Properties propriedades = new Properties();
        Path arquivo = Path.of(ARQUIVO_PROPRIEDADES);
        if (!Files.exists(arquivo)) {
            System.out.println("Arquivo " + ARQUIVO_PROPRIEDADES
                    + " não encontrado; usando valores padrão.");
            return propriedades;
        }
        try (var leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            propriedades.load(leitor);
        } catch (IOException erro) {
            System.out.println("Não foi possível ler " + ARQUIVO_PROPRIEDADES
                    + ": " + erro.getMessage());
        }
        return propriedades;
    }

    private static List<String> lerComandosPorta(Properties propriedades) {
        String valor = propriedades.getProperty("elevador.porta.comandos",
                COMANDOS_PORTA_PADRAO);
        List<String> comandos = new ArrayList<>();
        for (String comando : valor.split(",")) {
            String limpo = comando.trim().toLowerCase();
            if (!limpo.isEmpty()) {
                comandos.add(limpo);
            }
        }
        return comandos;
    }

    private static int obterQuantidadePavimentos(boolean modoCsv, Properties propriedades) {
        if (modoCsv) {
            String valor = propriedades.getProperty("elevador.pavimentos");
            if (valor != null) {
                Integer pavimentos = converterInteiro(valor.trim());
                if (pavimentos != null) {
                    return pavimentos;
                }
                System.out.println("Valor de elevador.pavimentos inválido no properties.");
            }
        }
        return lerInteiro("Selecione o número de pavimentos: ");
    }

    // ------------------------------------------------------------------
    // Entrada
    // ------------------------------------------------------------------

    /** Retorna true para carregar o CSV e false para informar pelo terminal. */
    private static boolean escolherModoEntrada() {
        while (true) {
            String opcao = lerTexto("Escolha: 1-informar ID do usuário, "
                    + "2-carregar CSV (" + ARQUIVO_CSV_PADRAO + "): ");
            if (opcao.equals("1")) {
                return false;
            }
            if (opcao.equals("2")) {
                return true;
            }
            System.out.println("Opção inválida. Digite 1 ou 2.");
        }
    }

    private static List<Solicitacao> coletarSolicitacoesManual() {
        List<Solicitacao> solicitacoes = new ArrayList<>();
        boolean encerrarSolicitacoes = false;

        while (!encerrarSolicitacoes) {
            String entradaId = lerTexto("Informe o ID do usuário (digite fim para encerrar): ");
            if (ehFim(entradaId)) {
                break;
            }

            int idUsuario;
            try {
                idUsuario = Integer.parseInt(entradaId);
            } catch (NumberFormatException erro) {
                System.out.println("Entrada inválida. O ID deve ser um número inteiro.");
                continue;
            }

            System.out.print("Informe o nome do usuário: ");
            String nomeUsuario = SCANNER.nextLine().trim();
            if (ehFim(nomeUsuario)) {
                break;
            }
            if (nomeUsuario.isEmpty()) {
                nomeUsuario = "Usuário";
            }

            int andarAtualUsuario = lerInteiro("Informe o andar atual do usuário: ");
            Usuario usuario = new Usuario(idUsuario, nomeUsuario, andarAtualUsuario);

            while (true) {
                String tipo = lerTexto("Tipo de solicitação: 1-destino na cabine, "
                        + "2-chamada subir, 3-chamada descer (fim para encerrar): ");
                if (ehFim(tipo)) {
                    encerrarSolicitacoes = true;
                    break;
                }

                DirecaoElevador direcao;
                int andarSolicitado;
                if (tipo.equals("1")) {
                    andarSolicitado = lerAndar("Informe o andar objetivo: ");
                    direcao = DirecaoElevador.PARADO;
                } else if (tipo.equals("2")) {
                    andarSolicitado = usuario.getAndarAtual();
                    direcao = DirecaoElevador.SUBINDO;
                    System.out.println("Chamada externa registrada: subir no andar "
                            + andarSolicitado + ".");
                } else if (tipo.equals("3")) {
                    andarSolicitado = usuario.getAndarAtual();
                    direcao = DirecaoElevador.DESCENDO;
                    System.out.println("Chamada externa registrada: descer no andar "
                            + andarSolicitado + ".");
                } else {
                    System.out.println("Tipo inválido. Escolha 1, 2 ou 3.");
                    continue;
                }

                solicitacoes.add(new Solicitacao(usuario, andarSolicitado, direcao));

                String continuar = lerTexto("Solicitar mais andares para "
                        + nomeUsuario + "? (s/n/fim): ").toLowerCase();
                if (ehFim(continuar)) {
                    encerrarSolicitacoes = true;
                    break;
                }
                if (!continuar.equals("s") && !continuar.equals("sim")) {
                    break;
                }
            }

            if (!encerrarSolicitacoes) {
                String novoUsuario = lerTexto("Solicitar para outro usuário? (s/n/fim): ").toLowerCase();
                if (ehFim(novoUsuario)) {
                    break;
                }
                if (!novoUsuario.equals("s") && !novoUsuario.equals("sim")) {
                    break;
                }
            }
        }
        return solicitacoes;
    }

    /**
     * Lê o CSV na raiz do projeto. Retorna null se o arquivo não puder ser lido.
     * Formato: id;nome;andar_atual;tipo;andar_objetivo (cabeçalho opcional).
     */
    private static List<Solicitacao> carregarSolicitacoesCsv(Path arquivo, String separador) {
        List<String> linhas;
        try {
            linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        } catch (IOException erro) {
            System.out.println("Erro ao ler o CSV " + arquivo.toAbsolutePath()
                    + ": " + erro.getMessage());
            return null;
        }

        List<Solicitacao> solicitacoes = new ArrayList<>();
        String separadorRegex = Pattern.quote(separador);

        for (int numeroLinha = 1; numeroLinha <= linhas.size(); numeroLinha++) {
            String linha = linhas.get(numeroLinha - 1).trim();
            if (linha.isEmpty()) {
                continue;
            }
            if (numeroLinha == 1 && linha.toLowerCase().startsWith("id")) {
                continue;
            }

            String[] campos = linha.split(separadorRegex, -1);
            if (campos.length < 4) {
                System.out.println("Linha " + numeroLinha
                        + " ignorada: campos insuficientes.");
                continue;
            }
            for (int i = 0; i < campos.length; i++) {
                campos[i] = campos[i].trim();
            }

            Integer id = converterInteiro(campos[0]);
            Integer andarAtual = converterInteiro(campos[2]);
            Integer tipo = converterInteiro(campos[3]);
            if (id == null || andarAtual == null || tipo == null) {
                System.out.println("Linha " + numeroLinha
                        + " ignorada: id, andar_atual e tipo devem ser inteiros.");
                continue;
            }

            String nome = campos[1].isEmpty() ? "Usuário" : campos[1];
            Usuario usuario = new Usuario(id, nome, andarAtual);

            DirecaoElevador direcao;
            int andarSolicitado;
            if (tipo == 1) {
                Integer objetivo = campos.length > 4 ? converterInteiro(campos[4]) : null;
                if (objetivo == null) {
                    System.out.println("Linha " + numeroLinha
                            + " ignorada: tipo 1 exige andar_objetivo.");
                    continue;
                }
                andarSolicitado = objetivo;
                direcao = DirecaoElevador.PARADO;
            } else if (tipo == 2) {
                andarSolicitado = andarAtual;
                direcao = DirecaoElevador.SUBINDO;
                System.out.println("Chamada externa registrada: subir no andar "
                        + andarSolicitado + ".");
            } else if (tipo == 3) {
                andarSolicitado = andarAtual;
                direcao = DirecaoElevador.DESCENDO;
                System.out.println("Chamada externa registrada: descer no andar "
                        + andarSolicitado + ".");
            } else {
                System.out.println("Linha " + numeroLinha
                        + " ignorada: tipo deve ser 1, 2 ou 3.");
                continue;
            }

            solicitacoes.add(new Solicitacao(usuario, andarSolicitado, direcao));
        }

        System.out.println(solicitacoes.size() + " solicitação(ões) carregada(s) de "
                + arquivo.toAbsolutePath() + ".");
        return solicitacoes;
    }

    // ------------------------------------------------------------------
    // Porta
    // ------------------------------------------------------------------

    /** Execução automática dos comandos de porta vindos do properties. */
    private static void executarComandosPorta(RequisitarElevador elevador,
            GaiolaElevador gaiola, List<String> comandos) {
        for (String comando : comandos) {
            switch (comando) {
                case "a", "abrir" -> {
                    elevador.abrirPorta();
                    System.out.println("Comando executado: porta " + gaiola.getPorta()
                            + " no andar " + gaiola.getAndarAtual() + ".");
                }
                case "f", "fechar" -> {
                    elevador.fecharPorta();
                    System.out.println("Comando executado: porta " + gaiola.getPorta()
                            + " no andar " + gaiola.getAndarAtual() + ".");
                }
                case "p", "processar" -> {
                    return;
                }
                default -> System.out.println("Comando de porta inválido no properties: "
                        + comando + ". Use a, f ou p.");
            }
        }
    }

    private static void operarPortaAntesDoProcessamento(RequisitarElevador elevador,
            GaiolaElevador gaiola) {
        while (true) {
            String comando = lerTexto("Porta: a-abrir, f-fechar, p-processar solicitações: ")
                    .toLowerCase();
            switch (comando) {
                case "a", "abrir" -> {
                    elevador.abrirPorta();
                    System.out.println("Comando executado: porta " + gaiola.getPorta()
                            + " no andar " + gaiola.getAndarAtual() + ".");
                }
                case "f", "fechar" -> {
                    elevador.fecharPorta();
                    System.out.println("Comando executado: porta " + gaiola.getPorta()
                            + " no andar " + gaiola.getAndarAtual() + ".");
                }
                case "p", "processar" -> {
                    return;
                }
                default -> System.out.println("Comando inválido. Use a, f ou p.");
            }
        }
    }

    // ------------------------------------------------------------------
    // Utilitários
    // ------------------------------------------------------------------

    private static boolean ehFim(String texto) {
        if (texto == null) {
            return false;
        }
        String normalizado = texto.trim().toLowerCase();
        return normalizado.equals("fim") || normalizado.equals("parar");
    }

    private static String lerTexto(String mensagem) {
        System.out.print(mensagem);
        return SCANNER.nextLine().trim();
    }

    private static int lerInteiro(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String entrada = SCANNER.nextLine().trim();
            Integer valor = converterInteiro(entrada);
            if (valor != null) {
                return valor;
            }
            System.out.println("Entrada inválida. Digite um número inteiro.");
        }
    }

    private static int lerAndar(String mensagem) {
        while (true) {
            String entrada = lerTexto(mensagem);
            Integer valor = converterInteiro(entrada);
            if (valor != null) {
                return valor;
            }
            System.out.println("Entrada inválida. O andar deve ser um número inteiro.");
        }
    }

    private static Integer converterInteiro(String texto) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException erro) {
            return null;
        }
    }

    private static void imprimirFila(List<RequisicaoElevador> fila) {
        System.out.println("--- Fila de requisições ---");
        if (fila.isEmpty()) {
            System.out.println("Nenhuma solicitação pendente.");
            return;
        }
        for (RequisicaoElevador requisicao : fila) {
            System.out.println(requisicao);
        }
    }

    private static void pausarAtualizacao() {
        try {
            Thread.sleep(PAUSA_ATUALIZACAO_MS);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Painel desenhado a cada evento da gaiola. A pausa fica aqui, na
     * apresentação, para o domínio continuar sem temporização nem impressão.
     */
    private static final class PainelVisual implements ObservadorElevador {
        private final List<Solicitacao> solicitacoes;
        private final Set<Solicitacao> atendidas = new LinkedHashSet<>();
        private final List<String> chegadas = new ArrayList<>();

        private PainelVisual(List<Solicitacao> solicitacoes) {
            this.solicitacoes = solicitacoes;
        }

        private List<String> getChegadas() {
            return chegadas;
        }

        @Override
        public void atualizarPainel(EventoElevador evento) {
            if (evento == null) {
                return;
            }
            Solicitacao chegada = null;
            if (evento.getAndarDestino() != null
                    && evento.getAndarAtual() == evento.getAndarDestino()
                    && evento.getPorta() == PortaElevador.ABERTA
                    && evento.getDirecao() == DirecaoElevador.PARADO) {
                chegada = marcarAtendida(evento.getUsuarioEmAtendimento(),
                        evento.getAndarDestino());
            }
            exibir(evento.getAndarAtual(), evento.getDirecao(), evento.getPorta(),
                    evento.getUsuarioEmAtendimento(), evento.getAndarDestino(), chegada);
        }

        private void exibir(int andarAtual, DirecaoElevador direcao, PortaElevador porta,
                String usuarioAtivo, Integer destinoAtivo, Solicitacao chegada) {
            List<String> linhas = new ArrayList<>();
            linhas.add("LISTA DE REQUISIÇÕES");
            linhas.add("| " + montarLista() + " |");
            linhas.add("");
            boolean algumaPendente = false;
            for (Solicitacao solicitacao : solicitacoes) {
                if (atendidas.contains(solicitacao)) {
                    continue;
                }
                algumaPendente = true;
                linhas.add(descrever(solicitacao, andarAtual, usuarioAtivo, destinoAtivo));
            }
            if (!algumaPendente) {
                linhas.add("Nenhuma requisição pendente.");
            }
            linhas.add("");
            linhas.add("| " + rotuloMovimento(direcao)
                    + "  [ " + andarAtual + " ]  porta " + porta + " |");
            if (chegada != null) {
                linhas.add(chegada.usuario.getNome() + " id " + chegada.usuario.getId()
                        + " chegou ao andar " + andarAtual);
            }

            int largura = 56;
            for (String linha : linhas) {
                largura = Math.max(largura, linha.length());
            }
            String borda = "+" + "-".repeat(largura + 2) + "+";
            System.out.println(borda);
            for (String linha : linhas) {
                System.out.printf("| %-" + largura + "s |%n", linha);
            }
            System.out.println(borda);
            System.out.println();
            pausarAtualizacao();
        }

        private String montarLista() {
            StringBuilder lista = new StringBuilder();
            for (Solicitacao solicitacao : solicitacoes) {
                if (atendidas.contains(solicitacao)) {
                    continue;
                }
                if (lista.length() > 0) {
                    lista.append("   ");
                }
                lista.append(solicitacao.andarSolicitado);
                if (solicitacao.direcao == DirecaoElevador.SUBINDO) {
                    lista.append("^");
                } else if (solicitacao.direcao == DirecaoElevador.DESCENDO) {
                    lista.append("v");
                }
            }
            return lista.length() == 0 ? "vazia" : lista.toString();
        }

        private String descrever(Solicitacao solicitacao, int andarAtual,
                String usuarioAtivo, Integer destinoAtivo) {
            Usuario usuario = solicitacao.usuario;
            String comando;
            String objetivo;
            if (solicitacao.direcao == DirecaoElevador.SUBINDO) {
                comando = "comando SUBIR";
                objetivo = "não informado";
            } else if (solicitacao.direcao == DirecaoElevador.DESCENDO) {
                comando = "comando DESCER";
                objetivo = "não informado";
            } else {
                comando = "destino na cabine";
                objetivo = Integer.toString(solicitacao.andarSolicitado);
            }
            boolean emAtendimento = usuarioAtivo != null
                    && usuarioAtivo.equals(usuario.getNome())
                    && destinoAtivo != null
                    && destinoAtivo == solicitacao.andarSolicitado;
            String situacao = emAtendimento ? "em atendimento" : "aguardando";
            return usuario.getNome() + " id " + usuario.getId()
                    + " | inicio " + usuario.getAndarAtual()
                    + " | andar atual " + andarAtual
                    + " | " + comando
                    + " | objetivo " + objetivo
                    + " | " + situacao;
        }

        private String rotuloMovimento(DirecaoElevador direcao) {
            if (direcao == DirecaoElevador.SUBINDO) {
                return "subindo";
            }
            if (direcao == DirecaoElevador.DESCENDO) {
                return "descendo";
            }
            return "parado";
        }

        private Solicitacao marcarAtendida(String nome, int andar) {
            for (Solicitacao solicitacao : solicitacoes) {
                if (atendidas.contains(solicitacao)) {
                    continue;
                }
                if (solicitacao.andarSolicitado == andar
                        && solicitacao.usuario.getNome().equals(nome)) {
                    atendidas.add(solicitacao);
                    chegadas.add(solicitacao.usuario.getNome()
                            + " id " + solicitacao.usuario.getId()
                            + " andar " + andar);
                    return solicitacao;
                }
            }
            return null;
        }
    }
}