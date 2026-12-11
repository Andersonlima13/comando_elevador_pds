package br.com.elevador.apresentacao;

import br.com.elevador.dominio.CentralComandos;
import br.com.elevador.dominio.DirecaoElevador;
import br.com.elevador.dominio.GaiolaElevador;
import br.com.elevador.dominio.RequisicaoElevador;
import br.com.elevador.dominio.RequisitarElevador;
import br.com.elevador.dominio.ServicoElevador;
import java.util.List;

public class PainelComandos implements RequisitarElevador {
    private final CentralComandos centralLegada;
    private final PainelNotificador painelNotificador;
    private final ServicoElevador servicoMovimento;

    public PainelComandos(GaiolaElevador gaiola, PainelNotificador painelNotificador) {
        if (gaiola == null || painelNotificador == null) {
            throw new IllegalArgumentException("Gaiola e painel notificador são obrigatórios.");
        }
        this.centralLegada = null;
        this.painelNotificador = painelNotificador;
        this.servicoMovimento = new ServicoElevador(gaiola);
    }

    public PainelComandos(CentralComandos central, PainelNotificador painelNotificador) {
        this(central, painelNotificador, null);
    }

    public PainelComandos(CentralComandos central, PainelNotificador painelNotificador, Integer andarAtual) {
        if (central == null) {
            throw new IllegalArgumentException("CentralComandos não pode ser nula.");
        }
        if (painelNotificador == null) {
            throw new IllegalArgumentException("PainelNotificador não pode ser nulo.");
        }
        this.centralLegada = central;
        this.painelNotificador = painelNotificador;
        this.servicoMovimento = new ServicoElevador(central.garantirGaiolaInstanciada());
        if (andarAtual != null) {
            painelNotificador.atualizarAndarAtual(andarAtual);
        }
    }

    public void escolherAndarDiretamente(Usuario usuario, int andar) {
        escolherAndarDiretamente(usuario,
                usuario == null ? painelNotificador.getAndarAtual() : usuario.getAndarAtual(),
                andar);
    }

    public void escolherAndarDiretamente(Usuario usuario,
            int andarAtual,
            int andarDesejado) {
        centralLegada.requisitarElevador(usuario == null ? null : usuario.getNome(),
                andarDesejado);
        processarFilaPrioritaria();
    }

    public void chamarElevador(Usuario usuario, int andar, DirecaoElevador direcao) {
        chamarElevador(usuario,
                usuario == null ? painelNotificador.getAndarAtual() : usuario.getAndarAtual(),
                andar,
                direcao);
    }

    public void chamarElevador(Usuario usuario,
            int andarAtual,
            int andarDesejado,
            DirecaoElevador direcao) {
        centralLegada.chamarElevador(usuario == null ? null : usuario.getNome(),
                andarDesejado, direcao);
        processarFilaPrioritaria();
    }

    @Override
    public void requisitarElevador(int andar) {
        servicoMovimento.requisitarElevador(andar);
    }

    @Override
    public void chamarElevador(int andar, DirecaoElevador direcao) {
        servicoMovimento.chamarElevador(andar, direcao);
    }

    @Override
    public void abrirPorta() {
        servicoMovimento.abrirPorta();
    }

    @Override
    public void fecharPorta() {
        servicoMovimento.fecharPorta();
    }

    public int getAndarAtual() {
        return painelNotificador.getAndarAtual();
    }

    public String getEstadoAtual() {
        return painelNotificador.getEstadoAtual();
    }

    public String getDirecaoMovimento() {
        return painelNotificador.getDirecaoMovimento();
    }

    public String getPortaAtual() {
        return painelNotificador.getPortaAtual();
    }

    public PainelNotificador getPainelNotificador() {
        return painelNotificador;
    }

    public List<RequisicaoElevador> getFila() {
        return centralLegada == null ? List.of() : centralLegada.getRequisicoes();
    }

    public synchronized void processarFilaPrioritaria() {
        if (centralLegada != null) {
            centralLegada.processarFilaPrioritaria();
        }
    }
}
