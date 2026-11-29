package view;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.util.Map;

/**
 * Identidade visual do sistema: cores, fontes e componentes padronizados.
 *
 * Usa o FlatLaf, um "Look and Feel" moderno para Swing: a tela continua
 * sendo Swing, so muda a aparencia. Centralizar o visual aqui evita
 * repetir cor e estilo em cada painel.
 */
public final class Tema {

    public static final Color VERDE = new Color(0x2E7D32);
    public static final Color VERDE_ESCURO = new Color(0x1B5E20);
    public static final Color VERDE_CLARO = new Color(0xE8F5E9);
    public static final Color VERMELHO = new Color(0xC62828);
    public static final Color LARANJA = new Color(0xEF6C00);
    public static final Color AZUL = new Color(0x1565C0);
    public static final Color FUNDO = new Color(0xF3F5F4);
    public static final Color BORDA = new Color(0xE0E6E2);
    public static final Color TEXTO = new Color(0x1F2937);
    public static final Color TEXTO_SUAVE = new Color(0x6B7280);

    private Tema() {
    }

    /** Chamado uma vez pelo Principal, antes de criar qualquer janela. */
    public static void aplicar() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#2E7D32"));
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));

        UIManager.put("Panel.background", FUNDO);
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Button.margin", new Insets(7, 16, 7, 16));
        UIManager.put("TextField.margin", new Insets(5, 8, 5, 8));

        UIManager.put("Table.rowHeight", 32);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.gridColor", new Color(0xEEF1EF));
        UIManager.put("Table.alternateRowColor", new Color(0xFAFBFA));
        UIManager.put("Table.selectionBackground", new Color(0xC8E6C9));
        UIManager.put("Table.selectionForeground", TEXTO);
        UIManager.put("Table.selectionInactiveBackground", new Color(0xDCEFDD));
        UIManager.put("Table.selectionInactiveForeground", TEXTO);
        UIManager.put("TableHeader.height", 36);
        UIManager.put("TableHeader.background", new Color(0xF1F5F2));
        UIManager.put("TableHeader.separatorColor", BORDA);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDA);
        UIManager.put("List.selectionBackground", new Color(0xC8E6C9));
        UIManager.put("List.selectionForeground", TEXTO);

        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 11);

    }

    // ------------------------------------------------------------------
    // Componentes padronizados
    // ------------------------------------------------------------------

    /** Acao principal da tela (salvar, adicionar, distribuir): verde. */
    public static JButton botaoPrimario(String texto) {
        JButton b = new JButton(texto);
        b.putClientProperty("FlatLaf.style", "background:#2E7D32; foreground:#FFFFFF; hoverBackground:#276C2B;"
                + " pressedBackground:#1B5E20; borderWidth:0; focusWidth:0; font:bold");
        return b;
    }

    /** Acao que apaga dados: texto vermelho, para o usuario pensar antes. */
    public static JButton botaoPerigo(String texto) {
        JButton b = new JButton(texto);
        b.putClientProperty("FlatLaf.style", "foreground:#C62828; borderColor:#EBC4C4; hoverBackground:#FDECEC;"
                + " hoverBorderColor:#C62828");
        return b;
    }

    public static JButton botao(String texto) {
        return new JButton(texto);
    }

    /** Cartao branco com cantos arredondados e um titulo (substitui o TitledBorder). */
    public static JPanel secao(String titulo, JComponent conteudo) {
        JPanel cartao = new JPanel(new BorderLayout(0, 12));
        cartao.putClientProperty("FlatLaf.style", "arc:16; background:#FFFFFF; border:12,18,14,18,#E0E6E2,1,16");
        if (titulo != null) {
            cartao.add(tituloSecao(titulo), BorderLayout.NORTH);
        }
        transparente(conteudo);
        cartao.add(conteudo, BorderLayout.CENTER);
        return cartao;
    }

    public static JLabel tituloSecao(String texto) {
        JLabel l = new JLabel(texto);
        l.putClientProperty("FlatLaf.style", "font:bold +2; foreground:#1F2937");
        return l;
    }

    public static JLabel textoSuave(String texto) {
        JLabel l = new JLabel(texto);
        l.setForeground(TEXTO_SUAVE);
        return l;
    }

    /** Etiqueta colorida pequena, usada na legenda da fila. */
    public static JLabel etiqueta(String texto, Color fundo, Color frente) {
        JLabel l = new JLabel(texto);
        l.setOpaque(true);
        l.setBackground(fundo);
        l.setForeground(frente);
        l.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        l.putClientProperty("FlatLaf.style", "font:-1");
        return l;
    }

    public static JScrollPane rolagem(JComponent c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(BorderFactory.createLineBorder(BORDA));
        s.getViewport().setBackground(Color.WHITE);
        return s;
    }

    /** Cabecalho em negrito, celulas com respiro lateral e numeros centralizados. */
    public static void estilizarTabela(JTable tabela) {
        tabela.setFillsViewportHeight(true);
        tabela.getTableHeader().setFont(tabela.getTableHeader().getFont().deriveFont(Font.BOLD));
        tabela.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer comEspaco = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada,
                                                           boolean foco, int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, selecionada, foco, linha, coluna);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(valor instanceof Number ? SwingConstants.CENTER : SwingConstants.LEFT);
                return this;
            }
        };
        tabela.setDefaultRenderer(Object.class, comEspaco);
        tabela.setDefaultRenderer(Integer.class, comEspaco);
    }

    /** Larguras preferidas das colunas, na ordem. */
    public static void larguras(JTable tabela, int... pixels) {
        for (int i = 0; i < pixels.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(pixels[i]);
        }
    }

    /** Nome do tipo para mostrar na tela (o banco guarda PERECIVEL, NAO_PERECIVEL...). */
    public static String nomeTipo(String tipo) {
        return switch (tipo) {
            case "PERECIVEL" -> "Perecível";
            case "NAO_PERECIVEL" -> "Não perecível";
            case "HIGIENE" -> "Higiene";
            default -> tipo;
        };
    }

    /** Deixa os paineis internos sem fundo, para o branco do cartao aparecer. */
    public static void transparente(Component c) {
        if (c instanceof JPanel p) {
            p.setOpaque(false);
        }
        if (c instanceof Container k && !(c instanceof JScrollPane) && !(c instanceof JTable)) {
            for (Component filho : k.getComponents()) {
                transparente(filho);
            }
        }
    }
}
