package view;

import dao.DoacaoDAO;
import dao.ItemDAO;
import exception.PersistenciaException;
import model.Doacao;
import model.FilaDistribuicao;
import model.Item;
import model.LinhaEstoque;
import model.RankingDoador;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pagina "Inicio": painel com os numeros do dia. Cartoes de indicadores,
 * grafico de rosca do estoque por tipo, itens que vencem logo e ranking
 * de doadores.
 */
public class PainelInicio extends JPanel implements Recarregavel {

    private final DoacaoDAO doacaoDAO = new DoacaoDAO();
    private final ItemDAO itemDAO = new ItemDAO();

    private final Cartao cartaoDoacoes = new Cartao("DOAÇÕES RECEBIDAS", "cadastradas no sistema",
            new Color(0x1565C0), new Color(0x42A5F5), Icone.Tipo.DOACOES);
    private final Cartao cartaoUnidades = new Cartao("EM ESTOQUE", "unidades somando todos os itens",
            new Color(0x1B5E20), new Color(0x43A047), Icone.Tipo.CAIXA);
    private final Cartao cartaoUrgentes = new Cartao("DISTRIBUIR JÁ", "prioridade ≥ " + FilaDistribuicao.LIMITE_URGENTE,
            new Color(0xE65100), new Color(0xFFA726), Icone.Tipo.ALERTA);
    private final Cartao cartaoVencidos = new Cartao("VENCIDOS", "para descartar",
            new Color(0xB71C1C), new Color(0xEF5350), Icone.Tipo.LIXEIRA);

    private final GraficoRosca grafico = new GraficoRosca();
    private final DefaultListModel<String> vencendo = new DefaultListModel<>();
    private final DefaultListModel<String> ranking = new DefaultListModel<>();
    private final JLabel lblAtualizado = Tema.textoSuave(" ");

    public PainelInicio() {
        super(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(18, 22, 12, 22));

        JPanel cartoes = new JPanel(new GridLayout(1, 4, 16, 0));
        cartoes.setOpaque(false);
        cartoes.add(cartaoDoacoes);
        cartoes.add(cartaoUnidades);
        cartoes.add(cartaoUrgentes);
        cartoes.add(cartaoVencidos);
        add(cartoes, BorderLayout.NORTH);

        JPanel centro = new JPanel(new GridLayout(1, 2, 16, 0));
        centro.setOpaque(false);
        centro.add(Tema.secao("Estoque por tipo", grafico));

        JPanel listas = new JPanel(new GridLayout(2, 1, 0, 16));
        listas.setOpaque(false);
        listas.add(Tema.secao("Atenção: vencem em até 3 dias", lista(vencendo)));
        listas.add(Tema.secao("Maiores doadores", lista(ranking)));
        centro.add(listas);
        add(centro, BorderLayout.CENTER);

        lblAtualizado.setHorizontalAlignment(SwingConstants.RIGHT);
        add(lblAtualizado, BorderLayout.SOUTH);
    }

    /** Swing aceita HTML simples em rotulos: titulo em negrito e detalhe em cinza. */
    private static String duasLinhas(String titulo, String detalhe) {
        return "<html><b>" + titulo + "</b><br><span style='color:#6B7280'>" + detalhe + "</span></html>";
    }

    private static JScrollPane lista(DefaultListModel<String> modelo) {
        JList<String> lista = new JList<>(modelo);
        lista.setFixedCellHeight(46);
        lista.setFocusable(false);
        JScrollPane rolagem = new JScrollPane(lista);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        return rolagem;
    }

