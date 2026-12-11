package br.com.elevador.dominio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OperacaoElevador {
    private MecanismoElevador mecanismoElevador;

    public OperacaoElevador() {
        this(new MecanismoScan());
    }

    public OperacaoElevador(MecanismoElevador mecanismoElevador) {
        if (mecanismoElevador == null) {
            throw new IllegalArgumentException("MecanismoElevador não pode ser nulo.");
        }
        this.mecanismoElevador = mecanismoElevador;
    }

    public static MecanismoElevador criarMecanismo(String nomeAlgoritmo) {
        if (nomeAlgoritmo == null || nomeAlgoritmo.isBlank()) {
            return new MecanismoScan();
        }
        String chave = nomeAlgoritmo.trim().toUpperCase(Locale.ROOT);
        return switch (chave) {
            case "SCAN", "ELEVATOR" -> new MecanismoScan();
            case "FCFS", "FIFO" -> new MecanismoFcfs();
            case "SSTF" -> new MecanismoSstf();
            case "SUBIDA_PRIMEIRO", "SUBIDAPRIMEIRO", "LOOK" -> new MecanismoSubidaPrimeiro();
            default -> throw new IllegalArgumentException(
                    "Algoritmo de escalonamento desconhecido: " + nomeAlgoritmo
                            + ". Opções válidas: SCAN, FCFS, SSTF, SUBIDA_PRIMEIRO.");
        };
    }

    public synchronized void configurarMecanismoElevador(
            MecanismoElevador novoMecanismo) {
        if (novoMecanismo == null) {
            throw new IllegalArgumentException("MecanismoElevador não pode ser nulo.");
        }
        this.mecanismoElevador = novoMecanismo;
    }

    public MecanismoElevador getMecanismoElevador() {
        return mecanismoElevador;
    }

    public List<RequisicaoElevador> calcularOrdemPrioritaria(
            List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual) {
        return calcularOrdemPrioritaria(requisicoes, andarAtual, sentidoAtual,
                inferirUltimoAndar(requisicoes));
    }

    public List<RequisicaoElevador> calcularOrdemPrioritaria(
            List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual,
            Integer ultimoAndar) {

        if (requisicoes == null || requisicoes.isEmpty()) {
            return new ArrayList<>();
        }

        List<RequisicaoElevador> pendentes = new ArrayList<>(requisicoes);
        List<RequisicaoElevador> ordem = new ArrayList<>();
        int andarReferencia = andarAtual;
        DirecaoElevador sentido = sentidoAtual;

        while (!pendentes.isEmpty()) {
            if (sentido == null || sentido == DirecaoElevador.PARADO) {
                sentido = mecanismoElevador.definirSentidoInicial(
                        andarReferencia, pendentes.get(0).getAndarDesejado());
            }

            RequisicaoElevador proxima = mecanismoElevador.selecionarProximaRequisicao(
                    pendentes, andarReferencia, sentido);

            if (proxima == null) {
                if (sentido == DirecaoElevador.SUBINDO || sentido == DirecaoElevador.DESCENDO) {
                    andarReferencia = registrarExtremoSeNecessario(
                            ordem, pendentes, andarReferencia, sentido, ultimoAndar);
                    sentido = inverter(sentido);
                    proxima = mecanismoElevador.selecionarProximaRequisicao(
                            pendentes, andarReferencia, sentido);
                }
                if (proxima == null) {
                    proxima = pendentes.get(0);
                }
            }

            int andarAnterior = andarReferencia;
            ordem.add(proxima);
            pendentes.remove(proxima);
            andarReferencia = proxima.getAndarDesejado();

            if (andarReferencia > andarAnterior) {
                sentido = DirecaoElevador.SUBINDO;
            } else if (andarReferencia < andarAnterior) {
                sentido = DirecaoElevador.DESCENDO;
            }

            if (!pendentes.isEmpty()
                    && (sentido == DirecaoElevador.SUBINDO || sentido == DirecaoElevador.DESCENDO)
                    && mecanismoElevador.deveInverterSentido(
                            pendentes, andarReferencia, sentido)) {
                andarReferencia = registrarExtremoSeNecessario(
                        ordem, pendentes, andarReferencia, sentido, ultimoAndar);
                sentido = inverter(sentido);
            }
        }

        return ordem;
    }

    private int registrarExtremoSeNecessario(
            List<RequisicaoElevador> ordem,
            List<RequisicaoElevador> pendentes,
            int andarReferencia,
            DirecaoElevador sentido,
            Integer ultimoAndar) {
        Integer extremo = mecanismoElevador.obterAndarExtremoParaInversao(
                pendentes, andarReferencia, sentido, 0, ultimoAndar);
        if (extremo != null && extremo != andarReferencia) {
            ordem.add(RequisicaoElevador.deslocamentoExtremo(extremo));
            return extremo;
        }
        return andarReferencia;
    }

    private DirecaoElevador inverter(DirecaoElevador sentido) {
        return sentido == DirecaoElevador.SUBINDO
                ? DirecaoElevador.DESCENDO
                : DirecaoElevador.SUBINDO;
    }

    private Integer inferirUltimoAndar(List<RequisicaoElevador> requisicoes) {
        if (requisicoes == null) {
            return null;
        }
        for (RequisicaoElevador requisicao : requisicoes) {
            if (requisicao != null && requisicao.getCabineElevador() != null) {
                return requisicao.getCabineElevador().getQuantidadePavimentos() - 1;
            }
        }
        return null;
    }
}
