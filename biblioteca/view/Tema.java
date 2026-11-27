package br.com.biblioteca.view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/** Paleta e configuração visual (tema claro e escuro) do sistema. */
public final class Tema {
    private static boolean escuro;

    private Tema() {
    }

    public enum TipoBadge { SUCESSO, AVISO, PERIGO, INFO, NEUTRO }

    public static boolean isEscuro() {
        return escuro;
    }

    /** Ajusta o FlatLaf (cores, cantos arredondados, tabelas) e aplica o tema claro ou escuro. */
    public static void aplicar(boolean modoEscuro, boolean atualizarJanelasAbertas) {
        escuro = modoEscuro;
        Map<String, String> d = new HashMap<>();
        d.put("@accentColor", modoEscuro ? "#6366F1" : "#4F46E5");
        d.put("@background", modoEscuro ? "#16181D" : "#F4F5F7");
        d.put("@componentBackground", modoEscuro ? "#1E2128" : "#FFFFFF");
        d.put("Button.arc", "10");
        d.put("Component.arc", "10");
        d.put("TextComponent.arc", "10");
        d.put("CheckBox.arc", "6");
        d.put("Component.focusWidth", "1");
        d.put("ScrollBar.thumbArc", "999");
        d.put("ScrollBar.thumbInsets", "2,2,2,2");
        d.put("ScrollBar.width", "12");
        d.put("Table.rowHeight", "40");
        d.put("Table.showHorizontalLines", "true");
        d.put("Table.showVerticalLines", "false");
        d.put("Table.intercellSpacing", "0,1");
        d.put("Table.cellMargins", "2,12,2,12");
        d.put("TableHeader.height", "38");
        d.put("TableHeader.cellMargins", "4,12,4,12");
        FlatLaf.setGlobalExtraDefaults(d);
        if (modoEscuro) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        if (atualizarJanelasAbertas) {
            FlatLaf.updateUI();
        }
    }

    public static Color accent() {
        return escuro ? new Color(0x6366F1) : new Color(0x4F46E5);
    }

    public static Color fundo() {
        return escuro ? new Color(0x16181D) : new Color(0xF4F5F7);
    }

    public static Color superficie() {
        return escuro ? new Color(0x1E2128) : Color.WHITE;
    }

    public static Color borda() {
        return escuro ? new Color(0x2E323B) : new Color(0xE3E5EA);
    }

    public static Color textoForte() {
        return escuro ? new Color(0xF3F4F6) : new Color(0x111827);
    }

    public static Color textoSuave() {
        return escuro ? new Color(0x9AA0AB) : new Color(0x6B7280);
    }

    public static Color barraLateral() {
        return new Color(0x111827);
    }

    public static Color perigo() {
        return escuro ? new Color(0xF87171) : new Color(0xDC2626);
    }

    public static Color badgeFundo(TipoBadge t) {
        return switch (t) {
            case SUCESSO -> escuro ? new Color(0x12372A) : new Color(0xDCFCE7);
            case AVISO -> escuro ? new Color(0x3F2F0B) : new Color(0xFEF3C7);
            case PERIGO -> escuro ? new Color(0x42191B) : new Color(0xFEE2E2);
            case INFO -> escuro ? new Color(0x1E2A4A) : new Color(0xE0E7FF);
            case NEUTRO -> escuro ? new Color(0x2A2E37) : new Color(0xE5E7EB);
        };
    }

    public static Color badgeTexto(TipoBadge t) {
        return switch (t) {
            case SUCESSO -> escuro ? new Color(0x6EE7B7) : new Color(0x166534);
            case AVISO -> escuro ? new Color(0xFCD34D) : new Color(0x92400E);
            case PERIGO -> escuro ? new Color(0xFCA5A5) : new Color(0x991B1B);
            case INFO -> escuro ? new Color(0xA5B4FC) : new Color(0x3730A3);
            case NEUTRO -> escuro ? new Color(0xD1D5DB) : new Color(0x374151);
        };
    }
}
