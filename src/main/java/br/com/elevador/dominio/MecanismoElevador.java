package br.com.elevador.dominio;

import java.util.List;

public interface MecanismoElevador {
    DirecaoElevador definirSentidoInicial(int andarAtual, int andarDestino);

    RequisicaoElevador selecionarProximaRequisicao(
            List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual);

    boolean deveInverterSentido(List<RequisicaoElevador> requisicoes,
                                int andarAtual,
                                DirecaoElevador sentidoAtual);
}
