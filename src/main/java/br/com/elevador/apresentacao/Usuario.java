package br.com.elevador.apresentacao;

public class Usuario {
    private final int id;
    private final String nome;
    private final int andarAtual;

    public Usuario(int id, String nome, int andarAtual) {
        this.id = id;
        this.nome = nome;
        this.andarAtual = andarAtual;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public int getAndarAtual() {
        return andarAtual;
    }
}
