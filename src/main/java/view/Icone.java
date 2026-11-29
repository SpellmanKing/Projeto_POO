package view;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Icones desenhados em codigo (nao dependem de arquivos de imagem).
 *
 * Implementa a interface javax.swing.Icon do proprio Swing: quem implementa
 * promete informar largura/altura e saber se desenhar (paintIcon). Assim o
 * icone pode ser usado em qualquer JLabel ou JButton.
 */
public class Icone implements Icon {

    public enum Tipo { INICIO, DOACOES, ESTOQUE, FILA, ALERTA, LIXEIRA, CAIXA }

    private final Tipo tipo;
    private final int tamanho;
    private final Color cor;

    public Icone(Tipo tipo, int tamanho, Color cor) {
        this.tipo = tipo;
        this.tamanho = tamanho;
        this.cor = cor;
    }

    @Override
    public int getIconWidth() {
        return tamanho;
    }

    @Override
    public int getIconHeight() {
        return tamanho;
    }

    /** Desenha numa grade de 24x24 e escala para o tamanho pedido. */
    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.scale(tamanho / 24.0, tamanho / 24.0);
        g2.setColor(cor);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (tipo) {
            case INICIO -> {
                Path2D casa = new Path2D.Double();
                casa.moveTo(3, 11);
                casa.lineTo(12, 3.5);
                casa.lineTo(21, 11);
                g2.draw(casa);
                g2.draw(new RoundRectangle2D.Double(5.5, 10, 13, 11, 2, 2));
                g2.draw(new RoundRectangle2D.Double(10, 14.5, 4, 6.5, 1, 1));
            }
            case DOACOES -> {
                Path2D coracao = new Path2D.Double();
                coracao.moveTo(12, 20.5);
                coracao.curveTo(1, 13, 2.5, 3, 12, 7.5);
                coracao.curveTo(21.5, 3, 23, 13, 12, 20.5);
                g2.draw(coracao);
            }
            case ESTOQUE, CAIXA -> {
                g2.draw(new RoundRectangle2D.Double(3, 4, 18, 5, 2, 2));
                g2.draw(new RoundRectangle2D.Double(4.5, 9, 15, 11.5, 2, 2));
                g2.draw(new Line2D.Double(10, 13, 14, 13));
            }
            case FILA -> {
                for (int i = 0; i < 3; i++) {
                    double linha = 6 + i * 6;
                    g2.fill(new Ellipse2D.Double(3, linha - 1.6, 3.2, 3.2));
                    g2.draw(new Line2D.Double(9.5, linha, 21, linha));
                }
            }
            case ALERTA -> {
                Path2D triangulo = new Path2D.Double();
                triangulo.moveTo(12, 3);
                triangulo.lineTo(22, 20.5);
                triangulo.lineTo(2, 20.5);
                triangulo.closePath();
                g2.draw(triangulo);
                g2.draw(new Line2D.Double(12, 9.5, 12, 14));
                g2.fill(new Ellipse2D.Double(10.8, 16.3, 2.4, 2.4));
            }
            case LIXEIRA -> {
                g2.draw(new Line2D.Double(3.5, 6, 20.5, 6));
                g2.draw(new Line2D.Double(9.5, 3, 14.5, 3));
                g2.draw(new RoundRectangle2D.Double(5.5, 6, 13, 15, 3, 3));
                g2.draw(new Line2D.Double(10, 10.5, 10, 16.5));
                g2.draw(new Line2D.Double(14, 10.5, 14, 16.5));
            }
        }
        g2.dispose();
    }
}
