package view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Menu lateral escuro com degrade verde: logotipo, botoes de navegacao
 * (um para cada pagina) e, no rodape, a data e o estado da conexao.
 */
public class MenuLateral extends JPanel {

    private static final Color TOPO = new Color(0x0B3D20);
    private static final Color BASE = new Color(0x1E6B34);

    private final ButtonGroup grupo = new ButtonGroup();
    private final JPanel botoes = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel lblConexao = new JLabel(" ");

    public MenuLateral(JButton btnTestarConexao) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(250, 10));
        setBorder(BorderFactory.createEmptyBorder(24, 16, 20, 16));

        add(montarLogo(), BorderLayout.NORTH);

        botoes.setOpaque(false);
        JPanel meio = new JPanel(new BorderLayout());
        meio.setOpaque(false);
        meio.setBorder(BorderFactory.createEmptyBorder(34, 0, 0, 0));
        JLabel secao = new JLabel("MENU");
        secao.setForeground(new Color(255, 255, 255, 120));
        secao.setFont(secao.getFont().deriveFont(Font.BOLD, 11f));
        secao.setBorder(BorderFactory.createEmptyBorder(0, 14, 10, 0));
        meio.add(secao, BorderLayout.NORTH);
        meio.add(botoes, BorderLayout.CENTER);
        JPanel empurra = new JPanel(new BorderLayout());
        empurra.setOpaque(false);
        empurra.add(meio, BorderLayout.NORTH);
        add(empurra, BorderLayout.CENTER);

        add(montarRodape(btnTestarConexao), BorderLayout.SOUTH);
    }

    private JPanel montarLogo() {
        JPanel logo = new JPanel(new BorderLayout(12, 0));
        logo.setOpaque(false);
        logo.add(new JLabel(new ImageIcon(TelaPrincipal.criarIcone(44))), BorderLayout.WEST);
        JPanel textos = new JPanel(new GridLayout(2, 1));
        textos.setOpaque(false);
        JLabel nome = new JLabel("Banco de Alimentos");
        nome.setForeground(Color.WHITE);
        nome.setFont(new Font("Segoe UI", Font.BOLD, 17));
        JLabel lema = new JLabel("Doações e distribuição");
        lema.setForeground(new Color(0xA5D6A7));
        lema.setFont(lema.getFont().deriveFont(12f));
        textos.add(nome);
        textos.add(lema);
        logo.add(textos, BorderLayout.CENTER);
        return logo;
    }

    private JPanel montarRodape(JButton btnTestarConexao) {
        JPanel rodape = new JPanel();
        rodape.setOpaque(false);
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));

        String hoje = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", new Locale("pt", "BR")));
        JLabel data = new JLabel(Character.toUpperCase(hoje.charAt(0)) + hoje.substring(1));
        data.setForeground(new Color(255, 255, 255, 170));
        lblConexao.setFont(lblConexao.getFont().deriveFont(12.5f));
        btnTestarConexao.putClientProperty("FlatLaf.style", "background:#FFFFFF24; foreground:#FFFFFF; borderWidth:0;"
                + " focusWidth:0; hoverBackground:#FFFFFF3A; pressedBackground:#FFFFFF50; arc:12");
        for (javax.swing.JComponent c : new javax.swing.JComponent[]{data, lblConexao, btnTestarConexao}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        btnTestarConexao.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        rodape.add(data);
        rodape.add(Box.createVerticalStrut(6));
        rodape.add(lblConexao);
        rodape.add(Box.createVerticalStrut(12));
        rodape.add(btnTestarConexao);
        return rodape;
    }

    /** Cria um botao de navegacao. O primeiro adicionado ja comeca selecionado. */
    public void adicionar(String texto, Icone.Tipo icone, Runnable aoClicar) {
        JToggleButton b = new JToggleButton(texto, new Icone(icone, 20, new Color(0xE8F5E9)));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setIconTextGap(14);
        b.setFocusable(false);
        b.putClientProperty("FlatLaf.style", "background:#FFFFFF00; foreground:#E8F5E9; selectedBackground:#FFFFFF2E;"
                + " selectedForeground:#FFFFFF; hoverBackground:#FFFFFF1A; pressedBackground:#FFFFFF33;"
                + " borderWidth:0; focusWidth:0; arc:14; margin:11,14,11,14; font:+1");
        b.addActionListener(e -> aoClicar.run());
        grupo.add(b);
        botoes.add(b);
        if (grupo.getButtonCount() == 1) {
            b.setSelected(true);
        }
    }

    public void setConexao(boolean conectado, String texto) {
        lblConexao.setForeground(conectado ? new Color(0xB9F6CA) : new Color(0xFFCDD2));
        lblConexao.setText("<html>● " + texto + "</html>");
    }

    /** Fundo em degrade com dois circulos decorativos translucidos. */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, TOPO, 0, getHeight(), BASE));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(new Color(255, 255, 255, 14));
        g2.fillOval(getWidth() - 120, -70, 220, 220);
        g2.fillOval(-90, getHeight() - 260, 240, 240);
        g2.dispose();
    }
}
