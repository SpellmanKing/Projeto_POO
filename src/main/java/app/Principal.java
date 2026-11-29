package app;

import view.Tema;
import view.TelaPrincipal;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Ponto de entrada: aplica o tema visual e abre a tela. */
public class Principal {

    public static void main(String[] args) {
        try {
            Tema.aplicar();
        } catch (Exception e) {
            // se o tema falhar, usa o visual do Windows
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignorada) {
                // fica com o visual padrao do Java
            }
        }
        SwingUtilities.invokeLater(() -> new TelaPrincipal().setVisible(true));
    }
}
