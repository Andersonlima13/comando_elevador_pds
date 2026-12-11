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

    /**
     * Retorna o andar extremo físico a ser visitado antes de inverter o sentido,
     * ou null quando o algoritmo inverte diretamente sem ir ao extremo.
     */
    default Integer obterAndarExtremoParaInversao(
            List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual,
            int andarMinimo,
            Integer andarMaximo) {
        return null;
    }
}
