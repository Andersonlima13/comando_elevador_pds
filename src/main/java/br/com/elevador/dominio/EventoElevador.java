package br.com.elevador.dominio;

/**
 * Fotografia imutável do estado publicado pela gaiola aos seus observadores.
 */
public final class EventoElevador {
    private final int andarAtual;
    private final String estado;
    private final PortaElevador porta;
    private final DirecaoElevador direcao;
    private final String usuarioEmAtendimento;
    private final Integer andarDestino;

    public EventoElevador(int andarAtual, String estado, PortaElevador porta,
            DirecaoElevador direcao, String usuarioEmAtendimento,
            Integer andarDestino) {
        this.andarAtual = andarAtual;
        this.estado = estado;
        this.porta = porta;
        this.direcao = direcao;
        this.usuarioEmAtendimento = usuarioEmAtendimento;
        this.andarDestino = andarDestino;
    }

    public int getAndarAtual() { return andarAtual; }
    public String getEstado() { return estado; }
    public PortaElevador getPorta() { return porta; }
    public DirecaoElevador getDirecao() { return direcao; }
    public String getUsuarioEmAtendimento() { return usuarioEmAtendimento; }
    public Integer getAndarDestino() { return andarDestino; }
}
