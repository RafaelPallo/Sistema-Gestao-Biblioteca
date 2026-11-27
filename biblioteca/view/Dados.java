package br.com.biblioteca.view;

import br.com.biblioteca.dao.EmprestimoDAO;
import br.com.biblioteca.dao.ObraDAO;
import br.com.biblioteca.dao.PessoaDAO;
import br.com.biblioteca.dao.ReservaDAO;
import br.com.biblioteca.exception.PersistenciaException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Emprestimo;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Pessoa;
import br.com.biblioteca.model.Reserva;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Retrato dos dados carregado uma vez por atualização e compartilhado por todas as telas. */
public final class Dados {
    public final List<Obra> obras = new ArrayList<>();
    public final List<Leitor> leitores = new ArrayList<>();
    public final List<Funcionario> funcionarios = new ArrayList<>();
    public final List<Emprestimo> emprestimos = new ArrayList<>();
    public final List<Reserva> reservas = new ArrayList<>();
    private final Map<Integer, Obra> obraPorCopiaId = new HashMap<>();
    private final Map<Integer, Integer> emprestimosAbertosPorLeitor = new HashMap<>();

    public static Dados carregar() throws PersistenciaException {
        Dados d = new Dados();
        d.obras.addAll(new ObraDAO().listarTodos());
        for (Obra o : d.obras) {
            for (Copia c : o.getCopias()) {
                d.obraPorCopiaId.put(c.getId(), o);
            }
        }
        for (Pessoa p : new PessoaDAO().listarTodos()) {
            if (p instanceof Leitor l) {
                d.leitores.add(l);
            } else if (p instanceof Funcionario f) {
                d.funcionarios.add(f);
            }
        }
        d.emprestimos.addAll(new EmprestimoDAO().listarTodos());
        for (Emprestimo e : d.emprestimos) {
            if (e.isAtivo() && e.getLeitor() != null) {
                d.emprestimosAbertosPorLeitor.merge(e.getLeitor().getId(), 1, Integer::sum);
            }
        }
        d.reservas.addAll(new ReservaDAO().listarTodas());
        return d;
    }

    public Obra obraDaCopia(Copia copia) {
        return copia == null ? null : obraPorCopiaId.get(copia.getId());
    }

    public int emprestimosAbertos(Leitor leitor) {
        return emprestimosAbertosPorLeitor.getOrDefault(leitor.getId(), 0);
    }
}
