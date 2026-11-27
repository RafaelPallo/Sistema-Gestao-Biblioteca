package br.com.biblioteca.view;

import br.com.biblioteca.dao.CopiaDAO;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Copia;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.StatusCopia;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Cadastro e edição de uma cópia (exemplar físico) de uma obra. */
public class CopiaDialogo extends Dialogo {
    private final CopiaDAO dao = new CopiaDAO();
    private final Obra obra;
    private final Copia existente;
    private final JTextField tombamento = Componentes.campo("Código de tombamento");
    private final JComboBox<StatusCopia> status = new JComboBox<>(new StatusCopia[]{
            StatusCopia.DISPONIVEL, StatusCopia.DANIFICADA});

    public CopiaDialogo(Window dono, Obra obra, Copia existente) {
        super(dono, existente == null ? "Nova cópia" : "Editar cópia", obra.getTitulo(),
                existente == null ? "Cadastrar" : "Salvar alterações");
        this.obra = obra;
        this.existente = existente;

        List<javax.swing.JComponent> linhas = new ArrayList<>();
        linhas.add(linha("Código de tombamento", tombamento));
        if (existente != null) {
            tombamento.setText(existente.getCodigoTombamento());
            if (existente.getStatus().isControladoPeloSistema()) {
                javax.swing.JLabel aviso = new Rotulo("Esta cópia está " + existente.getStatus().getRotulo().toLowerCase()
                        + ". O status muda sozinho quando o empréstimo ou a reserva termina.", Rotulo.Estilo.SUAVE);
                linhas.add(aviso);
            } else {
                status.setSelectedItem(existente.getStatus());
                status.setRenderer(new javax.swing.DefaultListCellRenderer() {
                    @Override
                    public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i,
                                                                           boolean s, boolean f) {
                        return super.getListCellRendererComponent(l, v instanceof StatusCopia sc ? sc.getRotulo() : v, i, s, f);
                    }
                });
                linhas.add(linha("Status", status));
            }
        }
        montar(formulario(linhas.toArray(new javax.swing.JComponent[0])));
    }

    @Override
    protected void salvar() throws Exception {
        if (existente == null) {
            dao.salvar(new Copia(null, obra.getId(), tombamento.getText(), StatusCopia.DISPONIVEL));
            return;
        }
        Copia atual = dao.buscarPorId(existente.getId());
        if (atual == null) {
            throw new RegraNegocioException("Esta cópia não existe mais.");
        }
        atual.setCodigoTombamento(tombamento.getText());
        if (!atual.getStatus().isControladoPeloSistema()) {
            atual.setStatus((StatusCopia) status.getSelectedItem());
        }
        dao.atualizar(atual);
    }
}
