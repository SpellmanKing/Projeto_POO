package view;

import exception.DoacaoInvalidaException;
import model.Higiene;
import model.Item;
import model.NaoPerecivel;
import model.Perecivel;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Predicate;

/**
 * Campos de um item (tipo, descricao, quantidade, validade, refrigerado).
 * Reaproveitado na aba Doacoes e na aba Estoque.
 *
 * A tela so CONVERTE texto em numero/data. Quem decide se o dado e valido
 * e o construtor do modelo, que lanca DoacaoInvalidaException.
 */
public class FormularioItem extends JPanel {

    private static final String[] TIPOS = {"Perecível", "Não perecível", "Higiene"};

    private final JComboBox<String> cmbTipo = new JComboBox<>(TIPOS);
    private final JTextField txtDescricao = new JTextField(14);
    private final JTextField txtQuantidade = new JTextField(4);
    private final JTextField txtValidade = new JTextField(7);
    private final JCheckBox chkRefrigerado = new JCheckBox("Refrigerado");

    public FormularioItem() {
        super(new FlowLayout(FlowLayout.LEFT, 6, 4));
        add(new JLabel("Tipo"));
        add(cmbTipo);
        add(new JLabel("Descrição"));
        add(txtDescricao);
        add(new JLabel("Qtd."));
        add(txtQuantidade);
        add(new JLabel("Validade"));
        add(txtValidade);
        add(chkRefrigerado);

        txtDescricao.putClientProperty("JTextField.placeholderText", "Ex.: Leite integral 1L");
        txtQuantidade.putClientProperty("JTextField.placeholderText", "0");
        txtValidade.putClientProperty("JTextField.placeholderText", "dd/mm/aaaa");
        txtValidade.setToolTipText("Data de validade da embalagem, no formato dd/mm/aaaa");
        cmbTipo.addActionListener(e -> ajustarCamposPorTipo());
        ajustarCamposPorTipo();

        // Validacao ao vivo: o campo fica vermelho enquanto o texto nao puder ser convertido
        validarAoVivo(txtQuantidade, texto -> texto.isBlank() || texto.trim().matches("\\d{1,5}") && Integer.parseInt(texto.trim()) > 0);
        validarAoVivo(txtValidade, texto -> texto.isBlank() || dataValida(texto));
    }

    /** Monta o objeto da subclasse certa conforme o tipo escolhido. */
    public Item criarItem() throws DoacaoInvalidaException {
        String descricao = txtDescricao.getText();
        int quantidade = lerQuantidade();
        return switch (cmbTipo.getSelectedIndex()) {
            case 0 -> new Perecivel(descricao, quantidade, lerData(txtValidade.getText(), "validade"), chkRefrigerado.isSelected());
            case 1 -> new NaoPerecivel(descricao, quantidade, lerData(txtValidade.getText(), "validade"));
            default -> new Higiene(descricao, quantidade);
        };
    }

    /** Coloca os dados de um item existente nos campos (para alterar). */
    public void preencher(Item item) {
        if (item instanceof Perecivel p) {
            cmbTipo.setSelectedIndex(0);
            chkRefrigerado.setSelected(p.isRefrigerado());
        } else if (item instanceof NaoPerecivel) {
            cmbTipo.setSelectedIndex(1);
        } else {
            cmbTipo.setSelectedIndex(2);
        }
        txtDescricao.setText(item.getDescricao());
        txtQuantidade.setText(String.valueOf(item.getQuantidade()));
        txtValidade.setText(item.getValidade() == null ? "" : item.getValidadeFormatada());
    }

    public void limpar() {
        cmbTipo.setSelectedIndex(0);
        txtDescricao.setText("");
        txtQuantidade.setText("");
        txtValidade.setText("");
        chkRefrigerado.setSelected(false);
        txtDescricao.requestFocusInWindow();
    }

    /** Converte "dd/mm/aaaa" em LocalDate. Texto vazio vira null. */
    public static LocalDate lerData(String texto, String nomeCampo) throws DoacaoInvalidaException {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), Item.FORMATO_DATA);
        } catch (DateTimeParseException e) {
            throw new DoacaoInvalidaException("Data de " + nomeCampo + " inválida: \"" + texto.trim()
                    + "\". Use o formato dd/mm/aaaa.");
        }
    }

    private int lerQuantidade() throws DoacaoInvalidaException {
        try {
            return Integer.parseInt(txtQuantidade.getText().trim());
        } catch (NumberFormatException e) {
            throw new DoacaoInvalidaException("A quantidade deve ser um número inteiro.");
        }
    }

    private void ajustarCamposPorTipo() {
        boolean higiene = cmbTipo.getSelectedIndex() == 2;
        boolean perecivel = cmbTipo.getSelectedIndex() == 0;
        txtValidade.setEnabled(!higiene);
        if (higiene) {
            txtValidade.setText("");
        }
        chkRefrigerado.setEnabled(perecivel);
        if (!perecivel) {
            chkRefrigerado.setSelected(false);
        }
    }

    private static boolean dataValida(String texto) {
        try {
            LocalDate.parse(texto.trim(), Item.FORMATO_DATA);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /** Contorno vermelho (recurso do FlatLaf) enquanto o texto nao puder ser convertido. */
    private static void validarAoVivo(JTextField campo, Predicate<String> regra) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                pintar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                pintar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                pintar();
            }

            private void pintar() {
                campo.putClientProperty("JComponent.outline", regra.test(campo.getText()) ? null : "error");
            }
        });
    }
}
