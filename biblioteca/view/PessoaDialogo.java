package br.com.biblioteca.view;

import br.com.biblioteca.dao.PessoaDAO;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Funcionario;
import br.com.biblioteca.model.Leitor;
import br.com.biblioteca.model.Pessoa;

import javax.swing.JCheckBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/** Cadastro e edição de leitor ou funcionário. */
public class PessoaDialogo extends Dialogo {
    private final PessoaDAO dao = new PessoaDAO();
    private final boolean funcionario;
    private final Pessoa existente;

    private final JTextField nome = Componentes.campo("Nome completo");
    private final JTextField cpf = Componentes.campo("Somente números");
    private final JTextField email = Componentes.campo("nome@dominio.com");
    private final JSpinner limite = new JSpinner(new SpinnerNumberModel(3, 1, 20, 1));
    private final JTextField matricula = Componentes.campo("Ex.: F-1024");
    private final JTextField cargo = Componentes.campo("Ex.: Bibliotecário");
    private final JCheckBox ativo = new JCheckBox("Cadastro ativo (aparece nos empréstimos e reservas)", true);

    public PessoaDialogo(Window dono, boolean funcionario, Pessoa existente) {
        super(dono,
                (existente == null ? "Novo " : "Editar ") + (funcionario ? "funcionário" : "leitor"),
                existente == null ? "Preencha os dados do cadastro." : "Altere o que for preciso e salve.",
                existente == null ? "Cadastrar" : "Salvar alterações");
        this.funcionario = funcionario;
        this.existente = existente;

        List<javax.swing.JComponent> linhas = new ArrayList<>();
        linhas.add(linha("Nome", nome));
        linhas.add(linha("CPF", cpf));
        linhas.add(linha("E-mail", email));
        if (funcionario) {
            linhas.add(linha("Matrícula", matricula));
            linhas.add(linha("Cargo", cargo));
        } else {
            linhas.add(linha("Limite de empréstimos ao mesmo tempo", limite));
        }
        if (existente != null) {
            linhas.add(ativo);
        }

        if (existente != null) {
            nome.setText(existente.getNome());
            cpf.setText(existente.getCpf());
            email.setText(existente.getEmail());
            ativo.setSelected(existente.isAtivo());
            if (existente instanceof Leitor l) {
                limite.setValue(l.getLimiteEmprestimos());
            }
            if (existente instanceof Funcionario f) {
                matricula.setText(f.getMatricula());
                cargo.setText(f.getCargo());
            }
        }
        montar(formulario(linhas.toArray(new javax.swing.JComponent[0])));
    }

    @Override
    protected void salvar() throws Exception {
        if (existente == null) {
            Pessoa nova = funcionario
                    ? new Funcionario(null, nome.getText(), cpf.getText(), email.getText(), true,
                    matricula.getText(), cargo.getText())
                    : new Leitor(null, nome.getText(), cpf.getText(), email.getText(), true, (Integer) limite.getValue());
            dao.salvar(nova);
            return;
        }
        // Edita uma cópia recém-lida do banco: se algum campo for inválido, nada fica pela metade.
        Pessoa atual = dao.buscarPorId(existente.getId());
        if (atual == null) {
            throw new RegraNegocioException("Este cadastro não existe mais.");
        }
        atual.setNome(nome.getText());
        atual.setCpf(cpf.getText());
        atual.setEmail(email.getText());
        atual.setAtivo(ativo.isSelected());
        if (atual instanceof Leitor l) {
            l.setLimiteEmprestimos((Integer) limite.getValue());
        }
        if (atual instanceof Funcionario f) {
            f.setMatricula(matricula.getText());
            f.setCargo(cargo.getText());
        }
        dao.atualizar(atual);
    }
}
