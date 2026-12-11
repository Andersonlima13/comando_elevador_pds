package br.com.elevador.estado;

import br.com.elevador.dominio.GaiolaElevador;

public class ElevadorParado implements EstadoElevador {

    @Override
    public void subir(GaiolaElevador gaiola) {
        // TODO: implementar transição do estado parado para subida.
    }

    @Override
    public void descer(GaiolaElevador gaiola) {
        // TODO: implementar transição do estado parado para descida.
    }

    @Override
    public void estadoAtual(GaiolaElevador gaiola) {
        // TODO: informar que a gaiola está parada.
    }
}
