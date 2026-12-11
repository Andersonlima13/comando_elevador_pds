package br.com.elevador.observador;

import br.com.elevador.dominio.EventoElevador;
import br.com.elevador.dominio.PortaElevador;
import java.util.ArrayList;
import java.util.List;

public class ObservadorPainel implements ObservadorElevador {
    private final List<ObservadorElevador> subscribers;
    private Integer ultimoAndar;
    private String ultimoEstado;
    private PortaElevador ultimaPorta;

    public ObservadorPainel() {
        subscribers = new ArrayList<>();
    }

    public void adicionarSubscriber(ObservadorElevador subscriber) {
        if (subscriber != null && !subscribers.contains(subscriber)) {
            subscribers.add(subscriber);
        }
    }

    public void removerSubscriber(ObservadorElevador subscriber) {
        subscribers.remove(subscriber);
    }

    @Override
    public void atualizarPainel(EventoElevador evento) {
        if (evento == null) {
            return;
        }
        Integer andarAtual = evento.getAndarAtual();
        String estadoAtual = evento.getEstado();
        PortaElevador portaAtual = evento.getPorta();

        boolean mudouAndar = ultimoAndar == null || !ultimoAndar.equals(andarAtual);
        boolean mudouEstado = ultimoEstado == null || ultimoEstado != estadoAtual;
        boolean mudouPorta = ultimaPorta == null || ultimaPorta != portaAtual;

        if (!mudouAndar && !mudouEstado && !mudouPorta) {
            return;
        }

        ultimoAndar = andarAtual;
        ultimoEstado = estadoAtual;
        ultimaPorta = portaAtual;

        for (ObservadorElevador subscriber : new ArrayList<>(subscribers)) {
            subscriber.atualizarPainel(evento);
        }
    }

    public Integer getUltimoAndar() {
        return ultimoAndar;
    }

    public String getUltimoEstado() {
        return ultimoEstado;
    }

    public PortaElevador getUltimaPorta() {
        return ultimaPorta;
    }
}
