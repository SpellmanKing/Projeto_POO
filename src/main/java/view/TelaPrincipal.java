package view;

import dao.Conexao;
import exception.PersistenciaException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;

/**
 * Janela principal (item A10): menu lateral a esquerda e, a direita, a
 * pagina escolhida. As paginas ficam empilhadas num CardLayout e so uma
 * aparece por vez.
 */
public class TelaPrincipal extends JFrame {

    private final CardLayout cartoes = new CardLayout();
    private final JPanel conteudo = new JPanel(cartoes);
    private final MenuLateral menu;
    private final PainelDoacoes painelDoacoes = new PainelDoacoes();

    /** Pagina visivel no momento. A tela so conhece a interface Recarregavel. */
    private Recarregavel paginaAtual;

    public TelaPrincipal() {
        super("Banco de Alimentos - Controle de Doações");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); // quem fecha e o fecharJanela()
        setSize(1320, 840);
        setMinimumSize(new Dimension(1150, 700));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH); // ocupa a tela inteira (notebook ou projetor)
        setIconImage(criarIcone(64));

        JButton btnTestar = new JButton("Testar conexão");
        btnTestar.addActionListener(e -> {
            if (testarConexao()) {
                paginaAtual.recarregar();
            }
        });
        menu = new MenuLateral(btnTestar);

        adicionarPagina("Início", "Painel geral", "Resumo do estoque e das doações de hoje",
                Icone.Tipo.INICIO, new PainelInicio());
        adicionarPagina("Doações", "Doações", "Cadastre doações com vários itens de uma vez",
                Icone.Tipo.DOACOES, painelDoacoes);
        adicionarPagina("Estoque", "Estoque", "Todos os itens guardados, com o doador de cada um",
                Icone.Tipo.ESTOQUE, new PainelEstoque());
        adicionarPagina("Fila de distribuição", "Fila de distribuição", "O que vence primeiro, sai primeiro",
                Icone.Tipo.FILA, new PainelFila());

        add(menu, BorderLayout.WEST);
        add(conteudo, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                if (testarConexao()) {
                    paginaAtual.recarregar();
                }
            }

            @Override
            public void windowClosing(WindowEvent e) {
                fecharJanela();
            }
        });
    }

    /** Monta a pagina (titulo + painel) e cria o botao dela no menu. */
    private void adicionarPagina(String nomeMenu, String titulo, String subtitulo, Icone.Tipo icone, JPanel painel) {
        JPanel pagina = new JPanel(new BorderLayout());
        pagina.add(cabecalhoPagina(titulo, subtitulo), BorderLayout.NORTH);
        pagina.add(painel, BorderLayout.CENTER);
        conteudo.add(pagina, nomeMenu);

        Recarregavel recarregavel = (Recarregavel) painel;
        if (paginaAtual == null) {
            paginaAtual = recarregavel;
        }
        menu.adicionar(nomeMenu, icone, () -> {
            cartoes.show(conteudo, nomeMenu);
            paginaAtual = recarregavel;
            recarregarPaginaAtual();
        });
    }

    private static JPanel cabecalhoPagina(String titulo, String subtitulo) {
        JPanel cabecalho = new JPanel(new GridLayout(2, 1, 0, 2));
        cabecalho.setBorder(BorderFactory.createEmptyBorder(22, 22, 0, 22));
        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblTitulo.setForeground(Tema.TEXTO);
        cabecalho.add(lblTitulo);
        cabecalho.add(Tema.textoSuave(subtitulo));
        return cabecalho;
    }

    private void recarregarPaginaAtual() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            paginaAtual.recarregar();
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    /** Atualiza o indicador do menu. Responde a pergunta "e se o banco cair?". */
    private boolean testarConexao() {
        menu.setConexao(true, "Conectando ao banco...");
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Conexao.testar();
            menu.setConexao(true, "Conectado: " + Conexao.descricaoServidor());
            return true;
        } catch (PersistenciaException ex) {
            menu.setConexao(false, "Sem conexão com o banco");
            Mensagens.banco(this, ex);
            return false;
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    /** Nao deixa perder itens digitados por engano. */
    private void fecharJanela() {
        if (painelDoacoes.temItensNaoSalvos()
                && !Mensagens.confirmar(this, "Há itens de uma doação que ainda não foram salvos.\nSair mesmo assim?")) {
            return;
        }
        dispose();
        System.exit(0);
    }

    /** Logotipo desenhado em codigo: nao depende de arquivo de imagem. */
    static BufferedImage criarIcone(int tamanho) {
        BufferedImage img = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0xC6FF00), tamanho, tamanho, new Color(0x66BB6A)));
        g.fillRoundRect(0, 0, tamanho, tamanho, tamanho / 3, tamanho / 3);
        g.setColor(new Color(0x0B3D20));
        g.setFont(new Font("Segoe UI", Font.BOLD, tamanho * 45 / 100));
        String texto = "BA";
        int largura = g.getFontMetrics().stringWidth(texto);
        g.drawString(texto, (tamanho - largura) / 2, tamanho * 64 / 100);
        g.dispose();
        return img;
    }
}
