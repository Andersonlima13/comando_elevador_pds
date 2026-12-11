package br.com.elevador.dominio;

import java.util.ArrayList;
import java.util.List;

/** Coordena uma única cabine, sua fila, prioridade e execução. */
public class ControladorCabine {
    private final RegrasElevador regras;
    private final GaiolaElevador gaiola;
    private final List<RequisicaoElevador> requisicoes = new ArrayList<>();
    private final List<String> historicoInteracoes = new ArrayList<>();
    private final OperacaoElevador operacaoElevador = new OperacaoElevador();
    private RequisitarElevador servicoReal;
    private String usuarioEmAtendimento;
    private Integer andarDestinoEmAtendimento;

    public ControladorCabine(RegrasElevador regras, int quantidadePavimentos,
            Integer andarInicial) {
        this(regras, new CabineElevador(quantidadePavimentos));
        if (andarInicial != null) {
            gaiola.setAndarAtual(andarInicial);
        }
    }

    public ControladorCabine(RegrasElevador regras, GaiolaElevador gaiola) {
        if (regras == null || gaiola == null) {
            throw new IllegalArgumentException("Regras e gaiola são obrigatórias.");
        }
        this.regras = regras;
        this.gaiola = gaiola;
    }

    public void configurarServicoReal(RequisitarElevador novoServicoReal) {
        if (novoServicoReal == null) {
            throw new IllegalArgumentException("Serviço real não pode ser nulo.");
        }
        servicoReal = novoServicoReal;
    }

    public boolean registrar(String nomeUsuario, int andar, DirecaoElevador direcao) {
        if (direcao == null) {
            direcao = DirecaoElevador.PARADO;
        }
        regras.validarAndar(andar, gaiola.getQuantidadePavimentos() - 1);
        if (direcao != DirecaoElevador.PARADO && direcao != DirecaoElevador.SUBINDO
                && direcao != DirecaoElevador.DESCENDO) {
            return false;
        }

        RequisicaoElevador requisicao = new RequisicaoElevador(gaiola, nomeUsuario,
                gaiola.getAndarAtual(), andar, direcao);
        requisicoes.add(requisicao);
        historicoInteracoes.add("Requisição " + requisicao.getId()
                + " registrada para " + requisicao.getNomeUsuario()
                + " no andar " + requisicao.getAndarDesejado() + ".");
        return true;
    }

    public boolean registrar(RequisicaoElevador requisicao) {
        if (requisicao == null) {
            historicoInteracoes.add("Requisição inválida: objeto nulo.");
            return false;
        }
        regras.validarAndar(requisicao.getAndarDesejado(), gaiola.getQuantidadePavimentos() - 1);
        requisicoes.add(requisicao);
        return true;
    }

    public void processarFilaPrioritaria() {
        DirecaoElevador sentido = estadoParaDirecao();
        List<RequisicaoElevador> ordem = operacaoElevador.calcularOrdemPrioritaria(
                requisicoes, gaiola.getAndarAtual(), sentido,
                gaiola.getQuantidadePavimentos() - 1);
        for (RequisicaoElevador requisicao : ordem) {
            atender(requisicao);
        }
    }

    private void atender(RequisicaoElevador requisicao) {
        if (servicoReal == null) {
            throw new IllegalStateException("Serviço real não foi configurado na cabine.");
        }
        if (requisicao.isDeslocamentoExtremo()) {
            usuarioEmAtendimento = null;
            andarDestinoEmAtendimento = null;
            gaiola.configurarAtendimento(null, null);
            servicoReal.requisitarElevador(requisicao.getAndarDesejado());
            historicoInteracoes.add("Inversão de sentido no extremo físico: andar "
                    + requisicao.getAndarDesejado() + ".");
            return;
        }
        usuarioEmAtendimento = requisicao.getNomeUsuario() == null
                ? "Usuário" : requisicao.getNomeUsuario();
        andarDestinoEmAtendimento = requisicao.getAndarDesejado();
        gaiola.configurarAtendimento(usuarioEmAtendimento, andarDestinoEmAtendimento);
        requisicoes.removeIf(item -> item.getId() == requisicao.getId());
        if (requisicao.getDirecao() == DirecaoElevador.PARADO) {
            servicoReal.requisitarElevador(requisicao.getAndarDesejado());
        } else {
            servicoReal.chamarElevador(requisicao.getAndarDesejado(), requisicao.getDirecao());
        }
        historicoInteracoes.add("Solicitação atendida: " + requisicao + ".");
    }

    public void atenderRequisicaoElevador(RequisicaoElevador requisicao) {
        if (requisicao != null) {
            atender(requisicao);
        }
    }

    private DirecaoElevador estadoParaDirecao() {
        if (gaiola.getEstadoAtual() == gaiola.getEstadoSubindo()) return DirecaoElevador.SUBINDO;
        if (gaiola.getEstadoAtual() == gaiola.getEstadoDescendo()) return DirecaoElevador.DESCENDO;
        return DirecaoElevador.PARADO;
    }

    public GaiolaElevador getGaiola() { return gaiola; }
    public List<RequisicaoElevador> getRequisicoes() { return new ArrayList<>(requisicoes); }
    public List<String> getHistoricoInteracoes() { return new ArrayList<>(historicoInteracoes); }
    public String getUsuarioEmAtendimento() { return usuarioEmAtendimento; }
    public Integer getAndarDestinoEmAtendimento() { return andarDestinoEmAtendimento; }
    public RequisitarElevador getServicoReal() { return servicoReal; }
    public void configurarMecanismoElevador(MecanismoElevador mecanismo) { operacaoElevador.configurarMecanismoElevador(mecanismo); }
    public MecanismoElevador getMecanismoElevador() { return operacaoElevador.getMecanismoElevador(); }
}
