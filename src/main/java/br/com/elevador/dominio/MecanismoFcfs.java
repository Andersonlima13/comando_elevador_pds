package br.com.elevador.dominio;

import java.util.List;

/**
 * Estratégia FCFS (First-Come, First-Served): atende as requisições na ordem de chegada.
 */
public class MecanismoFcfs implements MecanismoElevador {

    @Override
    public DirecaoElevador definirSentidoInicial(int andarAtual, int andarDestino) {
        if (andarDestino > andarAtual) {
            return DirecaoElevador.SUBINDO;
        }
        if (andarDestino < andarAtual) {
            return DirecaoElevador.DESCENDO;
        }
        return DirecaoElevador.PARADO;
    }

    @Override
    public RequisicaoElevador selecionarProximaRequisicao(
            List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual) {
        if (requisicoes == null || requisicoes.isEmpty()) {
            return null;
        }
        for (RequisicaoElevador requisicao : requisicoes) {
            if (requisicao != null) {
                return requisicao;
            }
        }
        return null;
    }

    @Override
    public boolean deveInverterSentido(List<RequisicaoElevador> requisicoes,
                                       int andarAtual,
                                       DirecaoElevador sentidoAtual) {
        return false;
    }
}
