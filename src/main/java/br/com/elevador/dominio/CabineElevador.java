package br.com.elevador.dominio;

public class CabineElevador extends GaiolaElevador {

    public CabineElevador(Integer quantidadePavimentos) {
        super(quantidadePavimentos);
    }

    @Override
    public void subir(GaiolaElevador gaiola) {
        super.subir(gaiola);
    }

    @Override
    public void descer(GaiolaElevador gaiola) {
        super.descer(gaiola);
    }

    @Override
    public void estadoAtual(GaiolaElevador gaiola) {
        super.estadoAtual(gaiola);
    }
}
