package br.com.elevador.estado;

import br.com.elevador.dominio.GaiolaElevador;

public interface EstadoElevador {
    void subir(GaiolaElevador gaiola);

    void descer(GaiolaElevador gaiola);

    void estadoAtual(GaiolaElevador gaiola);
}
