package br.com.biblioteca.view;

import br.com.biblioteca.dao.EmprestimoDAO;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Emprestimo;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Reserva;
import br.com.biblioteca.model.StatusCopia;
import br.com.biblioteca.model.StatusReserva;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Novo empréstimo: escolhe o leitor e a cópia com busca. */
public class EmprestimoDialogo extends Dialogo {
    private record ItemLeitor(Leitor leitor, int abertos, int atrasados) {
    }

    private record ItemCopia(Obra obra, Copia copia, Reserva pronta) {
    }

    private final EmprestimoDAO dao = new EmprestimoDAO();
    private final Funcionario atendente;
    private final ListaFiltravel<ItemLeitor> listaLeitores;
    private final ListaFiltravel<ItemCopia> listaCopias;
    private String mensagemSucesso = "Empréstimo registrado.";
    private final JLabel resumo = new Rotulo("Escolha o leitor e a cópia para ver a data de devolução.", Rotulo.Estilo.SUAVE);

    public EmprestimoDialogo(Window dono, Dados dados, Funcionario atendente) {
        super(dono, "Novo empréstimo", "Atendente: " + atendente.getNome(), "Confirmar empréstimo");
        this.atendente = atendente;

        LocalDate hoje = LocalDate.now();
        List<ItemLeitor> leitores = new ArrayList<>();
        for (Leitor l : dados.leitores) {
            if (!l.isAtivo()) {
                continue;
            }
            int atrasados = (int) dados.emprestimos.stream()
                    .filter(e -> e.getLeitor() != null && e.getLeitor().getId().equals(l.getId()) && e.isAtrasado(hoje))
                    .count();
            leitores.add(new ItemLeitor(l, dados.emprestimosAbertos(l), atrasados));
        }

        Map<Integer, Reserva> prontaPorCopia = new HashMap<>();
        for (Reserva r : dados.reservas) {
            if (r.getStatus() == StatusReserva.PRONTA && r.getCopia() != null) {
                prontaPorCopia.put(r.getCopia().getId(), r);
            }
        }
        List<ItemCopia> copias = new ArrayList<>();
        for (Obra o : dados.obras) {
            for (Copia c : o.getCopias()) {
                if (c.getStatus() == StatusCopia.DISPONIVEL || c.getStatus() == StatusCopia.RESERVADA) {
                    copias.add(new ItemCopia(o, c, prontaPorCopia.get(c.getId())));
                }
            }
        }

        listaLeitores = new ListaFiltravel<>("Buscar leitor por nome ou CPF",
                i -> i.leitor().getNome(),
                i -> "CPF " + i.leitor().getCpf() + "  ·  " + i.abertos() + " de " + i.leitor().getLimiteEmprestimos()
                        + " empréstimos" + (i.atrasados() > 0 ? "  ·  " + i.atrasados() + " em atraso" : ""));
        listaCopias = new ListaFiltravel<>("Buscar obra, autor ou tombamento",
                i -> i.obra().getTitulo(),
                i -> "Cópia " + i.copia().getCodigoTombamento() + "  ·  "
                        + (i.pronta() != null ? "Reservada para " + i.pronta().getLeitor().getNome() : "Disponível"));
        listaLeitores.definirItens(leitores);
        listaCopias.definirItens(copias);
        listaCopias.setFiltroExtra(this::copiaVisivel);

        listaLeitores.aoSelecionar(i -> {
            listaCopias.setFiltroExtra(this::copiaVisivel);
            atualizarResumo();
        });
        listaCopias.aoSelecionar(i -> atualizarResumo());

        JPanel esquerda = secao("1. Quem vai levar", listaLeitores);
        JPanel direita = secao("2. Qual cópia", listaCopias);
        JPanel colunas = new JPanel(new GridLayout(1, 2, 20, 0));
        colunas.setOpaque(false);
        colunas.add(esquerda);
        colunas.add(direita);

        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.add(colunas, BorderLayout.CENTER);
        centro.add(resumo, BorderLayout.SOUTH);
        centro.setPreferredSize(new Dimension(860, 460));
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

    /** Cópia reservada só aparece para o leitor para quem foi separada. */
    private boolean copiaVisivel(ItemCopia item) {
        if (item.copia().getStatus() == StatusCopia.DISPONIVEL) {
            return true;
        }
        ItemLeitor escolhido = listaLeitores.getSelecionado();
        return escolhido != null && item.pronta() != null
                && item.pronta().getLeitor().getId().equals(escolhido.leitor().getId());
    }

    private void atualizarResumo() {
        ItemLeitor l = listaLeitores.getSelecionado();
        ItemCopia c = listaCopias.getSelecionado();
        if (l == null || c == null) {
            resumo.setText("Escolha o leitor e a cópia para ver a data de devolução.");
            return;
        }
        int prazo = Math.min(l.leitor().calcularPrazoDias(), c.obra().getPrazoPadraoDias());
        resumo.setText(l.leitor().getNome() + " leva \"" + c.obra().getTitulo() + "\" e devolve até "
                + Texto.data(LocalDate.now().plusDays(prazo)) + " (" + Texto.dias(prazo) + ").");
    }

    @Override
    protected void salvar() throws Exception {
        ItemLeitor l = listaLeitores.getSelecionado();
        ItemCopia c = listaCopias.getSelecionado();
        if (l == null) {
            throw new RegraNegocioException("Escolha o leitor.");
        }
        if (c == null) {
            throw new RegraNegocioException("Escolha a cópia que será emprestada.");
        }
        Emprestimo e = dao.registrarEmprestimo(l.leitor(), c.copia(), atendente);
        mensagemSucesso = "Empréstimo registrado. Devolução até " + Texto.data(e.getDataPrevista()) + ".";
    }
}
