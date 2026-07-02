package org.example.keycount;

import java.awt.AWTException;
import java.awt.CheckboxMenuItem;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class TrayController {
    private final MainWindow window;
    private final KeyboardCounter keyboardCounter;
    private final MainWindow.ExitHandler exitHandler;
    private TrayIcon trayIcon;
    private CheckboxMenuItem pauseItem;

    public TrayController(MainWindow window, KeyboardCounter keyboardCounter, MainWindow.ExitHandler exitHandler) {
        this.window = window;
        this.keyboardCounter = keyboardCounter;
        this.exitHandler = exitHandler;
    }

    public boolean install() {
        if (!SystemTray.isSupported()) {
            return false;
        }

        PopupMenu menu = new PopupMenu();
        MenuItem showItem = new MenuItem("显示窗口");
        showItem.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                window.showWindow();
            }
        });
        pauseItem = new CheckboxMenuItem("暂停统计", !keyboardCounter.isCounting());
        pauseItem.addItemListener(e -> {
            keyboardCounter.setCounting(!pauseItem.getState());
            window.showWindow();
        });
        MenuItem saveItem = new MenuItem("立即保存");
        saveItem.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                window.saveNowWithFeedback();
            }
        });
        MenuItem exitItem = new MenuItem("退出程序");
        exitItem.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                exitHandler.exitApplication();
            }
        });

        menu.add(showItem);
        menu.add(pauseItem);
        menu.add(saveItem);
        menu.addSeparator();
        menu.add(exitItem);

        trayIcon = new TrayIcon(createImage(), "Key Count", menu);
        trayIcon.setImageAutoSize(true);
        trayIcon.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                window.showWindow();
            }
        });

        try {
            SystemTray.getSystemTray().add(trayIcon);
            return true;
        } catch (AWTException e) {
            trayIcon = null;
            return false;
        }
    }

    public void hideWindow() {
        if (trayIcon != null) {
            window.setVisible(false);
        }
    }

    public void remove() {
        if (trayIcon != null) {
            SystemTray.getSystemTray().remove(trayIcon);
            trayIcon = null;
        }
    }

    private Image createImage() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(45, 95, 180));
            graphics.fillRoundRect(1, 1, 14, 14, 4, 4);
            graphics.setColor(Color.WHITE);
            graphics.drawString("K", 4, 12);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
