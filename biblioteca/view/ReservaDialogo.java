package br.com.biblioteca.view;

import br.com.biblioteca.dao.ReservaDAO;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.StatusCopia;
import br.com.biblioteca.model.StatusReserva;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Nova reserva: só para obras que estão sem cópia disponível. */
public class ReservaDialogo extends Dialogo {
    private record ItemObra(Obra obra, int emCirculacao, int naFila) {
    }

    private final ReservaDAO dao = new ReservaDAO();
    private String mensagemSucesso = "Reserva registrada.";
    private final ListaFiltravel<Leitor> listaLeitores;
    private final ListaFiltravel<ItemObra> listaObras;

    public ReservaDialogo(Window dono, Dados dados) {
        super(dono, "Nova reserva", "Só aparecem obras sem cópia disponível no momento.", "Reservar");

        List<Leitor> leitores = new ArrayList<>();
        for (Leitor l : dados.leitores) {
            if (l.isAtivo()) {
                leitores.add(l);
            }
        }
        List<ItemObra> obras = new ArrayList<>();
        for (Obra o : dados.obras) {
            boolean temDisponivel = o.getCopias().stream().anyMatch(c -> c.getStatus() == StatusCopia.DISPONIVEL);
            int emCirculacao = (int) o.getCopias().stream().filter(c -> c.getStatus() != StatusCopia.DANIFICADA).count();
            if (!temDisponivel && emCirculacao > 0) {
                int fila = (int) dados.reservas.stream()
                        .filter(r -> r.getStatus() == StatusReserva.ATIVA && r.getObra() != null
                                && r.getObra().getId().equals(o.getId()))
                        .count();
                obras.add(new ItemObra(o, emCirculacao, fila));
            }
        }

        listaLeitores = new ListaFiltravel<>("Buscar leitor por nome ou CPF",
                Leitor::getNome, l -> "CPF " + l.getCpf());
        listaObras = new ListaFiltravel<>("Buscar obra ou autor",
                i -> i.obra().getTitulo(),
                i -> i.obra().getAutor() + "  ·  " + i.emCirculacao() + (i.emCirculacao() == 1 ? " cópia" : " cópias")
                        + "  ·  " + (i.naFila() == 0 ? "sem fila" : i.naFila() + " na fila"));
        listaLeitores.definirItens(leitores);
        listaObras.definirItens(obras);

        JPanel colunas = new JPanel(new GridLayout(1, 2, 20, 0));
        colunas.setOpaque(false);
        colunas.add(secao("1. Quem reserva", listaLeitores));
        colunas.add(secao("2. Qual obra", listaObras));
        JPanel centro = new JPanel(new BorderLayout());
        centro.add(colunas, BorderLayout.CENTER);
        centro.setPreferredSize(new Dimension(860, 430));
        montar(centro);
    }

    public String getMensagemSucesso() {
        return mensagemSucesso;
    }

    private static JPanel secao(String titulo, ListaFiltravel<?> lista) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(new Rotulo(titulo, Rotulo.Estilo.CAMPO), BorderLayout.NORTH);
        p.add(lista, BorderLayout.CENTER);
        return p;
    }

    @Override
    protected void salvar() throws Exception {
        Leitor l = listaLeitores.getSelecionado();
        ItemObra o = listaObras.getSelecionado();
        if (l == null) {
            throw new RegraNegocioException("Escolha o leitor.");
        }
        if (o == null) {
            throw new RegraNegocioException("Escolha a obra.");
        }
        dao.criarReserva(l, o.obra());
        mensagemSucesso = "Reserva registrada para " + l.getNome() + ".";
    }
}
