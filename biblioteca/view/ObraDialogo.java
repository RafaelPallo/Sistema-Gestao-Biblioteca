package br.com.biblioteca.view;

import br.com.biblioteca.dao.ObraDAO;
import br.com.biblioteca.exception.RegraNegocioException;
import br.com.biblioteca.model.Livro;
import br.com.biblioteca.model.Obra;
import br.com.biblioteca.model.Periodico;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Cadastro e edição de obra (livro ou periódico), com escolha de capa. */
public class ObraDialogo extends Dialogo {
    private static final int LARGURA_CAPA = 140;
    private static final int ALTURA_CAPA = 200;

    private final ObraDAO dao = new ObraDAO();
    private final Obra existente;
    private Obra salva;

    private final JComboBox<String> tipo = new JComboBox<>(new String[]{"Livro", "Periódico"});
    private final JTextField titulo = Componentes.campo("Título da obra");
    private final JTextField autor = Componentes.campo("Autor ou editora");
    private final JTextField isbn = Componentes.campo("Opcional");
    private final JTextField edicao = Componentes.campo("Ex.: 2ª edição, nº 45");
    private final JLabel preview = new JLabel();
    private String caminhoCapa = "";
    private File novoArquivo;

    public ObraDialogo(Window dono, Obra existente) {
        super(dono, existente == null ? "Nova obra" : "Editar obra",
                existente == null ? "Cadastre o livro ou periódico. As cópias são adicionadas depois." : existente.getTitulo(),
                existente == null ? "Cadastrar" : "Salvar alterações");
        this.existente = existente;

        if (existente != null) {
            tipo.setSelectedIndex("PERIODICO".equals(existente.getTipoObra()) ? 1 : 0);
            tipo.setEnabled(false);
            titulo.setText(existente.getTitulo());
            autor.setText(existente.getAutor());
            isbn.setText(existente.getIsbn());
            edicao.setText(existente.getEdicao());
            caminhoCapa = existente.getCaminhoCapa() == null ? "" : existente.getCaminhoCapa();
        }

        JButton escolher = Componentes.botaoSecundario("Escolher capa");
        escolher.addActionListener(e -> escolherCapa());
        JButton remover = Componentes.botaoSecundario("Remover");
        remover.addActionListener(e -> {
            novoArquivo = null;
            caminhoCapa = "";
            atualizarPreview();
        });
        preview.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JPanel botoesCapa = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botoesCapa.setOpaque(false);
        botoesCapa.add(escolher);
        botoesCapa.add(remover);

        JPanel capa = new JPanel(new BorderLayout());
        capa.setOpaque(false);
        capa.add(new Rotulo("CAPA", Rotulo.Estilo.CAMPO), BorderLayout.NORTH);
        JPanel imagem = new JPanel(new BorderLayout());
        imagem.setOpaque(false);
        imagem.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        imagem.add(preview, BorderLayout.NORTH);
        imagem.add(botoesCapa, BorderLayout.CENTER);
        capa.add(imagem, BorderLayout.CENTER);

        JPanel centro = new JPanel(new BorderLayout(28, 0));
        centro.add(capa, BorderLayout.WEST);
        centro.add(formulario(linha("Tipo", tipo), linha("Título", titulo), linha("Autor", autor),
                linha("ISBN", isbn), linha("Edição", edicao)), BorderLayout.CENTER);
        atualizarPreview();
        montar(centro);
    }

    public Obra getObraSalva() {
        return salva;
    }

    private void atualizarPreview() {
        String caminho = novoArquivo != null ? novoArquivo.getPath() : caminhoCapa;
        preview.setIcon(CapaCache.obter(caminho, titulo.getText(), LARGURA_CAPA, ALTURA_CAPA, this::atualizarPreview));
    }

    private void escolherCapa() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Escolher imagem da capa");
        chooser.setFileFilter(new FileNameExtensionFilter("Imagens (JPG, PNG, GIF)", "jpg", "jpeg", "png", "gif"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            novoArquivo = chooser.getSelectedFile();
            atualizarPreview();
        }
    }

    private String copiarCapaParaPasta(File origem) throws Exception {
        Path pasta = Path.of("capas");
        Files.createDirectories(pasta);
        String nomeLimpo = origem.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        Path destino = pasta.resolve(System.currentTimeMillis() + "_" + nomeLimpo);
        Files.copy(origem.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);
        return destino.toString().replace("\\", "/");
    }

    @Override
    protected void salvar() throws Exception {
        Obra obra;
        if (existente == null) {
            obra = tipo.getSelectedIndex() == 1
                    ? new Periodico(null, titulo.getText(), autor.getText(), isbn.getText(), edicao.getText())
                    : new Livro(null, titulo.getText(), autor.getText(), isbn.getText(), edicao.getText());
        } else {
            obra = dao.buscarPorId(existente.getId());
            if (obra == null) {
                throw new RegraNegocioException("Esta obra não existe mais.");
            }
            obra.setTitulo(titulo.getText());
            obra.setAutor(autor.getText());
            obra.setIsbn(isbn.getText());
            obra.setEdicao(edicao.getText());
        }
        obra.setCaminhoCapa(novoArquivo != null ? copiarCapaParaPasta(novoArquivo) : caminhoCapa);
        if (existente == null) {
            dao.salvar(obra);
        } else {
            dao.atualizar(obra);
        }
        salva = obra;
    }
}
