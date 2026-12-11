package br.com.elevador.dominio;

import java.util.ArrayList;
import java.util.List;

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

        if (requisicoes == null || requisicoes.isEmpty()) {
            return new ArrayList<>();
        }

        List<RequisicaoElevador> pendentes = new ArrayList<>(requisicoes);
        List<RequisicaoElevador> ordem = new ArrayList<>();
        int andarReferencia = andarAtual;
        DirecaoElevador sentido = sentidoAtual;

        if (sentido == null || sentido == DirecaoElevador.PARADO) {
            RequisicaoElevador primeira = pendentes.get(0);
            sentido = mecanismoElevador.definirSentidoInicial(
                    andarReferencia, primeira.getAndarDesejado());
        }

        while (!pendentes.isEmpty()) {
            RequisicaoElevador proxima = mecanismoElevador.selecionarProximaRequisicao(
                    pendentes, andarReferencia, sentido);

            if (proxima == null) {
                switch (sentido) {
                    case SUBINDO -> sentido = DirecaoElevador.DESCENDO;
                    case DESCENDO -> sentido = DirecaoElevador.SUBINDO;
                    default -> proxima = pendentes.get(0);
                }
                if (proxima == null) {
                    continue;
                }
                proxima = mecanismoElevador.selecionarProximaRequisicao(
                        pendentes, andarReferencia, sentido);
                if (proxima == null) {
                    proxima = pendentes.get(0);
                }
            }

            ordem.add(proxima);
            pendentes.remove(proxima);
            andarReferencia = proxima.getAndarDesejado();

            if (mecanismoElevador.deveInverterSentido(
                    pendentes, andarReferencia, sentido)) {
                sentido = sentido == DirecaoElevador.SUBINDO
                        ? DirecaoElevador.DESCENDO
                        : DirecaoElevador.SUBINDO;
            }
        }

        return ordem;
    }
}
