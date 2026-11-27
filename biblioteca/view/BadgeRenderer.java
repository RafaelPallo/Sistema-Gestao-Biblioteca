package br.com.biblioteca.view;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Desenha células do tipo {@link Badge} como pílulas coloridas. */
public class BadgeRenderer extends JPanel implements TableCellRenderer {
    private final Pilula pilula = new Pilula();

    public BadgeRenderer() {
        super(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 12, 0, 0);
        c.weightx = 1;
        add(pilula, c);
    }

    @Override
    public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                   boolean foco, int linha, int coluna) {
        setBackground(selecionada ? tabela.getSelectionBackground() : tabela.getBackground());
        if (valor instanceof Badge b) {
            pilula.definir(b.texto(), b.tipo());
            pilula.setVisible(true);
        } else {
            pilula.setVisible(false);
        }
        return this;
    }
}
