package br.com.elevador.dominio;

/**
 * Executor interno da movimentação física da gaiola. O serviço real exposto
 * ao proxy é o PainelComandos, que delega aqui somente o deslocamento.
 */
public class ServicoElevador {
    private final GaiolaElevador gaiola;

    public ServicoElevador(GaiolaElevador gaiola) {
        if (gaiola == null) {
            throw new IllegalArgumentException("GaiolaElevador não pode ser nula.");
        }
        this.gaiola = gaiola;
    }

    public void requisitarElevador(int andarSolicitado) {
        RegrasElevador.getInstance().validarAndar(
                andarSolicitado, gaiola.getQuantidadePavimentos() - 1);

        if (andarSolicitado == gaiola.getAndarAtual()) {
            gaiola.mudarEstado(gaiola.getEstadoParado());
            gaiola.setPorta(PortaElevador.ABERTA);
            return;
        }

        gaiola.setPorta(PortaElevador.FECHADA);

        if (andarSolicitado > gaiola.getAndarAtual()) {
            gaiola.mudarEstado(gaiola.getEstadoSubindo());
            while (gaiola.getAndarAtual() < andarSolicitado) {
                gaiola.setAndarAtual(gaiola.getAndarAtual() + 1);
            }
        } else {
            gaiola.mudarEstado(gaiola.getEstadoDescendo());
            while (gaiola.getAndarAtual() > andarSolicitado) {
                gaiola.setAndarAtual(gaiola.getAndarAtual() - 1);
            }
        }

        gaiola.mudarEstado(gaiola.getEstadoParado());
        gaiola.setPorta(PortaElevador.ABERTA);
    }

    public void chamarElevador(int andarSolicitado, DirecaoElevador direcaoSolicitada) {
        RegrasElevador.getInstance().validarAndar(
                andarSolicitado, gaiola.getQuantidadePavimentos() - 1);

        if (direcaoSolicitada != DirecaoElevador.SUBINDO
                && direcaoSolicitada != DirecaoElevador.DESCENDO) {
            return;
        }

        requisitarElevador(andarSolicitado);
    }

    public void abrirPorta() {
        gaiola.setPorta(PortaElevador.ABERTA);
    }

    public void fecharPorta() {
        gaiola.setPorta(PortaElevador.FECHADA);
    }
}
