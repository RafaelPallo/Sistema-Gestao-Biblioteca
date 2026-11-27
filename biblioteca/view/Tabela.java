package br.com.biblioteca.view;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.TableModel;
import java.awt.Font;

/** JTable com o estilo do sistema (sem grade vertical, linhas altas, cabeçalho em negrito). */
public class Tabela extends JTable {
    public Tabela(TableModel modelo) {
        super(modelo);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setRowHeight(40);
        estilizarCabecalho();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (getTableHeader() != null) {
            setRowHeight(40);
            estilizarCabecalho();
        }
    }

    private void estilizarCabecalho() {
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setFont(getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
    }
}
