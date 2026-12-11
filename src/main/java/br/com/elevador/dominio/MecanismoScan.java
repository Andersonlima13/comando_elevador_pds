package br.com.elevador.dominio;

import java.util.List;

public class MecanismoScan implements MecanismoElevador {
    private final Integer ultimoAndar;

    public MecanismoScan() {
        this(null);
    }

    public MecanismoScan(Integer ultimoAndar) {
        if (ultimoAndar != null && ultimoAndar < 0) {
            throw new IllegalArgumentException("Último andar não pode ser negativo.");
        }
        this.ultimoAndar = ultimoAndar;
    }

    public Integer getUltimoAndar() {
        return ultimoAndar;
    }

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
        if (requisicoes == null || requisicoes.isEmpty()
                || sentidoAtual == null || sentidoAtual == DirecaoElevador.PARADO) {
            return false;
        }

        if (sentidoAtual == DirecaoElevador.SUBINDO) {
            for (RequisicaoElevador requisicao : requisicoes) {
                if (requisicao != null && requisicao.getAndar() >= andarAtual) {
                    return false;
                }
            }
            return true;
        }

        for (RequisicaoElevador requisicao : requisicoes) {
            if (requisicao != null && requisicao.getAndar() <= andarAtual) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Integer obterAndarExtremoParaInversao(
            List<RequisicaoElevador> requisicoes,
            int andarAtual,
            DirecaoElevador sentidoAtual,
            int andarMinimo,
            Integer andarMaximo) {
        if (requisicoes == null || requisicoes.isEmpty() || sentidoAtual == null) {
            return null;
        }

        if (sentidoAtual == DirecaoElevador.SUBINDO) {
            Integer limiteSuperior = this.ultimoAndar != null ? this.ultimoAndar : andarMaximo;
            if (limiteSuperior != null && andarAtual < limiteSuperior) {
                return limiteSuperior;
            }
        } else if (sentidoAtual == DirecaoElevador.DESCENDO) {
            if (andarAtual > andarMinimo) {
                return andarMinimo;
            }
        }
        return null;
    }
}
