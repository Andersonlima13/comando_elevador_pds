package br.com.elevador.dominio;

import java.util.concurrent.atomic.AtomicLong;

public class RequisicaoElevador {
    private static final AtomicLong SEQUENCIA = new AtomicLong(1);

    private final long id;
    private final GaiolaElevador cabineElevador;
    private final String nomeUsuario;
    private final int andarAtual;
    private final int andarDesejado;
    private final DirecaoElevador direcao;
    private final boolean deslocamentoExtremo;

    public RequisicaoElevador(GaiolaElevador cabineElevador,
                              String nomeUsuario,
                              int andarAtual,
                              int andarDesejado,
                              DirecaoElevador direcao) {
        this(cabineElevador, nomeUsuario, andarAtual, andarDesejado, direcao, false);
    }

    private RequisicaoElevador(GaiolaElevador cabineElevador,
                               String nomeUsuario,
                               int andarAtual,
                               int andarDesejado,
                               DirecaoElevador direcao,
                               boolean deslocamentoExtremo) {
        this.id = SEQUENCIA.getAndIncrement();
        this.cabineElevador = cabineElevador;
        this.nomeUsuario = nomeUsuario;
        this.andarAtual = andarAtual;
        this.andarDesejado = andarDesejado;
        this.direcao = direcao == null ? DirecaoElevador.PARADO : direcao;
        this.deslocamentoExtremo = deslocamentoExtremo;
    }

    public static RequisicaoElevador deslocamentoExtremo(int andarExtremo) {
        return new RequisicaoElevador(null, null, andarExtremo, andarExtremo,
                DirecaoElevador.PARADO, true);
    }

    public RequisicaoElevador(int andarDesejado, DirecaoElevador direcao) {
        this(null, null, 0, andarDesejado, direcao);
    }

    public RequisicaoElevador(int andarDesejado,
                              DirecaoElevador direcao,
                              String nomeUsuario) {
        this(null, nomeUsuario, 0, andarDesejado, direcao);
    }

    public long getId() {
        return id;
    }

    public GaiolaElevador getCabineElevador() {
        return cabineElevador;
    }

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public int getAndarAtual() {
        return andarAtual;
    }

    public int getAndarDesejado() {
        return andarDesejado;
    }

    public int getAndar() {
        return andarDesejado;
    }

    public DirecaoElevador getDirecao() {
        return direcao;
    }

    public boolean isDeslocamentoExtremo() {
        return deslocamentoExtremo;
    }

    @Override
    public String toString() {
        return "id=" + id
                + ", usuario=" + nomeUsuario
                + ", andarAtual=" + andarAtual
                + ", andarDesejado=" + andarDesejado
                + ", direcao=" + direcao;
    }
}
