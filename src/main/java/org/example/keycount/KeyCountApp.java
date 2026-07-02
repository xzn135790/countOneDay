package org.example.keycount;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.time.LocalDate;

public class KeyCountApp {
    private KeyCountService service;
    private KeyboardCounter keyboardCounter;
    private MainWindow window;
    private TrayController trayController;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new KeyCountApp().start();
            }
        });
    }

    private void start() {
        AppSettings settings = AppSettings.defaultSettings();
        Path saveDirectory = settings.resolveSaveDirectory();
        service = new KeyCountService(new DailyCountStore(LocalDate.now()), saveDirectory);
        service.loadToday();

        keyboardCounter = new KeyboardCounter(new KeyboardCounter.KeyPressHandler() {
            public void onKeyPressed(String keyName) {
                service.recordKey(keyName);
            }
        });

        window = new MainWindow(service, keyboardCounter, settings, new MainWindow.ExitHandler() {
            public void exitApplication() {
                shutdown();
            }
        });
        trayController = new TrayController(window, keyboardCounter, new MainWindow.ExitHandler() {
            public void exitApplication() {
                shutdown();
            }
        });
        if (trayController.install()) {
            window.setHideAction(new Runnable() {
                public void run() {
                    trayController.hideWindow();
                }
            });
        }

        try {
            keyboardCounter.start();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(window, "键盘监听启动失败: " + e.getMessage(), "启动失败", JOptionPane.ERROR_MESSAGE);
        }
        window.setVisible(true);
    }

    private void shutdown() {
        service.saveNow();
        if (keyboardCounter != null) {
            keyboardCounter.stop();
        }
        if (trayController != null) {
            trayController.remove();
        }
        System.exit(0);
    }
}