    @Override
    public void recarregar() {
        List<Doacao> doacoes;
        List<LinhaEstoque> linhas;
        List<RankingDoador> maiores;
        try {
            doacoes = doacaoDAO.listar();
            linhas = itemDAO.listarEstoque();
            maiores = doacaoDAO.rankingDoadores(5);
        } catch (PersistenciaException ex) {
            Mensagens.banco(this, ex);
            return;
        }

        List<Item> itens = new ArrayList<>();
        for (LinhaEstoque l : linhas) {
            itens.add(l.item());
        }
        FilaDistribuicao fila = new FilaDistribuicao(itens); // reaproveita o laco polimorfico

        cartaoDoacoes.setValor(doacoes.size());
        cartaoUnidades.setValor(fila.getTotalUnidades());
        cartaoUrgentes.setValor(fila.getUrgentes());
        cartaoVencidos.setValor(fila.getVencidos());
        grafico.setDados(fila.getUnidadesPorTipo());

        vencendo.clear();
        linhas.stream()
                .filter(l -> !l.item().estaVencido() && l.item().diasParaVencer() <= 3)
                .sorted(Comparator.comparingLong(l -> l.item().diasParaVencer()))
                .forEach(l -> vencendo.addElement(duasLinhas(
                        l.item().getDescricao() + "  —  " + l.item().getQuantidade() + " un.",
                        l.item().getSituacao() + "  •  " + l.doador())));
        if (vencendo.isEmpty()) {
            vencendo.addElement("Nenhum item vence nos próximos 3 dias.");
        }

        ranking.clear();
        int posicao = 1;
        for (RankingDoador r : maiores) {
            ranking.addElement(duasLinhas(posicao++ + "º   " + r.doador(),
                    r.unidades() + " unidade(s) em " + r.doacoes() + " doação(ões)"));
        }
        if (ranking.isEmpty()) {
            ranking.addElement("Nenhuma doação cadastrada ainda.");
        }

        lblAtualizado.setText("Atualizado às " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    /** Cartao de indicador com fundo em degrade, icone e numero grande. */
    private static class Cartao extends JPanel {
        private final JLabel lblValor = new JLabel("-");
        private final Color corInicio;
        private final Color corFim;
        private final Icone icone;

        Cartao(String titulo, String legenda, Color corInicio, Color corFim, Icone.Tipo tipoIcone) {
            super(new BorderLayout(0, 0));
            this.corInicio = corInicio;
            this.corFim = corFim;
            this.icone = new Icone(tipoIcone, 26, Color.WHITE);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

            JLabel lblTitulo = new JLabel(titulo);
            lblTitulo.setForeground(new Color(255, 255, 255, 215));
            lblTitulo.setFont(lblTitulo.getFont().deriveFont(Font.BOLD, 12.5f));
            lblTitulo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 62)); // espaco para o icone
            lblValor.setFont(new Font("Segoe UI", Font.BOLD, 44));
            lblValor.setForeground(Color.WHITE);
            JLabel lblLegenda = new JLabel(legenda);
            lblLegenda.setForeground(new Color(255, 255, 255, 200));

            add(lblTitulo, BorderLayout.NORTH);
            add(lblValor, BorderLayout.CENTER);
            add(lblLegenda, BorderLayout.SOUTH);
        }

        void setValor(int valor) {
            lblValor.setText(String.valueOf(valor));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, corInicio, w, h, corFim));
            g2.fillRoundRect(0, 0, w, h, 22, 22);
            // circulos decorativos e "bolha" do icone
            g2.setColor(new Color(255, 255, 255, 28));
            g2.fillOval(w - 95, -40, 150, 150);
            g2.setColor(new Color(255, 255, 255, 45));
            g2.fillOval(w - 66, 16, 48, 48);
            icone.paintIcon(this, g2, w - 55, 27);
            g2.dispose();
        }
    }

    /** Grafico de rosca desenhado com Graphics2D (sobrescreve paintComponent). */
    private static class GraficoRosca extends JPanel {
        private static final List<String> ORDEM = List.of("PERECIVEL", "NAO_PERECIVEL", "HIGIENE");
        private static final Map<String, Color> CORES = Map.of(
                "PERECIVEL", new Color(0xE53935), "NAO_PERECIVEL", new Color(0xFB8C00), "HIGIENE", new Color(0x1E88E5));

        private Map<String, Integer> dados = new LinkedHashMap<>();

        void setDados(Map<String, Integer> dados) {
            this.dados = new LinkedHashMap<>();
            for (String tipo : ORDEM) {
                this.dados.put(tipo, dados.getOrDefault(tipo, 0));
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int total = dados.values().stream().mapToInt(Integer::intValue).sum();
            int diametro = Math.max(80, Math.min(getHeight() - 20, getWidth() / 2 - 20));
            int espessura = diametro / 6;
            int x = 10 + espessura / 2, y = (getHeight() - diametro) / 2 + espessura / 2;
            int d = diametro - espessura;

            // anel: fundo cinza e um arco colorido por tipo
            g2.setStroke(new BasicStroke(espessura, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xEEF1EF));
            g2.draw(new Arc2D.Double(x, y, d, d, 0, 360, Arc2D.OPEN));
            double inicio = 90;
            for (String tipo : ORDEM) {
                int valor = dados.getOrDefault(tipo, 0);
                if (total == 0 || valor == 0) {
                    continue;
                }
                double angulo = 360.0 * valor / total;
                g2.setColor(CORES.get(tipo));
                g2.draw(new Arc2D.Double(x, y, d, d, inicio, -(angulo - 1.5), Arc2D.OPEN));
                inicio -= angulo;
            }

            // total no centro
            int cx = x + d / 2, cy = y + d / 2;
            g2.setColor(Tema.TEXTO);
            g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(20, diametro / 5)));
            FontMetrics fm = g2.getFontMetrics();
            String texto = String.valueOf(total);
            g2.drawString(texto, cx - fm.stringWidth(texto) / 2, cy + fm.getAscent() / 2 - 16);
            g2.setFont(getFont());
            g2.setColor(Tema.TEXTO_SUAVE);
            fm = g2.getFontMetrics();
            g2.drawString("unidades", cx - fm.stringWidth("unidades") / 2, cy + fm.getAscent() + 14);

            // legenda a direita
            int lx = x + diametro + 10, ly = getHeight() / 2 - 50;
            for (String tipo : ORDEM) {
                int valor = dados.getOrDefault(tipo, 0);
                int pct = total == 0 ? 0 : Math.round(100f * valor / total);
                g2.setColor(CORES.get(tipo));
                g2.fillRoundRect(lx, ly - 11, 14, 14, 5, 5);
                g2.setColor(Tema.TEXTO);
                g2.setFont(getFont().deriveFont(Font.BOLD));
                g2.drawString(Tema.nomeTipo(tipo), lx + 24, ly);
                g2.setFont(getFont());
                g2.setColor(Tema.TEXTO_SUAVE);
                g2.drawString(valor + " un.  •  " + pct + "%", lx + 24, ly + 20);
                ly += 50;
            }
            g2.dispose();
        }
    }
}
