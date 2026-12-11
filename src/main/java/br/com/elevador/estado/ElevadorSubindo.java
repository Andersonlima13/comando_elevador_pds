package br.com.elevador.estado;

import br.com.elevador.dominio.GaiolaElevador;

public class ElevadorSubindo implements EstadoElevador {

    @Override
    public void subir(GaiolaElevador gaiola) {
        if (gaiola.getAndarAtual() < gaiola.getQuantidadePavimentos() - 1) {
            System.out.println("Elevador subindo para o próximo andar.");
        } else {
            throw new IllegalStateException("O elevador já está no último andar. Não é possível subir.");
        }

    }

    @Override
    public void descer(GaiolaElevador gaiola) {
        // TODO: validar a mudança de sentido para descida.
    }

    @Override
    public void estadoAtual(GaiolaElevador gaiola) {
        // TODO: informar que a gaiola está subindo.
    }
}
