/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package aptcenter;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Toolkit;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Enumeration;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JRadioButton;
import javax.swing.JToggleButton;
import javax.swing.ListModel;
import javax.swing.SwingUtilities;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.plaf.ColorUIResource;
import javax.swing.table.DefaultTableModel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.*;   // JMenu, JMenuItem, JMenuBar, JFrame, Icon, ImageIcon, etc.
import java.awt.Graphics;      // Graphics, Component
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.image.BufferedImage;
import java.io.File;     // if you load icons from file
import java.util.prefs.Preferences;

/**
 *
 * @author andronikos
 */
public class main extends javax.swing.JFrame {

    private final Preferences prefs = Preferences.userRoot().node("aptcenter");
    private javax.swing.Timer listingTimer;
    int action;
    volatile boolean cancelListing = false;
    Process currentProcess = null;
    Thread currentThread = null;
    private boolean dpkgProgressStarted = false;
    private static final Pattern PMSTATUS = Pattern.compile("pmstatus:[^:]+:([0-9.]+):");
    private int lastPercent = -1;
    String log = "";
    private TableModelListener cListener;
    private TableModelListener cListenerIn;
    Set<String> toinstall = new LinkedHashSet<>();
    Set<String> toremove = new LinkedHashSet<>();
    DefaultTableModel allmodel;

    static boolean legacy = false;
    int previ = 1;
    String bashCommand;
    String[] debPaths = null;
    boolean usePkexec = false;
    Set<String> sessionDebs = new HashSet<>();

    /**
     * Creates new form main
     */
    private static final String[] LOCKS = {
        "/var/lib/dpkg/lock-frontend",
        "/var/lib/dpkg/lock",
        "/var/lib/apt/lists/lock",
        "/var/cache/apt/archives/lock"
    };

