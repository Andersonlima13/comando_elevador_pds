package br.com.elevador.estado;

import br.com.elevador.dominio.GaiolaElevador;

public class ElevadorDescendo implements EstadoElevador {

    @Override
    public void subir(GaiolaElevador gaiola) {
        // TODO: validar a mudança de sentido para subida.
    }

    @Override
    public void descer(GaiolaElevador gaiola) {
        // TODO: fechar a porta e executar o deslocamento para baixo.
    }

    @Override
    public void estadoAtual(GaiolaElevador gaiola) {
        // TODO: informar que a gaiola está descendo.
    }
}
