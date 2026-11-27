package br.com.biblioteca.view;

import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Capas redimensionadas, carregadas em segundo plano e guardadas em memória. Antes, cada atualização da
 * tela relia e redimensionava todas as imagens na thread da interface, o que travava com acervos maiores.
 */
public final class CapaCache {
    private static final Map<String, Icon> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> CARREGANDO = new ConcurrentHashMap<>();
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "capas");
        t.setDaemon(true);
        return t;
    });

    private CapaCache() {
    }

    /**
     * Devolve a capa no tamanho pedido (cortando o excesso, como uma capa de livro). Se a imagem ainda não
     * foi carregada, devolve um desenho provisório com a inicial do título e chama {@code aoCarregar}
     * (na thread da interface) quando a capa real ficar pronta.
     */
    public static Icon obter(String caminho, String titulo, int largura, int altura, Runnable aoCarregar) {
        if (caminho == null || caminho.isBlank() || !new File(caminho).isFile()) {
            return provisoria(titulo, largura, altura);
        }
        String chave = caminho + "|" + largura + "x" + altura + "|" + new File(caminho).lastModified();
        Icon pronto = CACHE.get(chave);
        if (pronto != null) {
            return pronto;
        }
        if (CARREGANDO.putIfAbsent(chave, Boolean.TRUE) == null) {
            EXECUTOR.submit(() -> {
                try {
                    BufferedImage original = ImageIO.read(new File(caminho));
                    if (original != null) {
                        CACHE.put(chave, new ImageIcon(cobrir(original, largura, altura)));
                        if (aoCarregar != null) {
                            SwingUtilities.invokeLater(aoCarregar);
                        }
                    } else {
                        CACHE.put(chave, provisoria(titulo, largura, altura));
                    }
                } catch (Exception e) {
                    CACHE.put(chave, provisoria(titulo, largura, altura));
                } finally {
                    CARREGANDO.remove(chave);
                }
            });
        }
        return provisoria(titulo, largura, altura);
    }

    public static Icon provisoria(String titulo, int largura, int altura) {
        String chave = "ph|" + titulo + "|" + largura + "x" + altura;
        return CACHE.computeIfAbsent(chave, k -> new ImageIcon(desenharProvisoria(titulo, largura, altura)));
    }

    private static BufferedImage desenharProvisoria(String titulo, int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        float matiz = (Math.abs((titulo == null ? "" : titulo).hashCode()) % 360) / 360f;
        Color topo = Color.getHSBColor(matiz, 0.45f, 0.85f);
        Color base = Color.getHSBColor(matiz, 0.60f, 0.55f);
        g.setPaint(new GradientPaint(0, 0, topo, 0, h, base));
        g.fillRoundRect(0, 0, w, h, 14, 14);
        String inicial = titulo == null || titulo.isBlank() ? "?" : titulo.substring(0, 1).toUpperCase();
        g.setColor(new Color(255, 255, 255, 220));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(16, w / 2)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(inicial, (w - fm.stringWidth(inicial)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
        return img;
    }

    private static BufferedImage cobrir(BufferedImage origem, int w, int h) {
        double escala = Math.max((double) w / origem.getWidth(), (double) h / origem.getHeight());
        int sw = (int) Math.ceil(origem.getWidth() * escala);
        int sh = (int) Math.ceil(origem.getHeight() * escala);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new java.awt.geom.RoundRectangle2D.Double(0, 0, w, h, 14, 14));
        g.drawImage(origem, (w - sw) / 2, (h - sh) / 2, sw, sh, null);
        g.dispose();
        return img;
    }
}
