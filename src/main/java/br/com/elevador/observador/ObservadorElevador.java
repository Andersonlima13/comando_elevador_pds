package br.com.elevador.observador;

import br.com.elevador.dominio.EventoElevador;

public interface ObservadorElevador {
    void atualizarPainel(EventoElevador evento);
}
