package br.com.elevador.dominio;

import java.util.List;

/**
 * Estratégia SSTF (Shortest Seek Time First): atende sempre a requisição mais próxima.
 */
public class MecanismoSstf implements MecanismoElevador {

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
        int menorDistancia = Integer.MAX_VALUE;

        for (RequisicaoElevador requisicao : requisicoes) {
            if (requisicao == null) {
                continue;
            }
            int distancia = Math.abs(requisicao.getAndar() - andarAtual);
            if (selecionada == null || distancia < menorDistancia) {
                selecionada = requisicao;
                menorDistancia = distancia;
            } else if (distancia == menorDistancia
                    && segueSentido(requisicao.getAndar(), andarAtual, sentidoAtual)
                    && !segueSentido(selecionada.getAndar(), andarAtual, sentidoAtual)) {
                selecionada = requisicao;
            }
        }
        return selecionada;
    }

    @Override
    public boolean deveInverterSentido(List<RequisicaoElevador> requisicoes,
                                       int andarAtual,
                                       DirecaoElevador sentidoAtual) {
        return false;
    }

    private boolean segueSentido(int andarDestino, int andarAtual, DirecaoElevador sentidoAtual) {
        if (sentidoAtual == DirecaoElevador.SUBINDO) {
            return andarDestino >= andarAtual;
        }
        if (sentidoAtual == DirecaoElevador.DESCENDO) {
            return andarDestino <= andarAtual;
        }
        return false;
    }
}
