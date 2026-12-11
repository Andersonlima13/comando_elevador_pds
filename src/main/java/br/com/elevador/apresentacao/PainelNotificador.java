package br.com.elevador.apresentacao;

import br.com.elevador.dominio.EventoElevador;
import br.com.elevador.dominio.RequisicaoElevador;
import br.com.elevador.observador.ObservadorElevador;
import java.util.List;

public class PainelNotificador implements ObservadorElevador {
    private int andarAtual;
    private String estadoAtual;
    private String portaAtual;
    private String direcaoMovimento;
    private Integer ultimoAndarNotificado;
    private Integer ultimoDestinoNotificado;
    private boolean destinoNotificado;

    public PainelNotificador() {
    }

    /** Mantido para compatibilidade; o painel não depende mais da central. */
    public PainelNotificador(Object dependenciaLegada) {
        this();
    }

    @Override
    public void atualizarPainel(EventoElevador evento) {
        if (evento == null) {
            return;
        }

        andarAtual = evento.getAndarAtual();
        estadoAtual = evento.getEstado();
        portaAtual = evento.getPorta().name();
        direcaoMovimento = evento.getDirecao().name();

        Integer destino = evento.getAndarDestino();
        if (destino != null && (ultimoDestinoNotificado == null
                || !ultimoDestinoNotificado.equals(destino))) {
            ultimoDestinoNotificado = destino;
            destinoNotificado = false;
        }

        if (destino != null && andarAtual == destino && "ABERTA".equals(portaAtual)
                && "PARADO".equals(direcaoMovimento)) {
            destinoNotificado = true;
        }

        ultimoAndarNotificado = andarAtual;
    }

    public void atualizarAndarAtual(Integer andarAtual) {
        if (andarAtual != null) {
            this.andarAtual = andarAtual;
        }
    }

    public int getAndarAtual() {
        return andarAtual;
    }

    public String getEstadoAtual() {
        return estadoAtual;
    }

    public String getPortaAtual() {
        return portaAtual;
    }

    public String getDirecaoMovimento() {
        return direcaoMovimento;
    }

    public List<RequisicaoElevador> getFila() {
        return List.of();
    }

    @Override
    public String toString() {
        return "andar=" + andarAtual
                + ", estado=" + estadoAtual
                + ", porta=" + portaAtual
                + ", direcao=" + direcaoMovimento
                + ", fila=" + getFila();
    }
}
