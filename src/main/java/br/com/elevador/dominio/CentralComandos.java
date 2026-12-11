package br.com.elevador.dominio;

import java.util.ArrayList;
import java.util.List;

/**
 * Proxy de entrada do sistema. Protege o acesso e delega o controle de uma
 * cabine ao ControladorCabine, sem conhecer seu movimento ou sua prioridade.
 */
public class CentralComandos implements RequisitarElevador {
    private final RegrasElevador regras;
    private final Integer quantidadePavimentos;
    private final Integer andarInicial;
    private ControladorCabine controladorCabine;

    public CentralComandos(RegrasElevador regras, Integer quantidadePavimentos) {
        this(regras, quantidadePavimentos, null);
    }

    public CentralComandos(RegrasElevador regras, Integer quantidadePavimentos,
            Integer andarInicial) {
        if (regras == null) {
            throw new IllegalArgumentException("RegrasElevador não pode ser nula.");
        }
        regras.validarQuantidadePavimentos(quantidadePavimentos);
        if (andarInicial != null) {
            regras.validarAndar(andarInicial, quantidadePavimentos - 1);
        }
        this.regras = regras;
        this.quantidadePavimentos = quantidadePavimentos;
        this.andarInicial = andarInicial;
    }

    public CentralComandos(RegrasElevador regras, GaiolaElevador gaiola) {
        if (regras == null || gaiola == null) {
            throw new IllegalArgumentException("Regras e gaiola são obrigatórias.");
        }
        this.regras = regras;
        this.quantidadePavimentos = gaiola.getQuantidadePavimentos();
        this.andarInicial = gaiola.getAndarAtual();
        this.controladorCabine = new ControladorCabine(regras, gaiola);
    }

    public synchronized boolean temGaiolaInstanciada() {
        return controladorCabine != null;
    }

    @Override
    public synchronized void requisitarElevador(int andar) {
        requisitarElevador(null, andar);
    }

    @Override
    public synchronized void requisitarElevador(String nomeUsuario, int andar) {
        registrarEscolhaDireta(nomeUsuario, andar);
    }

    @Override
    public synchronized void chamarElevador(int andar, DirecaoElevador direcao) {
        chamarElevador(null, andar, direcao);
    }

    @Override
    public synchronized void chamarElevador(String nomeUsuario, int andar,
            DirecaoElevador direcao) {
        registrarChamadaExterna(nomeUsuario, andar, direcao);
    }

    public boolean registrarEscolhaDireta(int andar) {
        return registrarEscolhaDireta(null, andar);
    }

    public synchronized boolean registrarEscolhaDireta(String nomeUsuario, int andar) {
        return garantirControladorCabine().registrar(nomeUsuario, andar, DirecaoElevador.PARADO);
    }

    public boolean registrarChamadaExterna(int andar, DirecaoElevador direcao) {
        return registrarChamadaExterna(null, andar, direcao);
    }

    public synchronized boolean registrarChamadaExterna(String nomeUsuario, int andar,
            DirecaoElevador direcao) {
        if (direcao == null || direcao == DirecaoElevador.PARADO) {
            return false;
        }
        return garantirControladorCabine().registrar(nomeUsuario, andar, direcao);
    }

    @Override
    public synchronized void abrirPorta() {
        RequisitarElevador servico = getServicoReal();
        if (servico != null) servico.abrirPorta();
    }

    @Override
    public synchronized void fecharPorta() {
        RequisitarElevador servico = getServicoReal();
        if (servico != null) servico.fecharPorta();
    }

    public RegrasElevador getRegras() { return regras; }
    public GaiolaElevador getGaiola() { return controladorCabine == null ? null : controladorCabine.getGaiola(); }
    public RequisitarElevador getServicoReal() {
        return controladorCabine == null ? null : controladorCabine.getServicoReal();
    }

    public synchronized void configurarServicoReal(RequisitarElevador novoServicoReal) {
        garantirControladorCabine().configurarServicoReal(novoServicoReal);
    }

    public List<RequisicaoElevador> getRequisicoes() {
        return controladorCabine == null ? new ArrayList<>() : controladorCabine.getRequisicoes();
    }

    public List<String> getHistoricoInteracoes() {
        return controladorCabine == null ? new ArrayList<>() : controladorCabine.getHistoricoInteracoes();
    }

    public String getUsuarioEmAtendimento() {
        return controladorCabine == null ? null : controladorCabine.getUsuarioEmAtendimento();
    }

    public Integer getAndarDestinoEmAtendimento() {
        return controladorCabine == null ? null : controladorCabine.getAndarDestinoEmAtendimento();
    }

    public synchronized boolean registrarRequisicaoElevador(RequisicaoElevador requisicao) {
        return garantirControladorCabine().registrar(requisicao);
    }

    public synchronized GaiolaElevador garantirGaiolaInstanciada() {
        return garantirControladorCabine().getGaiola();
    }

    public synchronized void atenderRequisicaoElevador(RequisicaoElevador requisicao) {
        garantirControladorCabine().atenderRequisicaoElevador(requisicao);
    }

    public synchronized void processarFilaPrioritaria() {
        garantirControladorCabine().processarFilaPrioritaria();
    }

    public synchronized void configurarMecanismoElevador(MecanismoElevador novoMecanismo) {
        garantirControladorCabine().configurarMecanismoElevador(novoMecanismo);
    }

    public MecanismoElevador getMecanismoElevador() {
        return garantirControladorCabine().getMecanismoElevador();
    }

    private synchronized ControladorCabine garantirControladorCabine() {
        if (controladorCabine == null) {
            controladorCabine = new ControladorCabine(regras, quantidadePavimentos, andarInicial);
        }
        return controladorCabine;
    }
}
