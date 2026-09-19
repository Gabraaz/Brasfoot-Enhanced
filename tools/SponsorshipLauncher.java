package mods;

import java.awt.*;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import javax.swing.*;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Entry point used by the sponsorship mod. It starts Brasfoot unchanged, then
 * adds one button to the existing main toolbar at runtime.
 */
public final class SponsorshipLauncher {
    private static final String BUTTON_MARKER = "brasfoot.sponsorship.button";
    private static final String RESOLUTION_MARKER = "brasfoot.monitor.fitted";
    private static final File UI_LOG = new File(new File(System.getProperty("user.dir"), "mods"),
        "patrocinio-ui.log");
    private static final String[] MENU_LABELS = {
        "Agenda", "Seleção", "Tabelas", "Estádio", "Juniores", "Times",
        "Procura", "Técnicos", "História", "Opções"
    };

    private SponsorshipLauncher() {
    }

    public static void main(final String[] args) {
        // Start observing before Brasfoot builds its first window. This is
        // essential in distributions whose main method does not return.
        ModUi.install();
        log("Launcher de patrocínio iniciado.");
        Thread watcher = new Thread(new Runnable() {
            public void run() {
                long startedAt = System.currentTimeMillis();
                for (;;) {
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() {
                            installInOpenFrames();
                        }
                    });
                    sleep(System.currentTimeMillis() - startedAt < 15000L ? 75L : 900L);
                }
            }
        }, "sponsorship-toolbar-watcher");
        watcher.setDaemon(true);
        watcher.start();
        startGame(args);
    }

    private static void startGame(String[] args) {
        try {
            Class<?> game = Class.forName("best.h2");
            game.getMethod("main", String[].class).invoke(null, new Object[] { args });
        } catch (Exception error) {
            throw new IllegalStateException("Não foi possível iniciar o Brasfoot.", error);
        }
    }

    private static void installInOpenFrames() {
        for (Frame frame : Frame.getFrames()) {
            if (!(frame instanceof JFrame) || !frame.isDisplayable() || !frame.isVisible()) {
                continue;
            }
            try {
                fitFrameToMonitor((JFrame) frame);
                Component mainScreen = findMainScreen((Container) frame);
                if (mainScreen != null) {
                    JToolBar exactToolbar = toolbarField(mainScreen, "ve");
                    if (exactToolbar != null) {
                        if (!hasSponsorshipButton(exactToolbar)) {
                            installButton(frame, exactToolbar, mainScreen);
                        }
                        MainDashboard.install(mainScreen);
                        continue;
                    }
                }

                List<JToolBar> toolbars = new ArrayList<JToolBar>();
                findToolbars((Container) frame, toolbars);
                boolean installed = false;
                for (JToolBar toolbar : toolbars) {
                    if (isMainToolbar(toolbar) && !hasSponsorshipButton(toolbar)) {
                        installButton(frame, toolbar, null);
                        installed = true;
                    }
                }
                if (!installed) {
                    JToolBar largest = largestToolbar(toolbars);
                    if (largest != null && largest.getComponentCount() >= 10
                            && !hasSponsorshipButton(largest)) {
                        installButton(frame, largest, null);
                    }
                }
            } catch (Throwable error) {
                log("Falha ao examinar frame " + frame.getClass().getName() + ": " + error);
            }
        }
        Club club = Club.current();
        if (club != null) {
            Store.settleNewSeasons(club);
        }
    }

    private static Component findMainScreen(Container parent) {
        for (Component component : parent.getComponents()) {
            if ("a.eg".equals(component.getClass().getName())) {
                return component;
            }
            if (component instanceof Container) {
                Component found = findMainScreen((Container) component);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JToolBar toolbarField(Component screen, String name) {
        try {
            Field field = screen.getClass().getDeclaredField(name);
            field.setAccessible(true);
            Object value = field.get(screen);
            return value instanceof JToolBar ? (JToolBar) value : null;
        } catch (Exception error) {
            log("Não foi possível acessar a barra a.eg." + name + ": " + error);
            return null;
        }
    }

    private static void findToolbars(Container parent, List<JToolBar> found) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JToolBar) {
                found.add((JToolBar) component);
            }
            if (component instanceof Container) {
                findToolbars((Container) component, found);
            }
        }
    }

    private static boolean isMainToolbar(JToolBar toolbar) {
        int matches = 0;
        for (Component component : toolbar.getComponents()) {
            String text = buttonText(component);
            for (String label : MENU_LABELS) {
                if (label.equals(text)) {
                    matches++;
                    break;
                }
            }
        }
        return matches >= 5;
    }

    /**
     * Older/modded releases sometimes replace the menu captions with icons.
     * In that case the longest toolbar in a.eg is still the top navigation bar;
     * the status/date toolbar has only a few components.
     */
    private static JToolBar largestToolbar(List<JToolBar> toolbars) {
        JToolBar result = null;
        for (JToolBar toolbar : toolbars) {
            if (result == null || toolbar.getComponentCount() > result.getComponentCount()) {
                result = toolbar;
            }
        }
        return result;
    }

    private static boolean hasSponsorshipButton(JToolBar toolbar) {
        for (Component component : toolbar.getComponents()) {
            if (component instanceof JButton
                    && BUTTON_MARKER.equals(((JButton) component).getClientProperty(BUTTON_MARKER))) {
                return true;
            }
        }
        return false;
    }

    private static void installButton(final Frame frame, JToolBar toolbar, Component mainScreen) {
        JButton button = new JButton("Patrocínio");
        button.putClientProperty(BUTTON_MARKER, BUTTON_MARKER);
        button.setFocusable(false);
        button.setToolTipText("Propostas e contratos de patrocínio");
        button.setForeground(java.awt.Color.WHITE);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent event) {
                SponsorshipDialog.open(frame);
            }
        });

        int position = toolbar.getComponentCount();
        if (mainScreen != null) {
            try {
                Field historyField = mainScreen.getClass().getDeclaredField("HZ");
                historyField.setAccessible(true);
                Component history = (Component) historyField.get(mainScreen);
                int historyIndex = toolbar.getComponentIndex(history);
                if (historyIndex >= 0) {
                    position = historyIndex + 1;
                    button.setFont(history.getFont());
                    button.setForeground(history.getForeground());
                }
            } catch (Exception error) {
                log("Não foi possível posicionar após História: " + error);
            }
        }
        for (int index = 0; index < toolbar.getComponentCount(); index++) {
            if ("História".equals(buttonText(toolbar.getComponent(index)))) {
                position = index + 1;
                break;
            }
        }
        toolbar.add(button, position);
        ModUi.styleToolbar(toolbar);
        toolbar.revalidate();
        toolbar.repaint();
        log("Botão Patrocínio inserido em " + toolbar.getClass().getName()
            + ", posição " + position + ", componentes " + toolbar.getComponentCount() + ".");
    }

    private static void fitFrameToMonitor(JFrame frame) {
        Component mainScreen = findMainScreen(frame);
        if (mainScreen == null) {
            if ("a.gq".equals(frame.getClass().getName())) {
                centerLauncher(frame);
            }
            return;
        }
        GraphicsConfiguration configuration = frame.getGraphicsConfiguration();
        if (configuration == null) {
            return;
        }
        if (Boolean.TRUE.equals(frame.getRootPane().getClientProperty(RESOLUTION_MARKER))) {
            return;
        }
        Rectangle monitor = configuration.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        Rectangle usable = new Rectangle(
            monitor.x + insets.left,
            monitor.y + insets.top,
            monitor.width - insets.left - insets.right,
            monitor.height - insets.top - insets.bottom);
        final Component previousGlass = frame.getGlassPane();
        final JPanel loadingCover = new JPanel(new BorderLayout());
        loadingCover.setOpaque(true);
        loadingCover.setBackground(ModUi.BG);
        JLabel loadingText = new JLabel("Carregando Brasfoot...", SwingConstants.CENTER);
        loadingText.setForeground(ModUi.TEXT);
        loadingText.setFont(ModUi.font(16, false));
        loadingCover.add(loadingText, BorderLayout.CENTER);
        frame.setGlassPane(loadingCover);
        loadingCover.setVisible(true);
        frame.getContentPane().setBackground(ModUi.BG);
        frame.setMaximizedBounds(usable);
        frame.setBounds(usable);
        frame.setExtendedState(frame.getExtendedState() | Frame.MAXIMIZED_BOTH);
        frame.getRootPane().putClientProperty(RESOLUTION_MARKER, Boolean.TRUE);

        javax.swing.Timer reveal = new javax.swing.Timer(350, new ActionListener() {
            public void actionPerformed(ActionEvent event) {
                ((javax.swing.Timer) event.getSource()).stop();
                loadingCover.setVisible(false);
                frame.setGlassPane(previousGlass);
            }
        });
        reveal.setRepeats(false);
        reveal.start();
        log("Janela ajustada ao monitor: " + usable.width + "x" + usable.height
            + " em " + usable.x + "," + usable.y + ".");
    }

    private static void centerLauncher(JFrame frame) {
        GraphicsConfiguration configuration = frame.getGraphicsConfiguration();
        if (configuration == null) {
            return;
        }
        if (Boolean.TRUE.equals(frame.getRootPane().getClientProperty(RESOLUTION_MARKER))) {
            return;
        }
        Rectangle monitor = configuration.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
        Rectangle usable = new Rectangle(
            monitor.x + insets.left,
            monitor.y + insets.top,
            monitor.width - insets.left - insets.right,
            monitor.height - insets.top - insets.bottom);

        ModUi.installLauncher(frame);
        int width = frame.getWidth() > 0 ? frame.getWidth() : 532;
        int height = frame.getHeight() > 0 ? frame.getHeight() : 300;
        int x = usable.x + Math.max(0, (usable.width - width) / 2);
        int y = usable.y + Math.max(0, (usable.height - height) / 2);

        frame.setExtendedState(Frame.NORMAL);
        frame.setLocation(x, y);
        frame.setBackground(ModUi.BG);
        frame.getContentPane().setBackground(ModUi.BG);
        frame.getRootPane().setBackground(ModUi.BG);

        frame.getRootPane().putClientProperty(RESOLUTION_MARKER, Boolean.TRUE);
        log("Launcher centralizado: " + width + "x" + height + " em " + x + "," + y + ".");
    }

    private static String buttonText(Component component) {
        if (component instanceof JButton) {
            return ((JButton) component).getText();
        }
        if (component instanceof JMenuItem) {
            return ((JMenuItem) component).getText();
        }
        return null;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    /** All presentation stays here; contract persistence is delegated to SponsorshipState. */
    private static final class SponsorshipDialog extends JDialog {
        private final Club club;
        private final JLabel balance = ModUi.label("", 24, ModUi.TEXT);
        private final JLabel contract = ModUi.label("", 18, ModUi.TEXT);
        private final JLabel contractStatus = ModUi.label("", 11, ModUi.ACCENT);
        private final JTextArea contractDetails = ModUi.paragraph("");
        private final JList<Offer> offers;
        private final JLabel selectionTitle = ModUi.label("Escolha uma proposta", 16, ModUi.TEXT);
        private final JTextArea selectionDetails = ModUi.paragraph("");
        private final JTextArea feedback = ModUi.paragraph("");
        private final JButton accept = ModUi.button("Assinar patrocínio", "primary");
        private final JButton clear = ModUi.button("Limpar seleção", "quiet");
        private final JButton close = ModUi.button("Fechar", "secondary");

        private SponsorshipDialog(Frame owner, Club selectedClub) {
            super(owner, "Patrocínio | Brasfoot Enhanced", Dialog.ModalityType.MODELESS);
            club = selectedClub;
            Store.settleNewSeasons(club);
            offers = new JList<Offer>(Offer.createFor(club));
            build();
            refresh();
        }

        static void open(Frame owner) {
            Club club = Club.current();
            if (club == null) {
                JOptionPane.showMessageDialog(owner,
                    "Abra uma carreira e selecione um clube antes de negociar patrocínio.",
                    "Patrocínio", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            for (Window window : Window.getWindows()) {
                if (window instanceof SponsorshipDialog && window.isDisplayable()) {
                    SponsorshipDialog current = (SponsorshipDialog) window;
                    if (current.getOwner() == owner && current.club.raw == club.raw
                            && current.club.currentYear == club.currentYear) {
                        current.refresh();
                        current.toFront();
                        current.requestFocus();
                        return;
                    }
                }
            }
            new SponsorshipDialog(owner, club).setVisible(true);
        }

        private void build() {
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            JPanel root = ModUi.panel(new BorderLayout(0, 20));
            // The dialog content pane must paint its own background. A transparent
            // root exposes the light native Swing layer used by the game.
            root.setOpaque(true);
            root.setBackground(ModUi.BG);
            root.setBorder(BorderFactory.createEmptyBorder(24, 24, 20, 24));
            root.add(ModUi.header("GESTÃO COMERCIAL", "Patrocínio",
                club.name + "  ·  Temporada " + club.currentYear), BorderLayout.NORTH);

            JPanel content = ModUi.panel(new BorderLayout(0, 16));
            JPanel summary = ModUi.panel(new GridLayout(1, 2, 16, 0));
            JPanel cashCard = ModUi.card(new BorderLayout(0, 8), 16);
            JLabel cashLabel = ModUi.muted("CAIXA DISPONÍVEL");
            cashLabel.setIcon(ModUi.icon("wallet", 16));
            cashLabel.setIconTextGap(8);
            cashCard.add(cashLabel, BorderLayout.NORTH);
            balance.setFont(ModUi.font(24, true));
            cashCard.add(balance, BorderLayout.CENTER);
            cashCard.add(ModUi.muted("Pagamento anual creditado ao clube"), BorderLayout.SOUTH);

            JPanel activeCard = ModUi.card(new BorderLayout(0, 8), 16);
            contractStatus.setFont(ModUi.font(11, true));
            activeCard.add(contractStatus, BorderLayout.NORTH);
            contract.setFont(ModUi.font(18, true));
            activeCard.add(contract, BorderLayout.CENTER);
            contractDetails.setRows(2);
            contractDetails.setForeground(ModUi.MUTED);
            activeCard.add(contractDetails, BorderLayout.SOUTH);
            summary.add(cashCard);
            summary.add(activeCard);
            content.add(summary, BorderLayout.NORTH);

            JPanel proposalArea = ModUi.panel(new BorderLayout(0, 10));
            JPanel sectionTitle = ModUi.panel(new BorderLayout());
            sectionTitle.add(ModUi.label("Propostas disponíveis", 16, ModUi.TEXT), BorderLayout.WEST);
            sectionTitle.add(ModUi.muted(offers.getModel().getSize() + " marcas"), BorderLayout.EAST);
            proposalArea.add(sectionTitle, BorderLayout.NORTH);
            offers.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            offers.setCellRenderer(new OfferRenderer());
            offers.setBackground(ModUi.BG);
            offers.setBorder(BorderFactory.createEmptyBorder());
            offers.setFixedCellHeight(96);
            offers.setVisibleRowCount(3);
            offers.setToolTipText("Selecione uma marca para comparar valor, prazo e receita total");
            offers.getAccessibleContext().setAccessibleName("Propostas de patrocínio");
            offers.addListSelectionListener(event -> {
                if (!event.getValueIsAdjusting()) updateSelection();
            });
            JScrollPane proposalScroll = ModUi.scroll(offers);
            proposalScroll.setMinimumSize(new Dimension(220, 100));
            proposalArea.add(proposalScroll, BorderLayout.CENTER);
            JPanel selectedCard = ModUi.card(new BorderLayout(0, 6), 14);
            selectedCard.add(selectionTitle, BorderLayout.NORTH);
            selectionDetails.setRows(2);
            selectionDetails.setForeground(ModUi.MUTED);
            selectedCard.add(selectionDetails, BorderLayout.CENTER);
            proposalArea.add(selectedCard, BorderLayout.SOUTH);
            content.add(proposalArea, BorderLayout.CENTER);
            root.add(content, BorderLayout.CENTER);

            JPanel footer = ModUi.panel(new BorderLayout(0, 12));
            feedback.setRows(2);
            feedback.getAccessibleContext().setAccessibleName("Situação do patrocínio");
            footer.add(feedback, BorderLayout.NORTH);
            JPanel actions = ModUi.panel(new BorderLayout(12, 0));
            actions.add(clear, BorderLayout.WEST);
            JPanel mainActions = ModUi.panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            mainActions.add(close);
            mainActions.add(accept);
            actions.add(mainActions, BorderLayout.EAST);
            footer.add(actions, BorderLayout.SOUTH);
            root.add(footer, BorderLayout.SOUTH);

            accept.setIcon(ModUi.icon("check", 16));
            accept.addActionListener(event -> acceptSelected());
            clear.addActionListener(event -> offers.clearSelection());
            close.addActionListener(event -> dispose());
            getRootPane().setDefaultButton(accept);
            ModUi.bindEscape(this, () -> dispose());
            setContentPane(root);
            ModUi.styleTree(root);
            ModUi.fitDialog(this, 880, 780);
        }

        private boolean isActive(Contract current) {
            return current != null && (current.remainingSeasons > 0 || current.lastPaidYear >= club.currentYear);
        }

        private void acceptSelected() {
            Offer offer = offers.getSelectedValue();
            if (offer == null) {
                feedback.setForeground(ModUi.WARNING);
                feedback.setText("Selecione uma proposta antes de assinar o contrato.");
                offers.requestFocusInWindow();
                return;
            }
            Contract active = Store.contractFor(club);
            if (isActive(active)) {
                refresh();
                feedback.setForeground(ModUi.WARNING);
                feedback.setText("O contrato com " + active.brand + " continua vigente. Aguarde o fim do prazo para assinar outro.");
                return;
            }
            // Preserve the existing payment and persistence sequence.
            club.addMoney(offer.annualValue);
            Store.save(club, new Contract(offer.brand, offer.annualValue, offer.seasons,
                Math.max(0, offer.seasons - 1), club.currentYear));
            refresh();
            feedback.setForeground(ModUi.SUCCESS);
            feedback.setText("Contrato fechado com " + offer.brand + ". Primeiro pagamento de "
                + money(offer.annualValue) + " recebido.");
            JOptionPane.showMessageDialog(this,
                offer.brand + " assinou por " + duration(offer.seasons) + ".\n"
                + "O primeiro pagamento de " + money(offer.annualValue)
                + " entrou no caixa do clube.", "Contrato fechado", JOptionPane.INFORMATION_MESSAGE);
        }

        private void refresh() {
            balance.setText(money(club.money()));
            Contract active = Store.contractFor(club);
            boolean locked = isActive(active);
            offers.setEnabled(!locked);
            contractStatus.setText(locked ? "CONTRATO ATIVO" : "SEM CONTRATO VIGENTE");
            contractStatus.setForeground(locked ? ModUi.ACCENT : ModUi.MUTED);
            if (locked) {
                int endYear = active.lastPaidYear + Math.max(0, active.remainingSeasons);
                contract.setText(active.brand);
                contractDetails.setText(money(active.annualValue) + " por temporada\nVigente até o fim de " + endYear);
                feedback.setForeground(ModUi.MUTED);
                feedback.setText("Seu patrocínio está garantido. Novas assinaturas estarão disponíveis após o fim do contrato.");
            } else {
                contract.setText("Um novo parceiro para o clube");
                contractDetails.setText("Compare as propostas e escolha o contrato\nmais adequado ao seu planejamento.");
                feedback.setForeground(ModUi.MUTED);
                feedback.setText("O primeiro pagamento entra no caixa ao assinar. Os pagamentos seguintes ocorrem a cada temporada.");
            }
            updateSelection();
        }

        private void updateSelection() {
            Contract active = Store.contractFor(club);
            boolean locked = isActive(active);
            Offer selected = offers.getSelectedValue();
            accept.setEnabled(!locked && selected != null);
            clear.setEnabled(!locked && selected != null);
            accept.setText(locked ? "Contrato vigente" : "Assinar patrocínio");
            accept.setToolTipText(locked ? "O contrato atual precisa terminar antes de uma nova assinatura"
                : selected == null ? "Selecione uma proposta na lista" : "Assinar com " + selected.brand);
            if (locked) {
                selectionTitle.setText("Parceria em andamento");
                selectionDetails.setText("Você já tem um patrocinador nesta carreira. O contrato e os pagamentos futuros são mantidos automaticamente.");
            } else if (selected == null) {
                selectionTitle.setText("Escolha uma proposta");
                selectionDetails.setText("Selecione uma marca para conferir a duração e a receita total do contrato antes de assinar.");
            } else {
                selectionTitle.setText(selected.brand + "  ·  " + duration(selected.seasons));
                selectionDetails.setText(money(selected.annualValue) + " por temporada  ·  Receita total: "
                    + money(selected.annualValue * selected.seasons)
                    + "\nPrimeiro pagamento disponível imediatamente após a assinatura.");
            }
        }

        private static String duration(int seasons) {
            return seasons + (seasons == 1 ? " temporada" : " temporadas");
        }

        private static final class OfferRenderer implements ListCellRenderer<Offer> {
            public Component getListCellRendererComponent(JList<? extends Offer> list, Offer offer,
                    int index, boolean selected, boolean focused) {
                JLabel row = new JLabel("<html><b style='font-size:14px'>" + offer.brand
                    + "</b><br><span style='color:#a7b4ae'>" + duration(offer.seasons)
                    + " · " + money(offer.annualValue) + " por temporada</span></html>");
                row.setIcon(ModUi.icon("shield", 26));
                row.setIconTextGap(14);
                row.setOpaque(true);
                row.setFont(ModUi.font(14, false));
                row.setForeground(list.isEnabled() ? ModUi.TEXT : ModUi.MUTED);
                row.setBackground(selected ? ModUi.SURFACE_ALT : ModUi.SURFACE);
                java.awt.Color edge = selected || focused ? ModUi.ACCENT : ModUi.BORDER;
                row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(edge, focused ? 2 : 1),
                    BorderFactory.createEmptyBorder(12, 14, 12, 14)));
                return row;
            }
        }
    }

    private static final class Offer {
        private static final String[] BRANDS = {
            "Spotify", "Emirates", "adidas", "Nike", "Betano", "Qatar Airways", "Mercado Livre"
        };
        final String brand;
        final long annualValue;
        final int seasons;

        Offer(String sponsor, long value, int duration) {
            brand = sponsor;
            annualValue = value;
            seasons = duration;
        }

        static Offer[] createFor(Club club) {
            int quality = Math.max(1, club.level + club.reputation / 3);
            long cash = Math.max(0L, club.money());
            long floor = 25000L + quality * 15000L;
            long base = Math.max(floor, Math.round(cash * (0.018d + Math.min(quality, 25) * 0.0015d)));
            int start = Math.abs(club.id * 31 + club.currentYear) % BRANDS.length;
            Offer[] result = new Offer[3];
            for (int index = 0; index < result.length; index++) {
                String sponsor = BRANDS[(start + index) % BRANDS.length];
                long value = base * (100 + index * 18) / 100;
                int duration = 1 + ((club.id + club.currentYear + index) & 1);
                result[index] = new Offer(sponsor, value, duration);
            }
            return result;
        }

        public String toString() {
            return brand + "  |  " + money(annualValue) + " por temporada  |  " + seasons
                + (seasons == 1 ? " temporada" : " temporadas");
        }
    }

    /** Uses the game's public club methods; no fields are added to the save format. */
    private static final class Club {
        final Object raw;
        final int id;
        final String name;
        final int level;
        final int reputation;
        final int currentYear;
        final String careerKey;

        private Club(Object gameClub) throws Exception {
            raw = gameClub;
            id = ((Integer) call(raw, "lk")).intValue();
            name = String.valueOf(call(raw, "getNome"));
            level = ((Integer) call(raw, "getNivel")).intValue();
            reputation = ((Integer) call(raw, "getReputacao")).intValue();
            currentYear = gameYear();
            careerKey = currentCareerKey();
        }

        static Club current() {
            try {
                for (Frame frame : Frame.getFrames()) {
                    Object club = findMainScreenClub(frame);
                    if (club != null) {
                        return new Club(club);
                    }
                }
            } catch (Exception ignored) {
                // The game is still on the initial screen or its UI changed.
            }
            return null;
        }

        long money() {
            try {
                return ((Long) call(raw, "kb")).longValue();
            } catch (Exception error) {
                return 0L;
            }
        }

        void addMoney(long amount) {
            try {
                call(raw, "e", new Class[] { Long.TYPE }, new Object[] {
                    Long.valueOf(Math.max(0L, money() + amount))
                });
            } catch (Exception error) {
                throw new IllegalStateException("Não foi possível creditar o patrocínio no caixa.", error);
            }
        }

        private static Object findMainScreenClub(Component component) throws Exception {
            if (component != null && "a.eg".equals(component.getClass().getName())) {
                Field field = component.getClass().getDeclaredField("zu");
                field.setAccessible(true);
                return field.get(component);
            }
            if (component instanceof Container) {
                for (Component child : ((Container) component).getComponents()) {
                    Object found = findMainScreenClub(child);
                    if (found != null) {
                        return found;
                    }
                }
            }
            return null;
        }

        private static int gameYear() {
            try {
                Class<?> game = Class.forName("c.a");
                Field save = game.getField("SR");
                return ((Integer) call(save.get(null), "H")).intValue();
            } catch (Exception ignored) {
                return 0;
            }
        }

        private static String currentCareerKey() {
            try {
                Class<?> game = Class.forName("c.a");
                Object save = game.getField("SR").get(null);
                Object info = call(save, "bs");
                if (info != null) {
                    String name = String.valueOf(call(info, "getN"));
                    String id = String.valueOf(call(info, "getI"));
                    if (name.length() > 0 || id.length() > 0) {
                        return (name + "-" + id).replace('|', '_');
                    }
                }
            } catch (Exception ignored) {
            }
            return "carreira-padrao";
        }
    }

    /** Sidecar state preserves the original save schema and the verified career key. */
    private static final class Store {
        static synchronized Contract contractFor(Club club) {
            return (Contract) SponsorshipState.contractFor(club);
        }

        static synchronized void save(Club club, Contract contract) {
            SponsorshipState.save(club, contract);
        }

        static synchronized void settleNewSeasons(Club club) {
            SponsorshipState.settleNewSeasons(club);
        }
    }

    private static final class Contract {
        final String brand;
        final long annualValue;
        final int originalSeasons;
        int remainingSeasons;
        int lastPaidYear;

        Contract(String sponsor, long value, int duration, int remaining, int paidYear) {
            brand = sponsor;
            annualValue = value;
            originalSeasons = duration;
            remainingSeasons = remaining;
            lastPaidYear = paidYear;
        }

        String encode() {
            return brand.replace("|", "") + "|" + annualValue + "|" + originalSeasons + "|"
                + remainingSeasons + "|" + lastPaidYear;
        }

        static Contract parse(String value) {
            if (value == null) {
                return null;
            }
            String[] fields = value.split("\\|", -1);
            if (fields.length != 5) {
                return null;
            }
            try {
                return new Contract(fields[0], Long.parseLong(fields[1]), Integer.parseInt(fields[2]),
                    Integer.parseInt(fields[3]), Integer.parseInt(fields[4]));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
    }

    private static Object call(Object target, String name) throws Exception {
        return call(target, name, new Class[0], new Object[0]);
    }

    private static Object call(Object target, String name, Class[] types, Object[] arguments) throws Exception {
        Method method = target.getClass().getMethod(name, types);
        return method.invoke(target, arguments);
    }

    private static synchronized void log(String message) {
        PrintWriter writer = null;
        try {
            File directory = UI_LOG.getParentFile();
            if (!directory.isDirectory()) {
                directory.mkdirs();
            }
            writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(UI_LOG, true), "UTF-8"));
            writer.println(System.currentTimeMillis() + " | " + message);
        } catch (IOException ignored) {
        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    private static String money(long value) {
        return NumberFormat.getCurrencyInstance(new Locale("pt", "BR")).format(value);
    }
}
