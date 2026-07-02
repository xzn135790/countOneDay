package org.example.keycount;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class MainWindow extends JFrame {
    public interface ExitHandler {
        void exitApplication();
    }

    private final KeyCountService service;
    private final KeyboardCounter keyboardCounter;
    private final AppSettings settings;
    private final ExitHandler exitHandler;
    private final JLabel statusLabel = new JLabel();
    private final JLabel directoryLabel = new JLabel();
    private final JButton pauseButton = new JButton();
    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]{"按键", "次数"}, 0) {
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private Runnable hideAction;

    public MainWindow(KeyCountService service, KeyboardCounter keyboardCounter, AppSettings settings, ExitHandler exitHandler) {
        super("Key Count");
        this.service = service;
        this.keyboardCounter = keyboardCounter;
        this.settings = settings;
        this.exitHandler = exitHandler;
        buildUi();
        refresh();
        startRefreshTimer();
    }

    public void setHideAction(Runnable hideAction) {
        this.hideAction = hideAction;
    }

    public void showWindow() {
        setVisible(true);
        setExtendedState(JFrame.NORMAL);
        toFront();
    }

    public void togglePause() {
        keyboardCounter.setCounting(!keyboardCounter.isCounting());
        refresh();
    }

    public void saveNowWithFeedback() {
        if (!service.saveNow()) {
            JOptionPane.showMessageDialog(this, service.getLastError(), "保存失败", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(520, 420));
        setLocationByPlatform(true);

        JPanel topPanel = new JPanel(new BorderLayout(8, 8));
        topPanel.add(statusLabel, BorderLayout.NORTH);
        topPanel.add(directoryLabel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton chooseButton = new JButton("选择保存目录");
        chooseButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                chooseDirectory();
            }
        });
        pauseButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                togglePause();
            }
        });
        JButton saveButton = new JButton("立即保存");
        saveButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                saveNowWithFeedback();
            }
        });
        JButton exitButton = new JButton("退出程序");
        exitButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                exitHandler.exitApplication();
            }
        });
        buttonPanel.add(chooseButton);
        buttonPanel.add(pauseButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(exitButton);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        JTable table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                hideOrStayVisible();
            }

            public void windowIconified(WindowEvent e) {
                hideOrStayVisible();
            }
        });
        pack();
    }

    private void startRefreshTimer() {
        Timer refreshTimer = new Timer(1000, new ActionListener() {
            private int tick;

            public void actionPerformed(ActionEvent e) {
                tick++;
                if (tick >= 10) {
                    service.saveNow();
                    tick = 0;
                }
                refresh();
            }
        });
        refreshTimer.start();
    }

    private void chooseDirectory() {
        JFileChooser chooser = new JFileChooser(service.getSaveDirectory().toFile());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("选择按键统计保存目录");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path selected = chooser.getSelectedFile().toPath();
        service.setSaveDirectory(selected);
        try {
            settings.saveDirectory(selected);
            service.loadToday();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "保存目录设置失败: " + e.getMessage(), "设置失败", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void refresh() {
        statusLabel.setText(buildStatusText());
        directoryLabel.setText("保存目录: " + service.getSaveDirectory().toAbsolutePath());
        pauseButton.setText(keyboardCounter.isCounting() ? "暂停" : "继续");
        refreshTable(service.snapshot());
    }

    private String buildStatusText() {
        String status = keyboardCounter.isCounting() ? "正在统计" : "已暂停";
        String error = service.getLastError();
        if (error != null) {
            status = status + " | " + error;
        }
        return "状态: " + status + " | 日期: " + service.getCurrentDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private void refreshTable(Map<String, Integer> counts) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<Map.Entry<String, Integer>>(counts.entrySet());
        Collections.sort(entries, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> left, Map.Entry<String, Integer> right) {
                return right.getValue().compareTo(left.getValue());
            }
        });

        tableModel.setRowCount(0);
        for (Map.Entry<String, Integer> entry : entries) {
            tableModel.addRow(new Object[]{entry.getKey(), entry.getValue()});
        }
    }

    private void hideOrStayVisible() {
        if (hideAction != null) {
            hideAction.run();
        } else {
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    setState(JFrame.NORMAL);
                    setVisible(true);
                }
            });
        }
    }
}
