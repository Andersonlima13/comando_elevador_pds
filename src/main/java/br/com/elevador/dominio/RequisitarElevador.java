package br.com.elevador.dominio;

public interface RequisitarElevador {
    void chamarElevador(int andar, DirecaoElevador direcao);

    default void chamarElevador(String nomeUsuario, int andar,
            DirecaoElevador direcao) {
        chamarElevador(andar, direcao);
    }

    void requisitarElevador(int andar);

    default void requisitarElevador(String nomeUsuario, int andar) {
        requisitarElevador(andar);
    }

    void abrirPorta();

    void fecharPorta();
}
