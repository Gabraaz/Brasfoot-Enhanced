package mods;

import java.awt.*;
import java.io.*;
import java.util.*;
import javax.swing.*;

/** Which composer redraws each of Brasfoot's screens. */
public final class Screens {
    /** Takes the controls of a native screen and places them in the view. */
    public interface Composer { void compose(JComponent screen, View view) throws Exception; }
    /** The same for a native window: the launcher and the editor. */
    public interface FrameComposer { void compose(JFrame frame) throws Exception; }
    private static final Map<String, Composer> COMPOSERS = new HashMap<>();
    private static final Map<String, FrameComposer> FRAMES = new HashMap<>();
    static {
        MainDashboard.register(); SquadScreens.register(); AgendaScreens.register();
        MarketScreens.register(); TeamScreens.register(); TransferScreens.register(); NegotiationScreens.register();
        TableScreens.register(); AwardScreens.register(); LineupScreens.register(); MatchScreens.register(); CareerScreens.register();
        SeasonScreens.register(); ClubScreens.register(); EditorScreens.register();
    }
    private Screens() {}

    static void add(String nativeClass, Composer composer) { COMPOSERS.put(nativeClass, composer); }
    static void addFrame(String nativeClass, FrameComposer composer) { FRAMES.put(nativeClass, composer); }
    static boolean has(String nativeClass) { return COMPOSERS.containsKey(nativeClass); }

    static View compose(JComponent screen) { return compose(screen, screen.getPreferredSize()); }
    static View compose(JComponent screen, Dimension size) {
        Composer composer = COMPOSERS.get(screen.getClass().getName());
        if (composer != null) try {
            View view = new View(screen); composer.compose(screen, view); return view;
        } catch (Throwable error) { report(screen.getClass().getName(), error); }
        return asItIs(screen, size);
    }
    /** A screen nobody redrew: Brasfoot's own panel, with the controls of the theme, in the middle of the window. */
    private static View asItIs(JComponent screen, Dimension size) {
        screen.setBackground(Theme.SURFACE); Component way = null;
        for (String word : new String[] { "x", "fechar", "voltar", "cancelar", "ok" }) if (way == null) way = named(screen, word);
        return new View(screen).card("", Math.max(320, size.width) + 44).close(way).body(Ui.height(Ui.width(screen, size.width), size.height));
    }
    private static Component named(Container in, String word) {
        for (Component c : in.getComponents()) {
            String text = c instanceof AbstractButton ? ((AbstractButton) c).getText() : c instanceof JLabel && c.getMouseListeners().length > 0 ? ((JLabel) c).getText() : null;
            if (c.isVisible() && text != null && Ui.plain(text).trim().equalsIgnoreCase(word)) return c;
            Component inside = c instanceof Container ? named((Container) c, word) : null;
            if (inside != null) return inside;
        }
        return null;
    }

    /** Called at the end of the constructor of the native windows, before they are ever painted (see PatchTransfers). */
    public static void prepareFrame(Object frame) {
        FrameComposer composer = FRAMES.get(frame.getClass().getName());
        if (composer != null) try { composer.compose((JFrame) frame); } catch (Throwable error) { report(frame.getClass().getName(), error); }
    }

    /** A screen that could not be composed must never stop a career: it opens in the native layout and the reason is written down. */
    static void report(String where, Throwable error) {
        if (Boolean.getBoolean("mods.strict")) throw new IllegalStateException(where, error);
        System.err.println("Brasfoot Enhanced: " + where); error.printStackTrace();
        File folder = new File(System.getProperty("user.dir"), "mods");
        if (!folder.isDirectory()) return;
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(folder, "interface-erros.log"), true), "UTF-8"))) { out.println(new Date() + " " + where); error.printStackTrace(out); } catch (IOException unwritable) { /* Already on the console. */ }
    }
}
