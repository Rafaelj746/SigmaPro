import java.awt.Color;
import java.awt.Font;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // Mesmo padrão de componentes da referência da clínica: Swing, fontes grandes e azul-claro.
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
            catch (Exception e) { System.err.println("Usando aparência padrão do Swing."); }
            Font fonte = new Font("Arial", Font.PLAIN, 20);
            for (String chave : new String[]{"Label.font","TextField.font","PasswordField.font","ComboBox.font","OptionPane.messageFont","OptionPane.buttonFont","Button.font"}) UIManager.put(chave, fonte);
            UIManager.put("Panel.background", new Color(200, 230, 255));
            UIManager.put("OptionPane.background", new Color(200, 230, 255));
            UIManager.put("OptionPane.yesButtonText", "Sim");
            UIManager.put("OptionPane.noButtonText", "Não");
            UIManager.put("OptionPane.cancelButtonText", "Cancelar");
            UIManager.put("OptionPane.okButtonText", "OK");
            new TelaAprovaPay().setVisible(true);
        });
    }
}