    private boolean isAvailableOnline(String pkgName) {
        try {
            Process p = new ProcessBuilder("apt-cache", "policy", pkgName).start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("http://") || line.contains("https://")) {
                    p.destroy();
                    return true;
                }
            }
            p.waitFor();
        } catch (Exception ignored) {
        }
        return false;
    }

    public boolean isDpkgRunning() {
        for (String lock : LOCKS) {
            try {

                ProcessBuilder pb = new ProcessBuilder("fuser", lock);
                Process p = pb.start();

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(p.getInputStream())
                );

                String output = reader.readLine();
                p.waitFor();

                if (output != null && !output.trim().isEmpty()) {

                    String pid = output.replace(lock + ":", "").trim();

                    JOptionPane.showMessageDialog(
                            this,
                            "Another process is holding dpkg lock\nPID: " + pid + "\nLock: " + lock,
                            "Unsafe Operation Aborted",
                            JOptionPane.ERROR_MESSAGE
                    );

                    return true;
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return false;
    }

    public void make_motif_light() {
        try {
            UIManager.setLookAndFeel("com.sun.java.swing.plaf.motif.MotifLookAndFeel");

            ColorUIResource lightGray = new ColorUIResource(new Color(232, 232, 232)); // #C0C0C0
            ColorUIResource white = new ColorUIResource(Color.WHITE);

            // Set backgrounds to light gray
            UIManager.put("control", lightGray);
            UIManager.put("info", lightGray);
            UIManager.put("nimbusBase", lightGray);
            UIManager.put("nimbusBlueGrey", lightGray);
            UIManager.put("controlHighlight", new ColorUIResource(224, 224, 224));
            UIManager.put("controlShadow", new ColorUIResource(128, 128, 128));
            UIManager.put("controlDkShadow", new ColorUIResource(64, 64, 64));
            UIManager.put("window", lightGray);
            UIManager.put("background", lightGray);
            UIManager.put("Button.background", lightGray);
            UIManager.put("Panel.background", lightGray);
            UIManager.put("Menu.background", lightGray);
            UIManager.put("MenuBar.background", lightGray);
            UIManager.put("ToolTip.background", lightGray);
            UIManager.put("ScrollPane.background", lightGray);
            UIManager.put("Viewport.background", lightGray);
            UIManager.put("TabbedPane.background", lightGray);
            UIManager.put("OptionPane.background", lightGray);
            UIManager.put("ComboBox.background", lightGray);
            UIManager.put("CheckBox.background", lightGray);
            UIManager.put("RadioButton.background", lightGray);
            UIManager.put("ToggleButton.background", lightGray);
            UIManager.put("Label.background", lightGray);
            UIManager.put("List.background", lightGray);
            UIManager.put("Table.background", lightGray);
            UIManager.put("Tree.background", lightGray);
            UIManager.put("Separator.background", lightGray);

            // Set text component backgrounds to white
            UIManager.put("TextField.background", white);
            UIManager.put("TextArea.background", white);
            UIManager.put("EditorPane.background", white);
            UIManager.put("FormattedTextField.background", white);
            UIManager.put("PasswordField.background", white);
            this.getContentPane().setBackground(new Color(242, 242, 242));

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Failed to set Motif Look and Feel.");
        }
    }

    void disable_cde_border() {
        for (Component c : this.getContentPane().getComponents()) {

            if (c instanceof JButton
                    || c instanceof JToggleButton
                    || c instanceof JCheckBox
                    || c instanceof JRadioButton) {

                c.setFocusable(false);
                ((AbstractButton) c).setFocusPainted(false);
            }

        }
    }

    void fixgtkfont() {
        if (UIManager.getLookAndFeel().getName().toLowerCase().contains("gtk")) {
            Font fixedFont = new Font("Inter", Font.PLAIN, 13).deriveFont(13.7f);
            UIDefaults defaults = UIManager.getLookAndFeelDefaults();
            Enumeration<Object> keys = defaults.keys();
            while (keys.hasMoreElements()) {
                Object key = keys.nextElement();
                Object value = defaults.get(key);
                if (key.toString().endsWith(".font") && value instanceof Font) {
                    UIManager.put(key, fixedFont);
                }
            }
        }
    }
    DefaultTableModel inmodel = new DefaultTableModel(
            new Object[]{"Icon", "Package", "Description", "Architecture", "", "RAW"}, 0) {
        @Override
        public Class<?> getColumnClass(int columnIndex) {
            switch (columnIndex) {
                case 0:
                    return ImageIcon.class;
                case 4:
                    return Boolean.class;
                default:
                    return String.class;
            }
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 4;
        }
    };
    DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Icon", "Package", "Description", "Architecture", "", "RAW"}, 0) {
        @Override
        public Class<?> getColumnClass(int columnIndex) {
            switch (columnIndex) {
                case 0:
                    return ImageIcon.class;
                case 4:
                    return Boolean.class;
                default:
                    return String.class;
            }
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 4;
        }
    };

    void formatcolumns() {
        onlinepackages.setModel(model);
        localpackages.setModel(inmodel);
        onlinepackages.getColumnModel().getColumn(0).setMaxWidth(40);
        onlinepackages.getColumnModel().getColumn(1).setMinWidth(130);
        onlinepackages.getColumnModel().getColumn(1).setMaxWidth(160);
        onlinepackages.getColumnModel().getColumn(2).setMinWidth(200);
        onlinepackages.getColumnModel().getColumn(3).setMinWidth(110);
        onlinepackages.getColumnModel().getColumn(3).setMaxWidth(90);
        onlinepackages.getColumnModel().getColumn(4).setPreferredWidth(22);
        onlinepackages.getColumnModel().getColumn(4).setMaxWidth(22);
        onlinepackages.getColumnModel().getColumn(5).setMinWidth(0);
        onlinepackages.getColumnModel().getColumn(5).setMaxWidth(0);
        onlinepackages.getColumnModel().getColumn(5).setPreferredWidth(0);
        onlinepackages.setShowVerticalLines(false);
        onlinepackages.setModel(model);
        localpackages.getTableHeader().setReorderingAllowed(false);
        localpackages.getColumnModel().getColumn(0).setMaxWidth(40);
        localpackages.getColumnModel().getColumn(1).setMinWidth(130);
        localpackages.getColumnModel().getColumn(1).setMaxWidth(160);
        localpackages.getColumnModel().getColumn(2).setMinWidth(200);
        localpackages.getColumnModel().getColumn(3).setMinWidth(110);
        localpackages.getColumnModel().getColumn(3).setMaxWidth(90);
        localpackages.getColumnModel().getColumn(4).setPreferredWidth(22);
        localpackages.getColumnModel().getColumn(4).setMaxWidth(22);
        localpackages.getColumnModel().getColumn(5).setMinWidth(0);
        localpackages.getColumnModel().getColumn(5).setMaxWidth(0);
        localpackages.getColumnModel().getColumn(5).setPreferredWidth(0);
        localpackages.setShowVerticalLines(false);
        localpackages.getTableHeader().setReorderingAllowed(false);
        for (int i = 0; i < onlinepackages.getColumnModel().getColumnCount(); i++) {
            onlinepackages.getColumnModel().getColumn(i).setResizable(false);
        }
        for (int y = 0; y < onlinepackages.getColumnModel().getColumnCount(); y++) {
            localpackages.getColumnModel().getColumn(y).setResizable(false);
        }
    }

    void exit() throws IOException, InterruptedException {
        boolean running = currentProcess != null && currentProcess.isAlive();
        if (running) {
            Toolkit.getDefaultToolkit().beep();
            int choice = JOptionPane.showConfirmDialog(this, "An operation is currently running.\nDo you want to exit?", "Confirm exit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.CANCEL_OPTION) {
                return;
            }
            cancelListing = true;
            if (currentProcess != null) {
                currentProcess.destroyForcibly();
            }
            if (currentThread != null) {
                currentThread.interrupt();
            }
            status.setText("dpkg --configure -a needs your permision...");
            Process fix = new ProcessBuilder("bash", "-c", "dpkg --configure -a").start();

            fix.waitFor();
            System.exit(0);
        } else {
            System.exit(0);
        }

    }

    private void initModelListener() {
        if (cListener != null) {
            model.removeTableModelListener(cListener);
        }
        cListener = e -> {
            if (e.getType() != TableModelEvent.UPDATE) {
                return;
            }
            int row = e.getFirstRow();
            int col = e.getColumn();
            if (col == 4 && row >= 0 && row < model.getRowCount()) {
                Boolean checked = (Boolean) model.getValueAt(row, 4);
                String rawPkg = (String) model.getValueAt(row, 5);
                if (rawPkg == null) {
                    return;
                }
                if (Boolean.TRUE.equals(checked)) {
                    toinstall.add(rawPkg);
                } else {
                    toinstall.remove(rawPkg);
                }
                if (toinstall.isEmpty()) {
                    installopt.setEnabled(false);
                    status.setText("Total packages: " + onlinepackages.getModel().getRowCount());
                } else {
                    installopt.setEnabled(true);
                    String inst = "To be installed: " + String.join(", ", toinstall);
                    if (inst.length() > 39) {
                        inst = inst.substring(0, 40).replaceAll(",\\s*$", "") + "...";
                    }
                    status.setText(inst);
                }
            }
        };
        model.addTableModelListener(cListener);
    }

    String getChecked() {
        return String.join(" ", toinstall);
    }

    private void initModelListenerLocal() {
        if (cListenerIn != null) {
            inmodel.removeTableModelListener(cListenerIn);
        }
        cListenerIn = e -> {
            if (e.getType() != TableModelEvent.UPDATE) {
                return;
            }
            int row = e.getFirstRow();
            int col = e.getColumn();
            if (col == 4 && row >= 0 && row < inmodel.getRowCount()) {
                Boolean checked = (Boolean) inmodel.getValueAt(row, 4);
                String rawPkg = (String) inmodel.getValueAt(row, 5);
                if (rawPkg == null) {
                    return;
                }
                if (Boolean.TRUE.equals(checked)) {
                    toremove.add(rawPkg);
                } else {
                    toremove.remove(rawPkg);
                }
                if (toremove.isEmpty()) {
                    rmopt.setEnabled(false);
                    status.setText("Total packages: " + localpackages.getModel().getRowCount());
                } else {
                    rmopt.setEnabled(true);
                    String remv = "To be removed: " + String.join(", ", toremove);
                    if (remv.length() > 39) {
                        remv = remv.substring(0, 40).replaceAll(",\\s*$", "") + "...";
                    }
                    status.setText(remv);
                }
            }
        };
        inmodel.addTableModelListener(cListenerIn);
    }

    String getCheckedLocal() {
        return String.join(" ", toremove);
    }

    void lock_ops(boolean state) {
        filem.setEnabled(state);
        editm.setEnabled(state);
        helpm.setEnabled(state);
        categories.setEnabled(state);
        categories2.setEnabled(state);
        insertdeb.setEnabled(state);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().clearGlobalFocusOwner();
    }

    void totalsize(String action) throws IOException {
        new Thread(() -> {
            try {
                String pkgs = action.equals("remove") ? getCheckedLocal() : getChecked();
                String cmd = "apt show " + pkgs + " 2>/dev/null | awk '/Installed-Size/ {sum += $2} END {printf \"%.2f MB\\n\", sum/1024}'";

                ProcessBuilder pb = new ProcessBuilder("bash", "-c", cmd);
                Process process = pb.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String result = reader.readLine();
                if (result != null && !result.isBlank()) {
                    SwingUtilities.invokeLater(()
                            -> totalsize.setText("Total size is " + result + " are you sure?")
                    );
                }
                process.waitFor();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    void dependends(String action) throws IOException {
        new Thread(() -> {
            try {
                String pkgs = action.equals("remove") ? getCheckedLocal() : getChecked();
                String cmd = "apt show " + pkgs + " 2>/dev/null | grep -E '^Depends:' | sed 's/Depends: //' | tr ',|' '\\n' | sed 's/ .*//' | grep -v '^$' | sort -u | paste -sd,";

                ProcessBuilder pb = new ProcessBuilder("bash", "-c", cmd);
                Process process = pb.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String deps = reader.readLine();
                if (deps != null && !deps.isBlank()) {
                    SwingUtilities.invokeLater(()
                            -> deplist.setListData(deps.split(","))
                    );
                }
                process.waitFor();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    String mapCategory(String menu) {
        if (menu == null) {
            return "";
        }

        switch (menu) {

            case "All":
                return "";

            case "Libraries":
                return "libs|libdevel|oldlibs";

            case "Tools":
                return "utils|admin|misc";

            case "Internet":
                return "net|web|mail|ftp|irc|browser";

            case "Games":
                return "games";

            case "Graphics":
                return "graphics|video";

            case "Office":
                return "editors|text|office";

            case "Binaries":
                return "utils|admin";

            case "Desktops":
                return "gnome|kde|xfce|lxde|mate|x11|desktop";

            default:
                return "";
        }
    }

    public ImageIcon getIconFromTheme(String name, String possible) throws IOException {
        try {
            Process p = new ProcessBuilder(
                    "bash", "-c", "gsettings get org.gnome.desktop.interface icon-theme | awk -F\"'\" '{print $2}'"
            ).start();
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String theme = br.readLine();
            p.waitFor();
            if (theme == null || theme.isBlank()) {
                return new ImageIcon(main.class.getResource("pkg.png"));
            }
            String iconName = name.toLowerCase();
            String path;
            if (!possible.equals("N/A")) {
                path = "/usr/share/icons/hicolor/16x16/apps/" + possible + ".png";
            } else {
                path = "/usr/share/icons/hicolor/16x16/apps/" + iconName + ".png";
            }

            File f = new File(path);
            if (f.exists()) {
                return new ImageIcon(path);
            }
        } catch (Exception ignored) {
        }
        return new ImageIcon(main.class.getResource("pkg.png"));
    }

    void dpkg_list(String category) throws IOException {
        if (listingTimer != null && listingTimer.isRunning()) {
            listingTimer.stop();
        }
        if (currentProcess != null) {
            currentProcess.destroyForcibly();
        }
        if (currentThread != null && currentThread.isAlive()) {
            currentThread.interrupt();
        }
        status.requestFocus();
        cancelListing = false;

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");
        String timestamp = dtf.format(LocalDateTime.now());
        log = log
                + "[<b>" + timestamp + "</b>] <font color='orange'>(" + category + ") Listing packages with apt-cache dumpavail...</font><br>";
        logtext.setText("<html>" + log + "</html>");
        jProgressBar1.setIndeterminate(false);
        jProgressBar1.show();
        localpackages.setEnabled(false);
        localpackages.setForeground(Color.GRAY);
        currentThread = new Thread(() -> {
            final Thread myThread = Thread.currentThread();
            SwingUtilities.invokeLater(() -> {
                DefaultTableModel smodel = (DefaultTableModel) localpackages.getModel();
                smodel.setRowCount(0);
                toremove.clear();
                rmopt.setEnabled(false);
            });
            lock_ops(false);
            status.setText("Listing packages...");
            try {
                String cat = mapCategory(category);

                String bashCommand
                        = "installed=$(dpkg -l | awk '/^ii/ {print $2}'); "
                        + "count=0; "
                        + "apt-cache dumpavail | awk -v cat=\"" + cat + "\" '"
                        + "BEGIN { pkg=\"\"; desc=\"\"; arch=\"\"; section=\"\" } "
                        + "/^Package:/ { pkg=$2 } "
                        + "/^Section:/ { section=$2 } "
                        + "/^Architecture:/ { arch=$2 } "
                        + "/^Description:/ { "
                        + "    desc=$0; sub(/^Description: /, \"\", desc); "
                        + "    while (getline nextLine && nextLine ~ /^ /) { "
                        + "        sub(/^ /, \"\", nextLine); desc = desc \" \" nextLine; "
                        + "    } "
                        + "} "
                        + "/^$/ { "
                        + "    if (pkg != \"\" && (cat == \"\" || tolower(section) ~ cat)) { "
                        + "        if (desc == \"\") desc=\"No description available\"; "
                        + "        if (arch == \"\") arch=\"unknown\"; "
                        + "        print pkg \"|\" desc \"|\" arch; "
                        + "    } "
                        + "    pkg=\"\"; desc=\"\"; arch=\"\"; section=\"\"; "
                        + "} "
                        + "' | while IFS=\"|\" read -r pkg desc arch; do "
                        + "    if echo \"$installed\" | grep -qx \"$pkg\"; then "
                        + "        pretty=$(grep -R \"Name=\" /usr/share/applications/ 2>/dev/null | grep -i \"$pkg\" | head -n1 | cut -d'=' -f2); "
                        + "        [ -z \"$pretty\" ] && pretty=\"$pkg\"; "
                        + "        icon=$(grep -R \"Icon=\" /usr/share/applications/ 2>/dev/null | grep -i \"$pkg\" | head -n1 | cut -d'=' -f2); "
                        + "        [ -z \"$icon\" ] && icon=\"N/A\"; "
                        + "        echo \"(${pretty})[${desc}]{${arch}}<${icon}>?${pkg}?\"; "
                        + "        count=$((count+1)); "
                        + "        [ $count -ge " + prefs.getInt("limit", 100) + " ] && break; "
                        + "    fi; "
                        + "done";

                ProcessBuilder pb = new ProcessBuilder("bash", "-c", bashCommand);
                currentProcess = pb.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()));
                String line;
                int totalLines = prefs.getInt("limit", 100);
                int currentLine = 0;
                List<String> results = new ArrayList<>();
                while (!cancelListing && !myThread.isInterrupted() && (line = reader.readLine()) != null) {
                    if (cancelListing || myThread.isInterrupted()) {
                        return;
                    }
                    results.add(line);
                    currentLine++;
                    int progress = (int) ((currentLine / (double) totalLines) * 100);
                    SwingUtilities.invokeLater(() -> {
                        if (!myThread.isInterrupted()) {
                            jProgressBar1.setValue(progress);
                        }
                    });
                    allmodel = (DefaultTableModel) localpackages.getModel();

                    String name = line.replaceAll("^\\((.*?)\\)\\[.*", "$1");
                    if (name.isEmpty()) {
                        name = "unknown";
                    }

                    String descr = line.replaceAll(".*\\[([^]]*)\\].*", "$1");
                    String arch = line.replaceAll(".*\\{([^}]*)\\}.*", "$1");
                    String raw = line.replaceAll(".*\\?([^?]*)\\?.*", "$1");
                    ImageIcon icon = getIconFromTheme(raw, line.replaceAll(".*\\<([^}]*)\\>.*", "$1"));
                    Boolean sel = false;

                    Object[] row = {icon, name, descr, arch, sel, raw};
                    if (cancelListing || myThread.isInterrupted()) {
                        if (currentProcess != null) {
                            currentProcess.destroyForcibly();
                        }
                        return;
                    }
                    SwingUtilities.invokeLater(() -> {
                        if (!myThread.isInterrupted()) {
                            allmodel.addRow(row);
                        }
                    });
                }
                currentProcess.waitFor();
                if (cancelListing || myThread.isInterrupted()) {
                    return;
                }
                currentProcess.waitFor();
                SwingUtilities.invokeLater(() -> status.setText("Done"));
                SwingUtilities.invokeLater(() -> jProgressBar1.setValue(100));
                SwingUtilities.invokeLater(() -> localpackages.setEnabled(true));
                SwingUtilities.invokeLater(() -> localpackages.setForeground(Color.BLACK));

                listingTimer = new javax.swing.Timer(1000, e -> {
                    jProgressBar1.setVisible(false);
                    jProgressBar1.revalidate();
                    jProgressBar1.repaint();

                    status.setText("Total pacakges: " + localpackages.getModel().getRowCount());
                });
                listingTimer.setRepeats(false);
                listingTimer.start();

            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                initModelListenerLocal();
                lock_ops(true);
                SwingUtilities.invokeLater(() -> {
                    log += "<font color='#006400'>Done listing packages...</font><br>";
                    logtext.setText("<html>" + log + "</html>");

                    categories2.requestFocus();
                });
            }
        });
        currentThread.start();
        formatcolumns();

    }

    void apt_list(String category) throws IOException {
        if (listingTimer != null && listingTimer.isRunning()) {
            listingTimer.stop();
        }
        if (currentProcess != null) {
            currentProcess.destroyForcibly();
        }
        if (currentThread != null && currentThread.isAlive()) {
            currentThread.interrupt();
        }

        cancelListing = false;

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");
        String timestamp = dtf.format(LocalDateTime.now());
        log = log
                + "[<b>" + timestamp + "</b>] <font color='orange'>(" + category + ") Listing packages with apt-cache dumpavail...</font><br>";
        logtext.setText("<html>" + log + "</html>");
        jProgressBar1.setIndeterminate(false);
        jProgressBar1.show();
        onlinepackages.setEnabled(false);
        onlinepackages.setForeground(Color.GRAY);
        currentThread = new Thread(() -> {
            final Thread myThread = Thread.currentThread();
            SwingUtilities.invokeLater(() -> {
                DefaultTableModel smodel = (DefaultTableModel) onlinepackages.getModel();
                smodel.setRowCount(0);
                toinstall.clear();
                installopt.setEnabled(false);
            });
            lock_ops(false);
            status.setText("Listing packages...");
            try {
                String cat = mapCategory(category);
                String bashCommand
                        = "installed=$(dpkg -l | awk '/^ii/ {print $2}'); "
                        + "count=0; "
                        + "apt-cache dumpavail | awk -v cat=\"" + cat + "\" '"
                        + "BEGIN { pkg=\"\"; desc=\"\"; arch=\"\"; section=\"\" } "
                        + "/^Package:/ { pkg=$2 } "
                        + "/^Section:/ { section=$2 } "
                        + "/^Architecture:/ { arch=$2 } "
                        + "/^Description:/ { "
                        + "    desc=$0; sub(/^Description: /, \"\", desc); "
                        + "    while (getline nextLine && nextLine ~ /^ /) { "
                        + "        sub(/^ /, \"\", nextLine); desc = desc \" \" nextLine; "
                        + "    } "
                        + "} "
                        + "/^$/ { "
                        + "    if (pkg != \"\" && (cat == \"\" || tolower(section) ~ cat)) { "
                        + "        if (desc == \"\") desc=\"No description available\"; "
                        + "        if (arch == \"\") arch=\"unknown\"; "
                        + "        print pkg \"|\" desc \"|\" arch; "
                        + "    } "
                        + "    pkg=\"\"; desc=\"\"; arch=\"\"; section=\"\"; "
                        + "} "
                        + "' | while IFS=\"|\" read -r pkg desc arch; do "
                        + "    if ! echo \"$installed\" | grep -qx \"$pkg\"; then "
                        + "        pretty=$(grep -R \"Name=\" /usr/share/applications/ 2>/dev/null | grep -i \"$pkg\" | head -n1 | cut -d'=' -f2); "
                        + "        [ -z \"$pretty\" ] && pretty=\"$pkg\"; "
                        + "        icon=$(grep -R \"Icon=\" /usr/share/applications/ 2>/dev/null | grep -i \"$pkg\" | head -n1 | cut -d'=' -f2); "
                        + "        [ -z \"$icon\" ] && icon=\"N/A\"; "
                        + "        echo \"(${pretty})[${desc}]{${arch}}<${icon}>?${pkg}?\"; "
                        + "        count=$((count+1)); "
                        + "        [ $count -ge " + prefs.getInt("limit", 100) + " ] && break; "
                        + "    fi; "
                        + "done";

                ProcessBuilder pb = new ProcessBuilder("bash", "-c", bashCommand);
                currentProcess = pb.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()));
                String line;
                int totalLines = prefs.getInt("limit", 100);
                int currentLine = 0;
                List<String> results = new ArrayList<>();
                while (!cancelListing && !myThread.isInterrupted() && (line = reader.readLine()) != null) {
                    if (cancelListing || myThread.isInterrupted()) {
                        return;
                    }
                    results.add(line);
                    currentLine++;
                    int progress = (int) ((currentLine / (double) totalLines) * 100);
                    SwingUtilities.invokeLater(() -> {
                        if (!myThread.isInterrupted()) {
                            jProgressBar1.setValue(progress);
                        }
                    });
                    allmodel = (DefaultTableModel) onlinepackages.getModel();

                    String name = line.replaceAll("^\\((.*?)\\)\\[.*", "$1");
                    if (name.isEmpty()) {
                        name = "unknown";
                    }

                    String descr = line.replaceAll(".*\\[([^]]*)\\].*", "$1");
                    String arch = line.replaceAll(".*\\{([^}]*)\\}.*", "$1");
                    String raw = line.replaceAll(".*\\?([^?]*)\\?.*", "$1");
                    ImageIcon icon = getIconFromTheme(raw, line.replaceAll(".*\\<([^}]*)\\>.*", "$1"));
                    Boolean sel = false;

                    Object[] row = {icon, name, descr, arch, sel, raw};
                    if (cancelListing || myThread.isInterrupted()) {
                        if (currentProcess != null) {
                            currentProcess.destroyForcibly();
                        }
                        return;
                    }
                    SwingUtilities.invokeLater(() -> {
                        if (!myThread.isInterrupted()) {
                            allmodel.addRow(row);
                        }
                    });
                }
                currentProcess.waitFor();
                if (cancelListing || myThread.isInterrupted()) {
                    return;
                }
                currentProcess.waitFor();
                SwingUtilities.invokeLater(() -> status.setText("Done"));
                SwingUtilities.invokeLater(() -> jProgressBar1.setValue(100));
                SwingUtilities.invokeLater(() -> onlinepackages.setEnabled(true));
                SwingUtilities.invokeLater(() -> onlinepackages.setForeground(Color.BLACK));

                javax.swing.Timer t = new javax.swing.Timer(1000, e -> {
                    jProgressBar1.setVisible(false);
                    jProgressBar1.revalidate();
                    jProgressBar1.repaint();
                    status.setText("Total pacakges: " + onlinepackages.getModel().getRowCount());
                });
                t.setRepeats(false);
                t.start();

            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                initModelListener();
                lock_ops(true);
                SwingUtilities.invokeLater(() -> {
                    log += "<font color='#006400'>Done listing packages...</font><br>";
                    logtext.setText("<html>" + log + "</html>");
                    categories.requestFocus();
                });
            }
        });
        currentThread.start();
        formatcolumns();

    }

    void apt_search(String query, boolean bydescr, boolean byname) throws IOException {
        if (query == null || query.isBlank()) {
            return;
        }
        cancelListing = false;
        JTable curTable = jTabbedPane1.getSelectedIndex() == 1 ? localpackages : onlinepackages;
        if (jTabbedPane1.getSelectedIndex() > 1) {
            return;
        }
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");
        String timestamp = dtf.format(LocalDateTime.now());
        log = log
                + "[<b>" + timestamp + "</b>] <font color='orange'>Searching for \"" + query + "\" with apt-cache dumpavail...</font><br>";
        logtext.setText("<html>" + log + "</html>");
        lock_ops(false);
        jProgressBar1.setIndeterminate(false);
        jProgressBar1.show();
        curTable.setEnabled(false);
        curTable.setForeground(Color.GRAY);
        currentThread = new Thread(() -> {
            jProgressBar1.setValue(0);
            status.setText("Searching for " + query + "...");
            List<String> results = new ArrayList<>();
            try {
                bashCommand
                        = "installed=$(dpkg -l | awk '/^ii/ {print $2}'); "
                        + "desktop_cache=$(mktemp); "
                        + "grep -R \"^Name=\\|^Icon=\" /usr/share/applications/ 2>/dev/null | "
                        + "awk -F= '/^Name=/ {name=$2} /^Icon=/ && name!=\"\" {print name\"|\"$2; name=\"\"}' > \"$desktop_cache\"; "
                        + "apt-cache dumpavail | awk -v q=\"" + query + "\" -v byname=" + (byname ? "1" : "0") + " -v bydescr=" + (bydescr ? "1" : "0") + " ' "
                        + "/^Package:/ {pkg=$2} "
                        + "/^Description:/ && desc==\"\" {sub(/^.*: /,\"\",$0); desc=$0} "
                        + "/^Architecture:/ {arch=$2} "
                        + "/^$/ { "
                        + "  if (pkg!=\"\") { "
                        + "    found = (index(pkg,q)>0); "
                        + "    if (bydescr && index(desc,q)>0) found=1; "
                        + "    if (found) print pkg \"|\" desc \"|\" arch "
                        + "  } "
                        + "  pkg=\"\"; desc=\"\"; arch=\"\" "
                        + "}' | head -n 700 | while IFS='|' read -r pkg desc arch; do "
                        + "  if " + (jTabbedPane1.getSelectedIndex() == 0 ? "!" : "") + " echo \"$installed\" | grep -qx \"$pkg\"; then "
                        + "    pretty=$(grep -i \"|$pkg$\" \"$desktop_cache\" | head -n1 | cut -d'|' -f1); "
                        + "    [ -z \"$pretty\" ] && pretty=\"$pkg\"; "
                        + "    icon=$(grep -i \"|$pkg$\" \"$desktop_cache\" | head -n1 | cut -d'|' -f2); "
                        + "    [ -z \"$icon\" ] && icon=\"N/A\"; "
                        + "    echo \"(${pretty})[${desc}]{${arch}}<${icon}>?${pkg}?\"; "
                        + "  fi "
                        + "done; "
                        + "rm -f \"$desktop_cache\"";

                ProcessBuilder pb = new ProcessBuilder("bash", "-c", bashCommand);
                currentProcess = pb.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()));
                String line;
                int totalLines = 900;
                int currentLine = 0;
                SwingUtilities.invokeLater(() -> {
                    DefaultTableModel smodel = (DefaultTableModel) curTable.getModel();
                    toinstall.clear();
                    toremove.clear();
                    installopt.setEnabled(false);
                    rmopt.setEnabled(false);
                    smodel.setRowCount(0);
                });
                while ((line = reader.readLine()) != null) {
                    results.add(line);
                    currentLine++;
                    int progress = (int) ((currentLine / (double) totalLines) * 100);
                    SwingUtilities.invokeLater(() -> jProgressBar1.setValue(progress));
                    DefaultTableModel smodel = (DefaultTableModel) curTable.getModel();

                    String name = line.replaceAll("^\\((.*?)\\)\\[.*", "$1");
                    if (line.replaceAll("^\\((.*?)\\)\\[.*", "$1").isEmpty()) {
                        name = "unknown";
                    }

                    String descr = line.replaceAll(".*\\[([^]]*)\\].*", "$1");
                    String arch = line.replaceAll(".*\\{([^}]*)\\}.*", "$1");
                    String raw = line.replaceAll(".*\\?([^?]*)\\?.*", "$1");
                    ImageIcon icon = getIconFromTheme(raw, line.replaceAll(".*\\<([^}]*)\\>.*", "$1"));
                    Boolean sel = false;
                    Object[] row = {icon, name, descr, arch, sel, raw};
                    if (cancelListing) {
                        if (currentProcess != null) {
                            currentProcess.destroyForcibly();
                        }
                        return;
                    }
                    SwingUtilities.invokeLater(() -> smodel.addRow(row));

                }
                currentProcess.waitFor();
                SwingUtilities.invokeLater(() -> status.setText("Done"));
                SwingUtilities.invokeLater(() -> jProgressBar1.setValue(100));
                SwingUtilities.invokeLater(() -> curTable.setEnabled(true));
                SwingUtilities.invokeLater(() -> curTable.setForeground(Color.BLACK));
                SwingUtilities.invokeLater(() -> {
                    if (curTable == localpackages) {
                        categories2.clearSelection();
                    } else {
                        categories.clearSelection();
                    }
                });
                javax.swing.Timer t = new javax.swing.Timer(1000, e -> {
                    jProgressBar1.hide();
                    status.setText("Total pacakges: " + curTable.getModel().getRowCount());
                });
                t.setRepeats(false);
                t.start();

                boolean noResults = results.isEmpty();
                SwingUtilities.invokeLater(() -> {
                    if (noResults) {

                        log = log + "<font color='red'>No packages listed...</font><br>";
                        logtext.setText("<html>" + log + "</html>");

                        String newQuery = (String) JOptionPane.showInputDialog(
                                this,
                                "No search results found:",
                                "Search",
                                JOptionPane.PLAIN_MESSAGE,
                                null,
                                null,
                                "Search packages..."
                        );

                        if (newQuery == null || newQuery.isBlank() || newQuery.equals("Search packages...")) {
                            lock_ops(true);
                            curTable.setEnabled(true);
                            curTable.setForeground(Color.BLACK);
                            jProgressBar1.setValue(0);
                            jProgressBar1.hide();
                            return;
                        }

                        try {
                            apt_search(newQuery, bydescr, byname);
                        } catch (IOException ex) {
                            Logger.getLogger(main.class.getName()).log(Level.SEVERE, null, ex);
                        }
                        return;
                    }

                    if (jTabbedPane1.getSelectedIndex() == 1) {
                        initModelListenerLocal();
                    } else if (jTabbedPane1.getSelectedIndex() == 0) {
                        initModelListener();
                    }
                    lock_ops(true);

                    log = log + "<font color='#006400'>Done listing packages...</font><br>";

                    logtext.setText("<html>" + log + "</html>");
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        currentThread.start();
        formatcolumns();

    }

    void isOSCompatible() {
        //ΕΛΕΝΧΩ ΑΝ OSNAME ΕΙΝΑΙ LINUX
        //ΕΛΕΝΧΩ ΑΝ ΤΟ ETC OS RELEASE ΠΕΡΙΕΧΕΙ ΤΙΣ ΛΕΞΕΙΣ "debian" Η "ubuntu"
        //ΕΛΕΝΧΩ ΑΝ ΤΟ /usr/bin/apt ΥΠΑΡΧΕΙ ΣΑΝ ΑΡΧΕΙΟ
        //ΑΝ ΟΛΑ ΑΥΤΑ ΕΙΝΑΙ ΟΚ ΤΟΤΕ ΞΕΚΙΝΑ ΤΟ ΠΡΟΓΡΑΜΜΑ ΑΛΛΙΩΣ ΒΓΑΛΕ ERROR MESSAGEBOX ΟΤΙ ΔΕΝ ΜΠΟΡΕΙ ΝΑ ΤΡΕΞΕΙ 
        //ΣΕ NON DEBIAN SYSTEMS :)
        if (!System.getProperty("os.name").toLowerCase().contains("linux")) {
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this, "This app is specifically built for linux systems and its not compatible with your oparating system", "Compatibility error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        try {
            String content = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("/etc/os-release"))).toLowerCase();
            if (!content.contains("debian") && !content.contains("ubuntu")) {
                Toolkit.getDefaultToolkit().beep();
                JOptionPane.showMessageDialog(this, "This app is specifically built for debian or ubuntu based distributions", "Compatibility error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }

        } catch (Exception e) {
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this, "Cannot read /etc/os-release, thus this app is unable to tell if you distribution is compatible and cannot start on your system safely", "Compatibility Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        File apt = new File("/usr/bin/apt");
        if (!apt.exists() || !apt.canExecute()) {
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this, "The apt binary cannot be found on /usr/bin/apt, thus the app cannot start safely", "Backend Error", JOptionPane.ERROR_MESSAGE);

            System.exit(1);
        }
    }

    void scrolllog() {
        JViewport vp = jScrollPane3.getViewport();
        Component view = vp.getView();
        vp.setViewPosition(new Point(0, view.getHeight()));
    }

    private boolean upgrb(String line) {

        Matcher m = PMSTATUS.matcher(line);
        if (m.find()) {

            if (!dpkgProgressStarted) {
                dpkgProgressStarted = true;
                SwingUtilities.invokeLater(() -> {
                    jProgressBar1.setIndeterminate(false);
                    jProgressBar1.setValue(0);
                });

            }
            double pct = Double.parseDouble(m.group(1));
            int percent = (int) Math.round(pct);
            if (percent != lastPercent) {
                lastPercent = percent;
                SwingUtilities.invokeLater(()
                        -> jProgressBar1.setValue(percent)
                );
            }
            return true;
        }
        return false;
    }

    void moveRow(DefaultTableModel from, DefaultTableModel to, int rowIndex) {
        int columnCount = from.getColumnCount();
        Object[] rowData = new Object[columnCount];
        for (int i = 0; i < columnCount; i++) {
            rowData[i] = from.getValueAt(rowIndex, i);
        }
        from.removeRow(rowIndex);
        rowData[4] = false;
        if (rowIndex <= to.getRowCount()) {
            to.insertRow(rowIndex, rowData);
        } else {
            to.addRow(rowData);
        }
    }

    void apt(String arg) {
        String repo = null;
        String laction;
        String saction;
        switch (arg) {
            case "install":
                laction = "Calling apt for package instalation...";
                saction = "Installing requested packages...";
                break;
            case "remove":
                laction = "Calling apt for package removal...";
                saction = "Removing requested packages...";
                break;
            case "update":
                laction = "Calling apt for package update...";
                saction = "Updating necessary packages...";
                break;
            case "upgrade":
                laction = "Calling apt for system upgrade...";
                saction = "Upgrading the system...";
                break;
            case "repoadd":
                repo = (String) JOptionPane.showInputDialog(this, "Paste or insert repository name: ", "Add repository", JOptionPane.PLAIN_MESSAGE, null, null, "ppa:some/ppa");
                if (repo == null || repo.isBlank()) {
                    return;
                }
                laction = "";
                saction = "Adding repository...";
                break;
            case "reporm":
                repo = (String) JOptionPane.showInputDialog(this, "Paste or insert repository name: ", "Remove repository", JOptionPane.PLAIN_MESSAGE, null, null, "ppa:some/ppa");
                if (repo == null || repo.isBlank()) {
                    return;
                }
                laction = "";
                saction = "Removing repository...";
                break;
            default:
                repo = "";
                throw new RuntimeException("Invalid option " + arg + ". Cannot proceed");

        }
        if (listingTimer != null && listingTimer.isRunning()) {
            listingTimer.stop();
        }
        SwingUtilities.invokeLater(() -> {
            jProgressBar1.setValue(0);
            jProgressBar1.setIndeterminate(true);
            jProgressBar1.setVisible(true);
            jTabbedPane1.setEnabledAt(0, false);
            jTabbedPane1.setEnabledAt(1, false);
            jTabbedPane1.setSelectedIndex(2);
        });
        //pkexec env DEBIAN_FRONTEND=noninteractive apt install -y packag1 pacakg2 etc
        //ΑΥΤΟ ΧΡΗΣΙΜΟΠΟΙΩ ΚΑΙ ΕΙΜΑΙ ΟΚ
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");
        String timestamp = dtf.format(LocalDateTime.now());

        SwingUtilities.invokeLater(() -> {
            log = log + "[<b>" + timestamp + "</b>] <font color='orange'>" + laction + "</font><br>";
            logtext.setText("<html>" + log + "</html>");
            logtext.revalidate();
            logtext.repaint();
            scrolllog();
        });

        lock_ops(false);
        jProgressBar1.show();
        onlinepackages.setEnabled(false);
        onlinepackages.setForeground(Color.GRAY);
        final String rp = repo;
        new Thread(() -> {
            SwingUtilities.invokeLater(() -> {

                jProgressBar1.setValue(0);
                status.setText(saction);
            });
            try {
                if (arg.equals("repoadd")) {
                    bashCommand
                            = "env DEBIAN_FRONTEND=noninteractive "
                            + "add-apt-repository -y " + rp;
                } else if (arg.equals("reporm")) {
                    bashCommand
                            = "env DEBIAN_FRONTEND=noninteractive "
                            + "add-apt-repository -r -y " + rp;
                } else {
                    String prefix = usePkexec ? "pkexec " : "";
                    String target;
                    if (arg.equals("install") && debPaths != null && debPaths.length > 0) {
                        List<String> quoted = new ArrayList<>();
                        for (String p : debPaths) {
                            quoted.add("\"" + p.replace("\"", "\\\"") + "\"");
                        }
                        target = String.join(" ", quoted);
                    } else {
                        target = arg.equals("remove") ? getCheckedLocal() : getChecked();
                    }
                    bashCommand
                            = prefix + "env DEBIAN_FRONTEND=noninteractive "
                            + "apt-get " + arg + " -y -o APT::Status-Fd=1 "
                            + target;

                }
                ProcessBuilder pb = new ProcessBuilder("bash", "-c", bashCommand);
                pb.redirectErrorStream(true);
                Process process = pb.start();
                currentProcess = process;
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                int currentLine = 0;
                dpkgProgressStarted = false;
                lastPercent = -1;
                while ((line = reader.readLine()) != null) {
                    if (upgrb(line)) {
                        continue;
                    }

                    String trimmed = line.trim();
                    SwingUtilities.invokeLater(() -> {
                        log += trimmed + "<br>";
                        logtext.setText("<html>" + log + "</html>");
                        logtext.revalidate();
                        logtext.repaint();
                        scrolllog();
                    });

                    currentLine++;

                }
                process.waitFor();
                currentProcess = null;
                currentThread = null;
                SwingUtilities.invokeLater(() -> status.setText("Done"));
                SwingUtilities.invokeLater(() -> jProgressBar1.setValue(100));
                SwingUtilities.invokeLater(() -> onlinepackages.setEnabled(true));
                SwingUtilities.invokeLater(() -> onlinepackages.setForeground(Color.BLACK));
                SwingUtilities.invokeLater(() -> jTabbedPane1.setEnabledAt(0, true));
                SwingUtilities.invokeLater(() -> jTabbedPane1.setEnabledAt(1, true));
                javax.swing.Timer t = new javax.swing.Timer(1000, e -> {
                    jProgressBar1.setIndeterminate(false);
                    jProgressBar1.setValue(0);
                    jProgressBar1.setVisible(false);

                    dpkgProgressStarted = false;
                    lastPercent = -1;

                    status.setText("Operation finished");
                });
                t.setRepeats(false);
                t.start();

            } catch (Exception e) {
                e.printStackTrace();
            } finally {

                if (arg.equals("install") || arg.equals("remove")) {
                    DefaultTableModel from = arg.equals("install")
                            ? (DefaultTableModel) onlinepackages.getModel()
                            : (DefaultTableModel) localpackages.getModel();
                    DefaultTableModel to = arg.equals("install")
                            ? (DefaultTableModel) localpackages.getModel()
                            : (DefaultTableModel) onlinepackages.getModel();

                    for (int row = from.getRowCount() - 1; row >= 0; row--) {
                        Boolean checked = (Boolean) from.getValueAt(row, 4);
                        if (Boolean.TRUE.equals(checked)) {
                            String rawPkg = (String) from.getValueAt(row, 5);
                            boolean sameCategory = categories.getSelectedIndex() == categories2.getSelectedIndex();

                            if (arg.equals("install")) {
                                if (sameCategory) {
                                    moveRow(from, to, row);
                                } else {
                                    from.removeRow(row);
                                }
                            } else {
                                if (sessionDebs.remove(rawPkg) || !isAvailableOnline(rawPkg)) {
                                    from.removeRow(row);
                                } else if (sameCategory) {
                                    moveRow(from, to, row);
                                } else {
                                    from.removeRow(row);
                                }
                            }
                        }
                    }

                    // Add newly installed local .deb files into Installed Packages
                    if (arg.equals("install") && debPaths != null && !logtext.getText().contains("E:")) {
                        DefaultTableModel installedModel = (DefaultTableModel) localpackages.getModel();
                        DefaultTableModel availableModel = (DefaultTableModel) onlinepackages.getModel();

                        for (String path : debPaths) {
                            try {
                                Process p = new ProcessBuilder("dpkg-deb", "-I", path).start();
                                BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
                                String line;
                                String pkgName = "";
                                String desc = "Local Debian package";
                                String arch = "unknown";

                                while ((line = reader.readLine()) != null) {
                                    line = line.trim();
                                    if (line.startsWith("Package:")) {
                                        pkgName = line.substring(8).trim();
                                    } else if (line.startsWith("Description:")) {
                                        desc = line.substring(12).trim();
                                    } else if (line.startsWith("Architecture:")) {
                                        arch = line.substring(13).trim();
                                    }
                                }
                                p.waitFor();

                                if (!pkgName.isEmpty()) {
                                    sessionDebs.add(pkgName);
                                    for (int r = availableModel.getRowCount() - 1; r >= 0; r--) {
                                        if (pkgName.equals(availableModel.getValueAt(r, 5))) {
                                            final int rowToRemove = r;
                                            SwingUtilities.invokeLater(() -> availableModel.removeRow(rowToRemove));
                                        }
                                    }

                                    boolean exists = false;
                                    for (int r = 0; r < installedModel.getRowCount(); r++) {
                                        if (pkgName.equals(installedModel.getValueAt(r, 5))) {
                                            exists = true;
                                            break;
                                        }
                                    }

                                    if (!exists) {
                                        ImageIcon icon = getIconFromTheme(pkgName, "N/A");
                                        final Object[] newRow = {icon, pkgName, desc, arch, false, pkgName};
                                        SwingUtilities.invokeLater(() -> installedModel.insertRow(0, newRow));
                                    }
                                }
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }
                        }
                    }

                    SwingUtilities.invokeLater(() -> {
                        toinstall.clear();
                        toremove.clear();
                        rmopt.setEnabled(false);
                        installopt.setEnabled(false);
                    });
                }

                initModelListener();
                initModelListenerLocal();
                lock_ops(true);

                SwingUtilities.invokeLater(() -> {
                    if (logtext.getText().contains("E:")) {
                        log += "<font color='red'>Operation failed...</font><br>";
                        logtext.setText("<html>" + log + "</html>");
                        logtext.revalidate();
                        logtext.repaint();
                    } else {
                        log += "<font color='#006400'>Operation finished...</font><br>";
                        logtext.setText("<html>" + log + "</html>");
                        logtext.revalidate();
                        logtext.repaint();
                    }
                    SwingUtilities.invokeLater(() -> {
                        scrolllog();
                    });
                });
                debPaths = null;
                usePkexec = true;
            }
        }).start();
    }

    private static void applyHoverInvert(JMenu menu) {
        for (Component comp : menu.getMenuComponents()) {
            if (comp instanceof JMenuItem) {
                JMenuItem item = (JMenuItem) comp;

                Icon icon = item.getIcon();
                if (icon instanceof ImageIcon) {
                    ImageIcon imageIcon = (ImageIcon) icon;

                    BufferedImage original = new BufferedImage(
                            imageIcon.getIconWidth(),
                            imageIcon.getIconHeight(),
                            BufferedImage.TYPE_INT_ARGB
                    );
                    Graphics g = original.getGraphics();
                    imageIcon.paintIcon(null, g, 0, 0);
                    g.dispose();

                    BufferedImage inverted = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    for (int y = 0; y < original.getHeight(); y++) {
                        for (int x = 0; x < original.getWidth(); x++) {
                            int rgba = original.getRGB(x, y);
                            Color col = new Color(rgba, true);
                            col = new Color(255 - col.getRed(), 255 - col.getGreen(), 255 - col.getBlue(), col.getAlpha());
                            inverted.setRGB(x, y, col.getRGB());
                        }
                    }

                    item.getModel().addChangeListener(e -> {

                        MenuElement[] path = MenuSelectionManager
                                .defaultManager()
                                .getSelectedPath();

                        boolean menuOpen = false;

                        for (MenuElement element : path) {
                            if (element == item) {
                                menuOpen = true;
                                break;
                            }
                        }

                        if (item.isEnabled()
                                && (item.getModel().isArmed() || menuOpen)) {
                            item.setIcon(new ImageIcon(inverted));
                        } else {
                            item.setIcon(imageIcon);
                        }
                    });
                }
            } else if (comp instanceof JMenu) {
                applyHoverInvert((JMenu) comp); // recursively handle submenus
            }
        }
    }

    public main(String[] args) throws Exception, IOException, ClassNotFoundException, InstantiationException, IllegalAccessException, UnsupportedLookAndFeelException, java.lang.Exception {
        int mode;
        int limit = 300;
        int listingLimit = prefs.getInt("limit", 100); // default 500

        // if (isDpkgRunning()) {
        //System.exit(0);
        // }
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        List<String> argList = Arrays.asList(args);
        if (argList.contains("-legacyui")) {
            make_motif_light();
            disable_cde_border();
            mode = 1;
        } else if (argList.contains("-forcegtk")) {
            UIManager.setLookAndFeel("com.sun.java.swing.plaf.gtk.GTKLookAndFeel");
            fixgtkfont();
            mode = 2;
        } else {
            mode = 3;
            FlatLightLaf.setGlobalExtraDefaults(Collections.singletonMap("@accentColor", "#2285E1"));
            UIManager.put("TabbedPane.contentAreaColor", new Color(245, 245, 245));
            UIManager.put("TabbedPane.underlineColor", new Color(0x2285E1));
            UIManager.put("TabbedPane.inactiveUnderlineColor", new Color(0x2285E1));
            UIManager.put("Table.selectionBackground", new Color(0xD3D3D3));
            UIManager.put("Table.selectionForeground", Color.BLACK);
            UIManager.put("Table.cellFocusColor", new Color(0xD3D3D3));
            UIManager.put("MenuBar.border", BorderFactory.createEmptyBorder());
            UIManager.put("MenuBar.borderColor", new Color(0, 0, 0, 0));
            UIManager.put("ScrollBar.width", 11);
            UIManager.put("CheckBox.icon.selectedBackground", new Color(0x4E9DE7));
            UIManager.put("CheckBox.icon.checkmarkColor", Color.WHITE);
            UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
            UIManager.put("List.selectionInactiveBackground", new Color(211, 211, 211));
            UIManager.put("List.selectionInactiveForeground", Color.BLACK);
            UIManager.put("List.selectionInactiveBackground", new Color(0x2285E1));
            UIManager.put("List.selectionInactiveForeground", Color.WHITE);

            FlatLightLaf.setup();
            fixgtkfont();
        }
        isOSCompatible();

        this.setIconImage(new ImageIcon(main.class
                .getResource("icon.png")).getImage());

        initComponents();
        categories.setFocusable(false);
        categories2.setFocusable(false);
        jScrollPane3.getVerticalScrollBar().setUnitIncrement(24);

        switch (listingLimit) {
            case 100:
                n100.setSelected(true);
                n200.setSelected(false);
                n300.setSelected(false);
                n400.setSelected(false);
                n500.setSelected(false);
                break;
            case 200:
                n100.setSelected(false);
                n200.setSelected(true);
                n300.setSelected(false);
                n400.setSelected(false);
                n500.setSelected(false);
                break;
            case 300:
                n100.setSelected(false);
                n200.setSelected(false);
                n300.setSelected(true);
                n400.setSelected(false);
                n500.setSelected(false);
                break;
            case 400:
                n100.setSelected(false);
                n200.setSelected(false);
                n300.setSelected(false);
                n400.setSelected(true);
                n500.setSelected(false);
                break;
            case 500:
                n100.setSelected(false);
                n200.setSelected(false);
                n300.setSelected(false);
                n400.setSelected(false);
                n500.setSelected(true);
                break;

        }
        this.setLocationRelativeTo(null);
        SwingUtilities.invokeLater(() -> {
            insertdeb.addActionListener(evt -> insertdebActionPerformed(evt));
            List<String> cliDebs = new ArrayList<>();
            for (String arg : args) {
                if ("-legacyui".equals(arg) || "-forcegtk".equals(arg)) {
                    continue;
                }
                File f = new File(arg);
                if (!arg.toLowerCase().endsWith(".deb") || !f.exists() || !f.isFile()) {
                    JOptionPane.showMessageDialog(this, "Cannot read such file, expected a .deb extension", "Invalid file opened", JOptionPane.ERROR_MESSAGE);
                    cliDebs.clear();
                    break;
                }
                cliDebs.add(f.getAbsolutePath());
            }

            if (!cliDebs.isEmpty()) {
                debPaths = cliDebs.toArray(new String[0]);
                usePkexec = true;
                insertdeb.setEnabled(true);
                final String[] startupDebs = debPaths;
                SwingUtilities.invokeLater(() -> openDebDialog(startupDebs));
            } else {
                SwingUtilities.invokeLater(() -> {
                    categories.setSelectedIndex(1);
                });
            }

        });

        jToolBar1.setFloatable(false);
        if (legacy) {
            disable_cde_border();
        }

        DefaultListModel<String> m = new DefaultListModel<>();

        ListModel<String> old = categories.getModel();
        for (int i = 0; i < old.getSize(); i++) {
            m.addElement(old.getElementAt(i));
        }

        categories.setModel(m);
        categories.setSelectedIndex(1);
        Color hover = UIManager.getColor("MenuItem.selectionForeground");
        if (mode == 3 || (hover != null && hover.getRed() > 240 && hover.getGreen() > 240 && hover.getBlue() > 240)) {
            applyHoverInvert(filem);
            applyHoverInvert(editm);
            applyHoverInvert(helpm);
        }
        // onlinepackages.removeColumn(onlinepackages.getColumnModel().getColumn(5));
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Confirm = new javax.swing.JDialog();
        confirmtitle = new javax.swing.JLabel();
        checked = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        ok = new javax.swing.JButton();
        cancel = new javax.swing.JButton();
        totalsize = new javax.swing.JLabel();
        jScrollPane4 = new javax.swing.JScrollPane();
        deplist = new javax.swing.JList<>();
        jLabel4 = new javax.swing.JLabel();
        about = new javax.swing.JDialog();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jvm = new javax.swing.JLabel();
        jToolBar1 = new javax.swing.JToolBar();
        filler3 = new javax.swing.Box.Filler(new java.awt.Dimension(7, 0), new java.awt.Dimension(7, 0), new java.awt.Dimension(7, 32767));
        status = new javax.swing.JLabel();
        filler1 = new javax.swing.Box.Filler(new java.awt.Dimension(0, 0), new java.awt.Dimension(0, 0), new java.awt.Dimension(32767, 0));
        jProgressBar1 = new javax.swing.JProgressBar();
        filler2 = new javax.swing.Box.Filler(new java.awt.Dimension(7, 0), new java.awt.Dimension(7, 0), new java.awt.Dimension(7, 32767));
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel1 = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        categories = new javax.swing.JList<>();
        jScrollPane2 = new javax.swing.JScrollPane();
        onlinepackages = new javax.swing.JTable();
        jPanel3 = new javax.swing.JPanel();
        jScrollPane5 = new javax.swing.JScrollPane();
        localpackages = new javax.swing.JTable();
        jScrollPane6 = new javax.swing.JScrollPane();
        categories2 = new javax.swing.JList<>();
        jScrollPane3 = new javax.swing.JScrollPane();
        logtext = new javax.swing.JLabel();
        jMenuBar1 = new javax.swing.JMenuBar();
        filem = new javax.swing.JMenu();
        installopt = new javax.swing.JMenuItem();
        rmopt = new javax.swing.JMenuItem();
        insertdeb = new javax.swing.JMenuItem();
        refreshopt = new javax.swing.JMenuItem();
        updateopt = new javax.swing.JMenuItem();
        jMenuItem1 = new javax.swing.JMenuItem();
        exitopt = new javax.swing.JMenuItem();
        editm = new javax.swing.JMenu();
        jMenu2 = new javax.swing.JMenu();
        byname = new javax.swing.JCheckBoxMenuItem();
        bydescr = new javax.swing.JCheckBoxMenuItem();
        listlimit = new javax.swing.JMenu();
        n100 = new javax.swing.JRadioButtonMenuItem();
        n200 = new javax.swing.JRadioButtonMenuItem();
        n300 = new javax.swing.JRadioButtonMenuItem();
        n400 = new javax.swing.JRadioButtonMenuItem();
        n500 = new javax.swing.JRadioButtonMenuItem();
        search = new javax.swing.JMenuItem();
        addrepo = new javax.swing.JMenuItem();
        rmrepo = new javax.swing.JMenuItem();
        helpm = new javax.swing.JMenu();
        jMenuItem4 = new javax.swing.JMenuItem();
        jMenuItem2 = new javax.swing.JMenuItem();

        Confirm.setTitle("Action comfirmation");
        Confirm.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        Confirm.setModal(true);
        Confirm.setResizable(false);

        confirmtitle.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        confirmtitle.setText("This packages are pending to be ??:");

        checked.setFont(new java.awt.Font("Inter", 0, 13)); // NOI18N
        checked.setText("<html>No data</html>");
        checked.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        checked.setVerticalTextPosition(javax.swing.SwingConstants.TOP);

        ok.setText("    OK    ");
        ok.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                okActionPerformed(evt);
            }
        });

        cancel.setText(" Cancel ");
        cancel.setMaximumSize(new java.awt.Dimension(100, 23));
        cancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cancelActionPerformed(evt);
            }
        });

        totalsize.setText("  ");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(totalsize, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(cancel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(ok)
                .addContainerGap())
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(ok)
                    .addComponent(cancel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(totalsize))
                .addGap(8, 8, 8))
        );

        deplist.setModel(new javax.swing.AbstractListModel<String>() {
            String[] strings = { "None" };
            public int getSize() { return strings.length; }
            public String getElementAt(int i) { return strings[i]; }
        });
        jScrollPane4.setViewportView(deplist);

        jLabel4.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        jLabel4.setText("Dependencies to be managed:");

        javax.swing.GroupLayout ConfirmLayout = new javax.swing.GroupLayout(Confirm.getContentPane());
        Confirm.getContentPane().setLayout(ConfirmLayout);
        ConfirmLayout.setHorizontalGroup(
            ConfirmLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(ConfirmLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane4)
                .addContainerGap())
            .addGroup(ConfirmLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(ConfirmLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(checked, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(confirmtitle, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 375, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 35, Short.MAX_VALUE))
        );
        ConfirmLayout.setVerticalGroup(
            ConfirmLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ConfirmLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(confirmtitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(checked, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(4, 4, 4)
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 94, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(2, 2, 2)
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        about.setTitle("About this app");
        about.setModal(true);
        about.setResizable(false);

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/iconsmall.png"))); // NOI18N

        jLabel2.setFont(new java.awt.Font("Inter", 1, 14)); // NOI18N
        jLabel2.setText("Apt Center v1.5");

        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("<html>Apt Center is a lightweight and <br> portable gui package manager for the pkg backend made in Java™</html>");
        jLabel3.setToolTipText("");
        jLabel3.setFocusable(false);
        jLabel3.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);

        jvm.setText("<html><b>Installed jdk:</b></html> ");

        javax.swing.GroupLayout aboutLayout = new javax.swing.GroupLayout(about.getContentPane());
        about.getContentPane().setLayout(aboutLayout);
        aboutLayout.setHorizontalGroup(
            aboutLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(aboutLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addGroup(aboutLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jvm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 237, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(14, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, aboutLayout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addGroup(aboutLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jLabel2)
                    .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 99, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(79, 79, 79))
        );
        aboutLayout.setVerticalGroup(
            aboutLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(aboutLayout.createSequentialGroup()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 49, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jvm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("Apt Center");
        setLocationByPlatform(true);
        setMinimumSize(new java.awt.Dimension(680, 413));
        setSize(new java.awt.Dimension(680, 413));
        addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                formComponentResized(evt);
            }
        });
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        jToolBar1.add(filler3);

        status.setText("Packages N/N");
        jToolBar1.add(status);
        jToolBar1.add(filler1);

        jProgressBar1.setIndeterminate(true);
        jProgressBar1.setStringPainted(true);
        jToolBar1.add(jProgressBar1);
        jToolBar1.add(filler2);

        jTabbedPane1.setBackground(new java.awt.Color(245, 245, 245));
        jTabbedPane1.setFocusable(false);
        jTabbedPane1.setOpaque(true);
        jTabbedPane1.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTabbedPane1MouseClicked(evt);
            }
        });

        jPanel1.setBackground(new java.awt.Color(255, 255, 255));

        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(194, 194, 194)));

        categories.setModel(new javax.swing.AbstractListModel<String>() {
            String[] strings = { "<html><b>Categories:</b></html>", "All", "Tools", "Internet", "Games", "Graphics", "Office", "Binaries", "Desktops", "Libraries" };
            public int getSize() { return strings.length; }
            public String getElementAt(int i) { return strings[i]; }
        });
        categories.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        categories.setSelectedIndex(1);
        categories.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                categoriesMouseClicked(evt);
            }
        });
        categories.addListSelectionListener(new javax.swing.event.ListSelectionListener() {
            public void valueChanged(javax.swing.event.ListSelectionEvent evt) {
                categoriesValueChanged(evt);
            }
        });
        jScrollPane1.setViewportView(categories);

        jScrollPane2.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(194, 194, 194)));
        jScrollPane2.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                jScrollPane2ComponentResized(evt);
            }
        });

        onlinepackages.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Icon", "Package", "Description", "Architecture", ""
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, true, false, true, true
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        onlinepackages.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        onlinepackages.setShowGrid(true);
        onlinepackages.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                onlinepackagesComponentResized(evt);
            }
        });
        jScrollPane2.setViewportView(onlinepackages);
        if (onlinepackages.getColumnModel().getColumnCount() > 0) {
            onlinepackages.getColumnModel().getColumn(0).setPreferredWidth(2);
            onlinepackages.getColumnModel().getColumn(2).setPreferredWidth(20);
            onlinepackages.getColumnModel().getColumn(3).setPreferredWidth(10);
            onlinepackages.getColumnModel().getColumn(4).setPreferredWidth(5);
        }

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 137, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 635, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 326, Short.MAX_VALUE)
                    .addComponent(jScrollPane1))
                .addGap(2, 2, 2))
        );

        jTabbedPane1.addTab("Available Packages", jPanel1);

        jPanel3.setBackground(new java.awt.Color(255, 255, 255));

        jScrollPane5.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(194, 194, 194)));
        jScrollPane5.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        jScrollPane5.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                jScrollPane5ComponentResized(evt);
            }
        });

        localpackages.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Icon", "Package", "Description", "Architecture", ""
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, true, false, true, true
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        localpackages.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        localpackages.setShowGrid(true);
        localpackages.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent evt) {
                localpackagesComponentResized(evt);
            }
        });
        jScrollPane5.setViewportView(localpackages);
        if (localpackages.getColumnModel().getColumnCount() > 0) {
            localpackages.getColumnModel().getColumn(0).setPreferredWidth(2);
            localpackages.getColumnModel().getColumn(2).setPreferredWidth(20);
            localpackages.getColumnModel().getColumn(3).setPreferredWidth(10);
            localpackages.getColumnModel().getColumn(4).setPreferredWidth(5);
        }

        jScrollPane6.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(194, 194, 194)));

        categories2.setModel(new javax.swing.AbstractListModel<String>() {
            String[] strings = { "<html><b>Categories:</b></html>", "All", "Tools", "Internet", "Games", "Graphics", "Office", "Binaries", "Desktops", "Libraries" };
            public int getSize() { return strings.length; }
            public String getElementAt(int i) { return strings[i]; }
        });
        categories2.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        categories2.setInheritsPopupMenu(true);
        categories2.setRequestFocusEnabled(false);
        categories2.setSelectedIndex(1);
        categories2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                categories2MouseClicked(evt);
            }
        });
        categories2.addListSelectionListener(new javax.swing.event.ListSelectionListener() {
            public void valueChanged(javax.swing.event.ListSelectionEvent evt) {
                categories2ValueChanged(evt);
            }
        });
        jScrollPane6.setViewportView(categories2);

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 137, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 635, Short.MAX_VALUE))
            .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel3Layout.createSequentialGroup()
                    .addGap(137, 137, 137)
                    .addComponent(jScrollPane5, javax.swing.GroupLayout.DEFAULT_SIZE, 635, Short.MAX_VALUE)))
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane6, javax.swing.GroupLayout.DEFAULT_SIZE, 328, Short.MAX_VALUE)
            .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(jScrollPane5, javax.swing.GroupLayout.DEFAULT_SIZE, 328, Short.MAX_VALUE))
        );

        jTabbedPane1.addTab("Installed Packages", jPanel3);

        jScrollPane3.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        logtext.setBackground(new java.awt.Color(255, 255, 255));
        logtext.setFont(new java.awt.Font("FreeMono", 1, 13)); // NOI18N
        logtext.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        logtext.setOpaque(true);
        jScrollPane3.setViewportView(logtext);

        jTabbedPane1.addTab("System Log", jScrollPane3);

        jMenuBar1.setBackground(new java.awt.Color(245, 245, 245));
        jMenuBar1.setOpaque(true);

        filem.setText(" File ");
        filem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                filemActionPerformed(evt);
            }
        });

        installopt.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_I, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        installopt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/check.png"))); // NOI18N
        installopt.setText("Install selected");
        installopt.setEnabled(false);
        installopt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                installoptActionPerformed(evt);
            }
        });
        filem.add(installopt);

        rmopt.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_D, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        rmopt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/x.png"))); // NOI18N
        rmopt.setText("Remove selected");
        rmopt.setEnabled(false);
        rmopt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                rmoptActionPerformed(evt);
            }
        });
        filem.add(rmopt);

        insertdeb.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/cd.png"))); // NOI18N
        insertdeb.setText("Insert .deb(s)");
        insertdeb.setEnabled(false);
        filem.add(insertdeb);

        refreshopt.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_R, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        refreshopt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/refresh.png"))); // NOI18N
        refreshopt.setText("Refresh list");
        refreshopt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                refreshoptActionPerformed(evt);
            }
        });
        filem.add(refreshopt);

        updateopt.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_U, java.awt.event.InputEvent.ALT_DOWN_MASK | java.awt.event.InputEvent.CTRL_DOWN_MASK));
        updateopt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/update.png"))); // NOI18N
        updateopt.setText("Update system");
        updateopt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                updateoptActionPerformed(evt);
            }
        });
        filem.add(updateopt);

        jMenuItem1.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_G, java.awt.event.InputEvent.ALT_DOWN_MASK | java.awt.event.InputEvent.CTRL_DOWN_MASK));
        jMenuItem1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/upgrade.png"))); // NOI18N
        jMenuItem1.setText("Upgrade system");
        jMenuItem1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenuItem1ActionPerformed(evt);
            }
        });
        filem.add(jMenuItem1);

        exitopt.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F4, java.awt.event.InputEvent.ALT_DOWN_MASK));
        exitopt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/exit.png"))); // NOI18N
        exitopt.setText("Exit Apt Center");
        exitopt.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                exitoptActionPerformed(evt);
            }
        });
        filem.add(exitopt);

        jMenuBar1.add(filem);

        editm.setText(" Edit ");

        jMenu2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/filter.png"))); // NOI18N
        jMenu2.setText("Search filter");

        byname.setSelected(true);
        byname.setText("By name");
        jMenu2.add(byname);

        bydescr.setText("By description");
        jMenu2.add(bydescr);

        editm.add(jMenu2);

        listlimit.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/limit.png"))); // NOI18N
        listlimit.setText("List up to...");

        n100.setText("100 packages");
        n100.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                n100ActionPerformed(evt);
            }
        });
        listlimit.add(n100);

        n200.setText("200 packages");
        n200.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                n200ActionPerformed(evt);
            }
        });
        listlimit.add(n200);

        n300.setText("300 packages");
        n300.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                n300ActionPerformed(evt);
            }
        });
        listlimit.add(n300);

        n400.setText("400 packages");
        n400.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                n400ActionPerformed(evt);
            }
        });
        listlimit.add(n400);

        n500.setSelected(true);
        n500.setText("500 packages");
        n500.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                n500ActionPerformed(evt);
            }
        });
        listlimit.add(n500);

        editm.add(listlimit);

        search.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_S, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        search.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/search.png"))); // NOI18N
        search.setText("Search...");
        search.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                searchActionPerformed(evt);
            }
        });
        editm.add(search);

        addrepo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/repo.png"))); // NOI18N
        addrepo.setText("Add Repository");
        addrepo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                addrepoActionPerformed(evt);
            }
        });
        editm.add(addrepo);

        rmrepo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/reporm.png"))); // NOI18N
        rmrepo.setText("Remove Repository");
        rmrepo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                rmrepoActionPerformed(evt);
            }
        });
        editm.add(rmrepo);

        jMenuBar1.add(editm);

        helpm.setText(" Help ");

        jMenuItem4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/about.png"))); // NOI18N
        jMenuItem4.setText("About");
        jMenuItem4.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenuItem4ActionPerformed(evt);
            }
        });
        helpm.add(jMenuItem4);

        jMenuItem2.setIcon(new javax.swing.ImageIcon(getClass().getResource("/aptcenter/law.png"))); // NOI18N
        jMenuItem2.setText("Licensing");
        jMenuItem2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jMenuItem2ActionPerformed(evt);
            }
        });
        helpm.add(jMenuItem2);

        jMenuBar1.add(helpm);

        setJMenuBar(jMenuBar1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jTabbedPane1)
            .addComponent(jToolBar1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jTabbedPane1)
                .addGap(0, 0, 0)
                .addComponent(jToolBar1, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void formComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_formComponentResized

    }//GEN-LAST:event_formComponentResized

    private void exitoptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_exitoptActionPerformed
        try {
            if (isDpkgRunning() == false) {
                exit();

            }
        } catch (IOException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);

        } catch (InterruptedException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_exitoptActionPerformed

    private void searchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_searchActionPerformed
        String query = (String) JOptionPane.showInputDialog(this, "Search for a package: ", "Search", JOptionPane.PLAIN_MESSAGE, null, null, "Search packages...");
        if (query == null || query.isBlank()) {
            return;
        }
        try {
            refreshopt.setEnabled(false);
            apt_search(query, byname.isSelected(), bydescr.isSelected());

        } catch (IOException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);
        }

    }//GEN-LAST:event_searchActionPerformed

    private void jScrollPane2ComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_jScrollPane2ComponentResized
        onlinepackages.getColumnModel().getColumn(4).setPreferredWidth(jScrollPane2.getWidth() - 452);
        onlinepackages.revalidate();
        onlinepackages.doLayout();
    }//GEN-LAST:event_jScrollPane2ComponentResized

    private void onlinepackagesComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_onlinepackagesComponentResized

    }//GEN-LAST:event_onlinepackagesComponentResized

    private void categoriesValueChanged(javax.swing.event.ListSelectionEvent evt) {//GEN-FIRST:event_categoriesValueChanged
        if (evt.getValueIsAdjusting()) {
            return;
        }
        refreshopt.setEnabled(true);
        if (currentProcess != null) {
            currentProcess.destroyForcibly();
        }
        if (currentThread != null) {
            currentThread.interrupt();
        }
        if (categories.getSelectedIndex() == 0) {
            categories.setSelectedIndex(previ);
        } else {
            previ = categories.getSelectedIndex();
        }
        try {
            if (categories.getSelectedIndex() != -1) {
                apt_list(categories.getSelectedValue());

            }

        } catch (IOException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_categoriesValueChanged

    private void categoriesMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_categoriesMouseClicked


    }//GEN-LAST:event_categoriesMouseClicked

    private void installoptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_installoptActionPerformed
        if (isDpkgRunning() == false) {
            debPaths = null;
            deplist.setListData(new String[]{"None"});
            totalsize.setText("");
            Confirm.setModalityType(Dialog.ModalityType.APPLICATION_MODAL);

            Confirm.setLocationRelativeTo(this);
            if (onlinepackages.isEditing()) {
                onlinepackages.getCellEditor().stopCellEditing();
            }
            if (localpackages.isEditing()) {
                localpackages.getCellEditor().stopCellEditing();
            }
            confirmtitle.setText("This packages are pending to be installed:");
            checked.setText(getChecked().replace(" ", ", "));
            if (checked.getText().length() > 70) {
                checked.setText(checked.getText().substring(0, 71).replaceAll(",\\s*$", "") + "...");
            }
            action = 1;
            try {
                totalsize("install");
                dependends("install");

            } catch (IOException ex) {
                Logger.getLogger(main.class
                        .getName()).log(Level.SEVERE, null, ex);
            } finally {
                Confirm.pack();
                Confirm.setVisible(true);
            }
        }
    }//GEN-LAST:event_installoptActionPerformed

    private void okActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_okActionPerformed
        Confirm.dispose();
        jTabbedPane1.setSelectedIndex(2);
        if (action == 1 || action == 3) {
            if (localpackages.getModel().getRowCount() == 0) {
                new Thread(() -> {
                    try {
                        dpkg_list(categories2.getSelectedValue());
                        while (currentThread != null && currentThread.isAlive()) {
                            Thread.sleep(50);
                        }
                        SwingUtilities.invokeLater(() -> apt("install"));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }).start();
            } else {
                apt("install");
            }
        } else if (action == 2) {
            apt("remove");
        }

    }//GEN-LAST:event_okActionPerformed


    private void cancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cancelActionPerformed
        Confirm.dispose();
        debPaths = null;
        usePkexec = false;
        if (onlinepackages.getModel().getRowCount() == 0) {
            try {
                apt_list(categories.getSelectedValue());
            } catch (IOException ex) {
                Logger.getLogger(main.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    }//GEN-LAST:event_cancelActionPerformed
    void openDebDialog(String[] paths) {
        if (isDpkgRunning()) {
            return;
        }
        debPaths = paths;
        deplist.setListData(new String[]{"None"});
        totalsize.setText("");
        Confirm.setModalityType(Dialog.ModalityType.APPLICATION_MODAL);
        Confirm.pack();
        Confirm.setLocationRelativeTo(this);
        confirmtitle.setText("This packages are pending to be installed:");

        List<String> fileNames = new ArrayList<>();
        for (String p : paths) {
            fileNames.add(new File(p).getName());
        }
        checked.setText(String.join(", ", fileNames));
        if (checked.getText().length() > 70) {
            checked.setText(checked.getText().substring(0, 71).replaceAll(",\\s*$", "") + "...");
        }

        action = 3;

        new Thread(() -> {
            try {
                Set<String> allDeps = new LinkedHashSet<>();
                double totalSizeKb = 0;

                for (String path : paths) {
                    Process p = new ProcessBuilder("dpkg-deb", "-I", path).start();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line;

                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("Depends:")) {
                            String rawDeps = line.substring(8).trim();
                            if (!rawDeps.isEmpty()) {
                                String[] depArr = rawDeps.replaceAll("\\s*\\([^)]*\\)", "").split("\\s*[,|]\\s*");
                                allDeps.addAll(Arrays.asList(depArr));
                            }
                        } else if (line.startsWith("Installed-Size:")) {
                            try {
                                totalSizeKb += Double.parseDouble(line.substring(15).trim());
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                    p.waitFor();
                }

                final double sizeMb = totalSizeKb / 1024.0;
                SwingUtilities.invokeLater(() -> {
                    totalsize.setText(String.format("Total size is %.2f MB are you sure?", sizeMb));
                    if (!allDeps.isEmpty()) {
                        deplist.setListData(allDeps.toArray(new String[0]));
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
        Confirm.pack();
        Confirm.setVisible(true);
    }

    private void insertdebActionPerformed(java.awt.event.ActionEvent evt) {
        if (isDpkgRunning()) {
            return;
        }

        JFileChooser chooser = new JFileChooser() {
            @Override
            public void updateUI() {
                String lafName = UIManager.getLookAndFeel().getName().toLowerCase();
                if (lafName.contains("gtk") || lafName.contains("motif") || lafName.contains("cde")) {
                    setUI(new javax.swing.plaf.metal.MetalFileChooserUI(this));
                } else {
                    super.updateUI();
                }
            }
        };

        chooser.setDialogTitle("Select Debian package archive(s)");
        chooser.setMultiSelectionEnabled(true);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Debian package (*.deb)", "deb"));
        chooser.setCurrentDirectory(new File(System.getProperty("user.home"), "Downloads"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File[] selectedFiles = chooser.getSelectedFiles();
        if (selectedFiles == null || selectedFiles.length == 0) {
            return;
        }

        String[] paths = new String[selectedFiles.length];
        for (int i = 0; i < selectedFiles.length; i++) {
            File f = selectedFiles[i];
            if (!f.getName().toLowerCase().endsWith(".deb") || !f.isFile()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Cannot read such file, expected a .deb extension",
                        "Invalid file opened",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            paths[i] = f.getAbsolutePath();
        }

        usePkexec = false;
        openDebDialog(paths);
    }

    private void rmoptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_rmoptActionPerformed
        if (isDpkgRunning() == false) {
            debPaths = null;
            Toolkit.getDefaultToolkit().beep();
            if (onlinepackages.isEditing()) {
                onlinepackages.getCellEditor().stopCellEditing();
            }
            if (localpackages.isEditing()) {
                localpackages.getCellEditor().stopCellEditing();
            }
            deplist.setListData(new String[]{"None"});
            totalsize.setText("");
            confirmtitle.setText("This packages are pending to be removed:");
            checked.setText(getCheckedLocal().replace(" ", ", "));
            if (checked.getText().length() > 70) {
                checked.setText(checked.getText().substring(0, 71).replaceAll(",\\s*$", "") + "...");
            }
            Confirm.setModalityType(Dialog.ModalityType.APPLICATION_MODAL);
            Confirm.getContentPane().revalidate();
            Confirm.getContentPane().repaint();
            Confirm.pack();
            Confirm.setLocationRelativeTo(this);
            action = 2;
            try {
                totalsize("remove");
                dependends("remove");

            } catch (IOException ex) {
                Logger.getLogger(main.class
                        .getName()).log(Level.SEVERE, null, ex);
            } finally {
                Confirm.setVisible(true);
            }
        }
    }//GEN-LAST:event_rmoptActionPerformed

    private void localpackagesComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_localpackagesComponentResized
        // TODO add your handling code here:
    }//GEN-LAST:event_localpackagesComponentResized

    private void jScrollPane5ComponentResized(java.awt.event.ComponentEvent evt) {//GEN-FIRST:event_jScrollPane5ComponentResized
        // TODO add your handling code here:
    }//GEN-LAST:event_jScrollPane5ComponentResized

    private void jTabbedPane1MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTabbedPane1MouseClicked
        if (jTabbedPane1.getSelectedIndex() == 0) {
            rmopt.setEnabled(false);
            installopt.setEnabled(!toinstall.isEmpty());
            cancelListing = true;
            if (currentProcess != null) {
                currentProcess.destroyForcibly();
            }
            if (currentThread != null) {
                currentThread.interrupt();
            }
            if (onlinepackages.getModel().getRowCount() == 0) {
                try {
                    apt_list(categories.getSelectedValue());
                } catch (IOException ex) {
                    Logger.getLogger(main.class.getName()).log(Level.SEVERE, null, ex);
                }
            } else {
                status.setText("Total packages: " + onlinepackages.getModel().getRowCount());
            }
        } else if (jTabbedPane1.getSelectedIndex() == 1) {
            installopt.setEnabled(false);
            rmopt.setEnabled(!toremove.isEmpty());
            cancelListing = true;
            if (currentProcess != null) {
                currentProcess.destroyForcibly();
            }
            if (currentThread != null) {
                currentThread.interrupt();
            }
            if (localpackages.getModel().getRowCount() == 0) {
                try {
                    dpkg_list(categories2.getSelectedValue());
                } catch (IOException ex) {
                    Logger.getLogger(main.class.getName()).log(Level.SEVERE, null, ex);
                }
            } else {
                status.setText("Total packages: " + localpackages.getModel().getRowCount());
            }
        } else if (jTabbedPane1.getSelectedIndex() == 2) {
            installopt.setEnabled(false);
            rmopt.setEnabled(false);
            status.setText("");
        }
    }//GEN-LAST:event_jTabbedPane1MouseClicked

    private void categories2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_categories2MouseClicked
        refreshopt.setEnabled(true);
        try {
            if (currentProcess != null) {
                currentProcess.destroyForcibly();
            }
            if (currentThread != null) {
                currentThread.interrupt();
            }
            dpkg_list(categories2.getSelectedValue());

        } catch (IOException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_categories2MouseClicked

    private void categories2ValueChanged(javax.swing.event.ListSelectionEvent evt) {//GEN-FIRST:event_categories2ValueChanged

    }//GEN-LAST:event_categories2ValueChanged

    private void refreshoptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_refreshoptActionPerformed

        try {
            if (currentProcess != null) {
                currentProcess.destroyForcibly();
            }
            if (currentThread != null) {
                currentThread.interrupt();
            }
            if (jTabbedPane1.getSelectedIndex() == 1) {
                dpkg_list(categories2.getSelectedValue());
            } else if (jTabbedPane1.getSelectedIndex() == 0) {
                apt_list(categories.getSelectedValue());

            }

        } catch (IOException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_refreshoptActionPerformed

    private void updateoptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_updateoptActionPerformed
        if (isDpkgRunning() == false) {
            int choice = JOptionPane.showConfirmDialog(this, "System is pending to be updated.\nAre you sure?", "System update", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                apt("update");
            }
        }
    }//GEN-LAST:event_updateoptActionPerformed

    private void jMenuItem1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItem1ActionPerformed
        if (isDpkgRunning() == false) {
            int choice = JOptionPane.showConfirmDialog(this, "System is pending to be upgraded.\nAre you sure?", "System upgrade", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                apt("upgrade");
            }
        }
    }//GEN-LAST:event_jMenuItem1ActionPerformed

    private void filemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_filemActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_filemActionPerformed

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        try {
            if (isDpkgRunning() == false) {
                exit();

            }
        } catch (IOException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);

        } catch (InterruptedException ex) {
            Logger.getLogger(main.class
                    .getName()).log(Level.SEVERE, null, ex);
        }
    }//GEN-LAST:event_formWindowClosing

    private void addrepoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_addrepoActionPerformed
        if (isDpkgRunning() == false) {
            apt("repoadd");
        }
    }//GEN-LAST:event_addrepoActionPerformed

    private void jMenuItem4ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItem4ActionPerformed
        jvm.setText("<html><b>Installed Java Version:</b> " + System.getProperty("java.version") + "</html>");
        about.setModalityType(Dialog.ModalityType.APPLICATION_MODAL);
        about.pack();
        about.setLocationRelativeTo(this);
        about.setVisible(true);

    }//GEN-LAST:event_jMenuItem4ActionPerformed

    private void rmrepoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_rmrepoActionPerformed
        if (isDpkgRunning() == false) {
            apt("reporm");
        }
    }//GEN-LAST:event_rmrepoActionPerformed

    private void jMenuItem2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jMenuItem2ActionPerformed
        JOptionPane.showMessageDialog(this, "Copyright © AndronikosGl 2026. All rights reserved.\n"
                + "This project is source-available.\nModification and redistribution are not permitted. \nThis project includes a modified asset based on Google \nNoto Emoji (SIL Open Font License 1.1).\nThis project uses the FlatLaf look and feel library.\nhttps://www.formdev.com/flatlaf/", "Software lisence", JOptionPane.INFORMATION_MESSAGE);
    }//GEN-LAST:event_jMenuItem2ActionPerformed

    private void n400ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_n400ActionPerformed
        n100.setSelected(false);
        n200.setSelected(false);
        n300.setSelected(false);
        n400.setSelected(true);
        n500.setSelected(false);
        prefs.putInt("limit", 400);
    }//GEN-LAST:event_n400ActionPerformed

    private void n100ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_n100ActionPerformed
        n100.setSelected(true);
        n200.setSelected(false);
        n300.setSelected(false);
        n400.setSelected(false);
        n500.setSelected(false);
        prefs.putInt("limit", 100);
    }//GEN-LAST:event_n100ActionPerformed

    private void n200ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_n200ActionPerformed
        n100.setSelected(false);
        n200.setSelected(true);
        n300.setSelected(false);
        n400.setSelected(false);
        n500.setSelected(false);
        prefs.putInt("limit", 200);
    }//GEN-LAST:event_n200ActionPerformed

    private void n300ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_n300ActionPerformed
        n100.setSelected(false);
        n200.setSelected(false);
        n300.setSelected(true);
        n400.setSelected(false);
        n500.setSelected(false);
        prefs.putInt("limit", 300);
    }//GEN-LAST:event_n300ActionPerformed

    private void n500ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_n500ActionPerformed
        n100.setSelected(false);
        n200.setSelected(false);
        n300.setSelected(false);
        n400.setSelected(false);
        n500.setSelected(true);
        prefs.putInt("limit", 500);
    }//GEN-LAST:event_n500ActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;

                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(main.class
                    .getName()).log(java.util.logging.Level.SEVERE, null, ex);

        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(main.class
                    .getName()).log(java.util.logging.Level.SEVERE, null, ex);

        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(main.class
                    .getName()).log(java.util.logging.Level.SEVERE, null, ex);

        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(main.class
                    .getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    new main(args).setVisible(true);

                } catch (IOException ex) {
                    Logger.getLogger(main.class
                            .getName()).log(Level.SEVERE, null, ex);

                } catch (ClassNotFoundException ex) {
                    Logger.getLogger(main.class
                            .getName()).log(Level.SEVERE, null, ex);

                } catch (InstantiationException ex) {
                    Logger.getLogger(main.class
                            .getName()).log(Level.SEVERE, null, ex);

                } catch (IllegalAccessException ex) {
                    Logger.getLogger(main.class
                            .getName()).log(Level.SEVERE, null, ex);

                } catch (UnsupportedLookAndFeelException ex) {
                    Logger.getLogger(main.class
                            .getName()).log(Level.SEVERE, null, ex);

                } catch (Exception ex) {
                    Logger.getLogger(main.class
                            .getName()).log(Level.SEVERE, null, ex);
                }
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JDialog Confirm;
    private javax.swing.JDialog about;
    private javax.swing.JMenuItem addrepo;
    private javax.swing.JCheckBoxMenuItem bydescr;
    private javax.swing.JCheckBoxMenuItem byname;
    private javax.swing.JButton cancel;
    private javax.swing.JList<String> categories;
    private javax.swing.JList<String> categories2;
    private javax.swing.JLabel checked;
    private javax.swing.JLabel confirmtitle;
    private javax.swing.JList<String> deplist;
    private javax.swing.JMenu editm;
    private javax.swing.JMenuItem exitopt;
    private javax.swing.JMenu filem;
    private javax.swing.Box.Filler filler1;
    private javax.swing.Box.Filler filler2;
    private javax.swing.Box.Filler filler3;
    private javax.swing.JMenu helpm;
    private javax.swing.JMenuItem insertdeb;
    private javax.swing.JMenuItem installopt;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JMenu jMenu2;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JMenuItem jMenuItem1;
    private javax.swing.JMenuItem jMenuItem2;
    private javax.swing.JMenuItem jMenuItem4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JProgressBar jProgressBar1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JScrollPane jScrollPane6;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JToolBar jToolBar1;
    private javax.swing.JLabel jvm;
    private javax.swing.JMenu listlimit;
    private javax.swing.JTable localpackages;
    private javax.swing.JLabel logtext;
    private javax.swing.JRadioButtonMenuItem n100;
    private javax.swing.JRadioButtonMenuItem n200;
    private javax.swing.JRadioButtonMenuItem n300;
    private javax.swing.JRadioButtonMenuItem n400;
    private javax.swing.JRadioButtonMenuItem n500;
    private javax.swing.JButton ok;
    private javax.swing.JTable onlinepackages;
    private javax.swing.JMenuItem refreshopt;
    private javax.swing.JMenuItem rmopt;
    private javax.swing.JMenuItem rmrepo;
    private javax.swing.JMenuItem search;
    private javax.swing.JLabel status;
    private javax.swing.JLabel totalsize;
    private javax.swing.JMenuItem updateopt;
    // End of variables declaration//GEN-END:variables
}
