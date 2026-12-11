package br.com.elevador.dominio;

import br.com.elevador.estado.ElevadorDescendo;
import br.com.elevador.estado.ElevadorParado;
import br.com.elevador.estado.ElevadorSubindo;
import br.com.elevador.estado.EstadoElevador;
import br.com.elevador.observador.ObservadorElevador;
import java.util.ArrayList;
import java.util.List;


// proxima classe a ser mechida -- implementar os observadores aqui talvez nao seja necessario
// assim como os estados de um elevador

public abstract class GaiolaElevador implements EstadoElevador {
    protected final int quantidadePavimentos;
    protected int andarAtual;
    protected PortaElevador porta;
    protected EstadoElevador estadoAtual;

    protected final ElevadorParado estadoParado;
    protected final ElevadorSubindo estadoSubindo;
    protected final ElevadorDescendo estadoDescendo;
    private final List<ObservadorElevador> observadores;
    private String usuarioEmAtendimento;
    private Integer andarDestinoEmAtendimento;

    protected GaiolaElevador(Integer quantidadePavimentos) {
        RegrasElevador regras = RegrasElevador.getInstance();
        regras.validarQuantidadePavimentos(quantidadePavimentos);

        this.quantidadePavimentos = quantidadePavimentos;
        regras.validarAndar(0, this.quantidadePavimentos - 1);

        this.andarAtual = 0;
        this.porta = PortaElevador.ABERTA;
        this.estadoParado = new ElevadorParado();
        this.estadoSubindo = new ElevadorSubindo();
        this.estadoDescendo = new ElevadorDescendo();
        this.estadoAtual = estadoParado;
        this.observadores = new ArrayList<>();
        this.usuarioEmAtendimento = null;
        this.andarDestinoEmAtendimento = null;
    }

    public void mudarEstado(EstadoElevador novoEstado) {
        if (novoEstado == null) {
            throw new IllegalArgumentException("O novo estado não pode ser nulo.");
        }
        this.estadoAtual = novoEstado;
        notificarObservadores();
    }

    @Override
    public void subir(GaiolaElevador gaiola) {
        if (gaiola != this) {
            throw new IllegalArgumentException("A ação deve ser executada pela própria gaiola.");
        }
        if (andarAtual >= quantidadePavimentos - 1) {
            throw new IllegalStateException("O elevador já está no último andar.");
        }
        mudarEstado(estadoSubindo);
    }

    @Override
    public void descer(GaiolaElevador gaiola) {
        if (gaiola != this) {
            throw new IllegalArgumentException("A ação deve ser executada pela própria gaiola.");
        }
        if (andarAtual <= 0) {
            throw new IllegalStateException("O elevador já está no térreo.");
        }
        mudarEstado(estadoDescendo);
    }

    @Override
    public void estadoAtual(GaiolaElevador gaiola) {
        if (gaiola != this) {
            throw new IllegalArgumentException("A ação deve ser executada pela própria gaiola.");
        }
        notificarObservadores();
    }

    public void setPorta(PortaElevador novaPorta) {
        if (novaPorta == null) {
            throw new IllegalArgumentException("Porta não pode ser nula.");
        }
        if ((estadoAtual == estadoSubindo || estadoAtual == estadoDescendo)
                && novaPorta == PortaElevador.ABERTA) {
            return;
        }
        porta = novaPorta;
        notificarObservadores();
    }

    public void setAndarAtual(int andar) {
        if (!RegrasElevador.getInstance().validarAndar(andar, quantidadePavimentos - 1)) {
            return;
        }
        andarAtual = andar;
        notificarObservadores();
    }

    public void configurarAtendimento(String usuario, Integer andarDestino) {
        this.usuarioEmAtendimento = usuario;
        this.andarDestinoEmAtendimento = andarDestino;
    }



    public int getQuantidadePavimentos() {
        return quantidadePavimentos;
    }

    public int getAndarAtual() {
        return andarAtual;
    }

    public PortaElevador getPorta() {
        return porta;
    }

    public boolean isPortaAberta() {
        return porta == PortaElevador.ABERTA;
    }

    public EstadoElevador getEstadoAtual() {
        return estadoAtual;
    }

    public ElevadorParado getEstadoParado() {
        return estadoParado;
    }

    public ElevadorSubindo getEstadoSubindo() {
        return estadoSubindo;
    }

    public ElevadorDescendo getEstadoDescendo() {
        return estadoDescendo;
    }

    public void adicionarObservador(ObservadorElevador observador) {
        if (observador != null && !observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    public void removerObservador(ObservadorElevador observador) {
        observadores.remove(observador);
    }

    private void notificarObservadores() {
        EventoElevador evento = new EventoElevador(andarAtual,
                estadoAtual.getClass().getSimpleName(), porta, direcaoAtual(),
                usuarioEmAtendimento, andarDestinoEmAtendimento);
        for (ObservadorElevador observador : new ArrayList<>(observadores)) {
            observador.atualizarPainel(evento);
        }
    }

    private DirecaoElevador direcaoAtual() {
        if (estadoAtual == estadoSubindo) {
            return DirecaoElevador.SUBINDO;
        }
        if (estadoAtual == estadoDescendo) {
            return DirecaoElevador.DESCENDO;
        }
        return DirecaoElevador.PARADO;
    }
}
