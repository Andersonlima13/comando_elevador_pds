package br.com.elevador.dominio;

import java.util.List;

public class MecanismoScan implements MecanismoElevador {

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

        RequisicaoElevador selecionada = null;

        if (sentidoAtual == DirecaoElevador.SUBINDO) {
            for (RequisicaoElevador requisicao : requisicoes) {
                if (requisicao != null && requisicao.getAndar() >= andarAtual
                        && (selecionada == null
                                || requisicao.getAndar() < selecionada.getAndar())) {
                    selecionada = requisicao;
                }
            }
        } else if (sentidoAtual == DirecaoElevador.DESCENDO) {
            for (RequisicaoElevador requisicao : requisicoes) {
                if (requisicao != null && requisicao.getAndar() <= andarAtual
                        && (selecionada == null
                                || requisicao.getAndar() > selecionada.getAndar())) {
                    selecionada = requisicao;
                }
            }
        } else {
            for (RequisicaoElevador requisicao : requisicoes) {
                if (requisicao != null
                        && (selecionada == null
                                || Math.abs(requisicao.getAndar() - andarAtual) < Math
                                        .abs(selecionada.getAndar() - andarAtual))) {
                    selecionada = requisicao;
                }
            }
        }

        return selecionada;
    }

    @Override
    public boolean deveInverterSentido(List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual) {
        if (requisicoes == null || requisicoes.isEmpty()) {
            return false;
        }

        if (sentidoAtual == DirecaoElevador.SUBINDO) {
            for (RequisicaoElevador requisicao : requisicoes) {
                if (requisicao != null && requisicao.getAndar() >= andarAtual) {
                    return false;
                }
            }
        } else if (sentidoAtual == DirecaoElevador.DESCENDO) {
            for (RequisicaoElevador requisicao : requisicoes) {
                if (requisicao != null && requisicao.getAndar() <= andarAtual) {
                    return false;
                }
            }
        }

        return true;
    }
}
