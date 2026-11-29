package view;

import model.FilaDistribuicao;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Celulas desenhadas para as tabelas. Cada classe implementa a interface
 * TableCellRenderer do Swing: a tabela chama getTableCellRendererComponent
 * para cada celula e usa o componente devolvido para desenhar.
 */
public final class Celulas {

    private Celulas() {
    }

    /** Desenha a prioridade (0 a 100) como uma barra colorida com o numero. */
    public static class BarraPrioridade extends JComponent implements TableCellRenderer {
        private int valor;
        private boolean selecionada;
        private Color fundoTabela;
        private Color fundoSelecao;

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            this.valor = valor instanceof Integer i ? i : 0;
            this.selecionada = selecionada;
            this.fundoTabela = tabela.getBackground();
            this.fundoSelecao = tabela.getSelectionBackground();
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(selecionada ? fundoSelecao : fundoTabela);
            g2.fillRect(0, 0, getWidth(), getHeight());

            Color cor = corDaPrioridade(valor);
            int x = 12, largura = getWidth() - 56, altura = 8, y = getHeight() / 2 - altura / 2;
            g2.setColor(new Color(0xE9EDEA));
            g2.fillRoundRect(x, y, largura, altura, altura, altura);
            g2.setColor(cor);
            g2.fillRoundRect(x, y, Math.max(altura, largura * valor / 100), altura, altura, altura);

            g2.setFont(getFont() != null ? getFont().deriveFont(Font.BOLD) : new Font("Segoe UI", Font.BOLD, 13));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(String.valueOf(valor), x + largura + 8, getHeight() / 2 + fm.getAscent() / 2 - 2);
            g2.dispose();
        }

        static Color corDaPrioridade(int valor) {
            if (valor == 0) {
                return new Color(0x9E9E9E);
            }
            if (valor >= FilaDistribuicao.LIMITE_URGENTE) {
                return new Color(0xE53935);
            }
            return valor >= 40 ? new Color(0xFB8C00) : new Color(0x43A047);
        }
    }

    /** Mostra a situacao do item como uma etiqueta arredondada colorida. */
    public static class EtiquetaSituacao extends JComponent implements TableCellRenderer {
        private String texto = "";
        private boolean selecionada;
        private Color fundoTabela;
        private Color fundoSelecao;

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            this.texto = valor == null ? "" : valor.toString();
            this.selecionada = selecionada;
            this.fundoTabela = tabela.getBackground();
            this.fundoSelecao = tabela.getSelectionBackground();
            setFont(tabela.getFont());
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(selecionada ? fundoSelecao : fundoTabela);
            g2.fillRect(0, 0, getWidth(), getHeight());

            Color fundo;
            Color frente;
            if (texto.startsWith("VENCIDO")) {
                fundo = new Color(0xECEFF1);
                frente = new Color(0x546E7A);
            } else if (texto.startsWith("Vence")) {
                fundo = new Color(0xFFEBEE);
                frente = new Color(0xC62828);
            } else if (texto.startsWith("Nao vence")) {
                fundo = new Color(0xE3F2FD);
                frente = new Color(0x1565C0);
            } else {
                fundo = new Color(0xE8F5E9);
                frente = new Color(0x2E7D32);
            }
            g2.setFont(getFont().deriveFont(Font.BOLD, getFont().getSize2D() - 1));
            FontMetrics fm = g2.getFontMetrics();
            int largura = fm.stringWidth(texto) + 20, altura = fm.getHeight() + 4;
            int x = 10, y = (getHeight() - altura) / 2;
            g2.setColor(fundo);
            g2.fillRoundRect(x, y, largura, altura, altura, altura);
            g2.setColor(frente);
            g2.drawString(texto, x + 10, y + (altura + fm.getAscent()) / 2 - 2);
            g2.dispose();
        }
    }
}
