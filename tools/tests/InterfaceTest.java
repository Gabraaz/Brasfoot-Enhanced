package mods;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.*;
import javax.swing.*;

/**
 * Plays a copy of the game, from a new career to a few rounds, and looks at every screen on the way: a single window, every screen
 * in the new look, nothing that a person could not read, reach or find, and no incomplete picture while one gives its place to
 * another. The pictures stay in the output folder.
 * Arguments: folder of the game, size of the window, output folder, rounds to play.
 */
public final class InterfaceTest {
    /** Name of the picture and method of the main screen that opens it, with its arguments. */
    private static final String[][] SCREENS = {
        { "calendario", "ad", "false" }, { "amistosos", "re" }, { "empregos", "AI" }, { "ranking-tecnicos", "ro" }, { "tecnicos", "rn" }, { "transferencias", "dp", "0" }, { "trocas-tecnicos", "dp", "1" }, { "trofeus-tecnico", "rx" },
        { "campeoes", "rl" }, { "ranking-clubes", "ri" }, { "ranking-selecoes", "AN" }, { "artilheiros", "rk" }, { "assistencias", "rj" }, { "galeria", "rw" }, { "time-rodada", "do", "0" }, { "time-ano", "do", "1" }, { "bola-ouro", "rg" }, { "confrontos", "rh" },
        { "preferencias", "rv" }, { "sobre", "rp" }, { "numeracao", "qM" }, { "emprestados", "qO" }, { "retrospecto", "qP" }, { "cores", "qQ" }, { "contrato", "qS" }, { "financas", "qT" }, { "aposentar", "qW" }, { "vender", "qX" },
        { "juniores", "qY" }, { "estadio", "ra" }, { "tabelas", "qV" }, { "mensagens", "rm" }, { "estatisticas", "qC" }, { "procura", "dn", "1" }, { "times", "G", "null" }
    };
    private static final String[] SECTIONS = { "Agenda", "Tabelas", "Estádio", "Juniores", "Times", "Procura", "Técnicos", "História", "Patrocínio", "Elenco" };
    private static final String[] WAYS_OUT = { "Bater", "Continuar", "Fechar", "OK", "Recusar", "Encerrar", "Próxim", "Avançar", "Iniciar", "Rejeitar", "Voltar", "Não", "Cancelar", "Jogar" };
    private static final Set<String> FOUND = new LinkedHashSet<>();
    private static Path output;
    private static int pictures;
    private static Camera camera;
    private InterfaceTest() {}

    public static void main(String[] args) throws Exception {
        Path game = copy(Paths.get(args[0])); String[] size = args[1].split("x"); output = Paths.get(args[2]); Files.createDirectories(output); int rounds = Integer.parseInt(args[3]);
        System.setProperty("user.dir", game.toString()); PrintStream said = System.out; System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        System.setErr(new PrintStream(new FileOutputStream(output.resolve("erros.txt").toFile()), true, "UTF-8") { @Override public void println(Object o) { super.println(o); if (o instanceof Throwable) problem("ERRO | " + o); } });
        Thread limit = new Thread(() -> { try { Thread.sleep(170000); } catch (InterruptedException e) { return; } said.println("Interface " + args[1] + ": passou do tempo em " + where()); Runtime.getRuntime().halt(1); }); limit.setDaemon(true); limit.start();
        Toolkit.getDefaultToolkit().addAWTEventListener(e -> { if (e.getSource() instanceof JDialog && e.getID() == HierarchyEvent.HIERARCHY_CHANGED && ((JDialog) e.getSource()).isShowing()) problem("JANELA SOLTA | " + e.getSource().getClass().getName()); }, AWTEvent.HIERARCHY_EVENT_MASK);
        SponsorshipLauncher.main(new String[0]); ask(() -> { RepaintManager.setCurrentManager(camera = new Camera()); return null; });
        try {
            newCareer(Integer.parseInt(size[0]), Integer.parseInt(size[1]));
            look("principal");
            for (String[] s : SCREENS) { int open = open().size(); act(() -> Ui.call(career(), s[1], Arrays.stream(s).skip(2).map(InterfaceTest::value).toArray())); if (ask(() -> open().size()) == open) problem("NAO ABRIU | " + s[0]); else look(s[0]); leaveAll(); }
            trip(); play(rounds);
        } catch (Throwable stopped) { problem("PAROU | " + where() + " | " + stopped); stopped.printStackTrace(); }
        for (String p : FOUND) said.println("  " + p);
        said.println("Interface " + args[1] + ": " + pictures + " telas vistas, " + FOUND.size() + " problemas. Fotos em " + output);
        try { delete(game); } catch (IOException open) { /* The game still holds a file; Windows clears the folder later. */ }
        Runtime.getRuntime().halt(FOUND.isEmpty() ? 0 : 1);
    }
    private static synchronized void problem(String p) { FOUND.add(p); }
    private static Object value(String s) { return s.equals("null") ? null : s.matches("\\d+") ? (Object) Integer.valueOf(s) : Boolean.valueOf(s); }

    // ------------------------------------------------------------------ playing

    private static void newCareer(int width, int height) throws Exception {
        until("a abertura", () -> Shell.host() != null); look("abertura");
        act(() -> Ui.click(Ui.field(Shell.host(), "aft"))); until("a nova carreira", () -> screen("a.hU") != null); resize(width, height); look("nova-carreira");
        act(() -> Ui.<JButton>field(screen("a.hU"), "Bw").doClick(0)); until("o técnico", () -> screen("a.bV") != null); look("tecnico");
        act(() -> { a.bV coach = (a.bV) screen("a.bV"); Ui.<JTextField>field(coach, "uf").setText("Teste"); coach.or(); if (c.a.SR.isJogaRegionais()) best.p.dh(); c.a.SR.setUsaSons(false); coach.AB(); });
        play(0);
    }
    private static void resize(int width, int height) throws Exception { ask(() -> { camera.appeared = 0; JFrame f = Shell.host(); f.setExtendedState(Frame.NORMAL); f.setBounds(0, 0, width, height); f.validate(); return null; }); }
    /** Goes on until that many rounds end on the main screen, answering whatever appears in between. */
    private static void play(int rounds) throws Exception {
        long end = System.currentTimeMillis() + 90000; Set<String> seen = new HashSet<>(); int played = 0;
        while (System.currentTimeMillis() < end) {
            JComponent s = ask(Shell::front); boolean alert = ask(() -> !open().isEmpty() && open().get(open().size() - 1).screen == null); String n = s == null ? "" : s.getClass().getName();
            if (!alert && n.equals("a.eg")) { if (played++ >= rounds) return; act(() -> Ui.<JButton>field(s, "HU").doClick(0)); continue; }
            if (!alert && (n.equals("a.hz") || n.equals("a.gb"))) { Thread.sleep(60); continue; }
            if (seen.add(alert ? "aviso" : n)) look("jogo-" + (alert ? "aviso" : n.substring(2)));
            if (alert) press(WAYS_OUT);
            else if (n.equals("a.fw")) act(() -> { Ui.<JTextField>field(s, "IA").setText("teste"); Ui.<JButton>field(s, "zn").doClick(0); });
            else if (n.equals("a.bz")) act(() -> { Ui.<JComboBox<?>>field(s, "Bf").setSelectedIndex(4); Ui.<JButton>field(s, "Bn").doClick(0); });
            else if (n.equals("a.dV")) { ask(() -> { Object clock = Ui.field(s, "GO"); if (clock instanceof javax.swing.Timer) ((javax.swing.Timer) clock).setDelay(1); return null; }); Thread.sleep(80); }
            else if (n.equals("a.hk")) act(() -> Ui.<JButton>field(s, "zK").doClick(0));
            else press(WAYS_OUT);
        }
        throw new IllegalStateException("as rodadas não terminaram");
    }
    /** From one section to the next by the bar at the top: the window goes straight to the new page. */
    private static void trip() throws Exception {
        for (String section : SECTIONS) {
            camera.painted.clear(); act(() -> button(career(), section).doClick(0));
            if (camera.painted.size() != 1) problem("PASSOU POR OUTRA TELA | " + section + " | " + camera.painted);
        }
    }
    /** The first known answer on the screen in front; its X when there is none. */
    private static void press(String[] words) throws Exception {
        act(() -> {
            View top = open().isEmpty() ? null : open().get(open().size() - 1); Container in = top == null ? Shell.host().getContentPane() : top.root; choose(in);
            for (String w : words) { AbstractButton b = button(in, w); if (b != null) { b.doClick(0); return; } }
            if (top != null && top.canLeave()) top.leave(); else problem("SEM SAIDA | " + where());
        });
    }
    private static AbstractButton button(Container in, String word) {
        for (Component c : in.getComponents()) {
            if (!c.isVisible()) continue;
            if (c instanceof AbstractButton && c.isEnabled() && Audit.text(c).startsWith(word)) return (AbstractButton) c;
            AbstractButton inside = c instanceof Container ? button((Container) c, word) : null; if (inside != null) return inside;
        }
        return null;
    }
    /** Some screens only go on after a line of a list is chosen. */
    private static void choose(Container in) { for (Component c : in.getComponents()) if (c instanceof JTable) { JTable t = (JTable) c; if (t.getRowCount() > 0 && t.getSelectedRow() < 0 && t.getRowSelectionAllowed()) t.setRowSelectionInterval(0, 0); } else if (c instanceof Container) choose((Container) c); }
    private static void leaveAll() throws Exception { for (int i = 0; i < 4 && !ask(() -> open().isEmpty()); i++) act(() -> { View v = open().get(open().size() - 1); if (v.canLeave()) v.leave(); else press(WAYS_OUT); }); }

    // ------------------------------------------------------------------ looking

    private static void look(String name) throws Exception {
        settle(); String file = String.format("%02d-%s.png", ++pictures, name);
        ask(() -> {
            JRootPane window = Shell.host().getRootPane(); window.validate(); BufferedImage image = new BufferedImage(window.getWidth(), window.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = image.createGraphics(); window.paint(g); g.dispose();
            List<View> open = open(); Component front = open.isEmpty() ? window.getLayeredPane() : open.get(open.size() - 1).root; Object screen = open.isEmpty() || open.get(open.size() - 1).screen != null ? Shell.front() : null; if (screen == null && open.isEmpty()) screen = Shell.host();
            Audit audit = new Audit(image, window, Audit.names(screen)); audit.look(front); audit.light(); if (screen != null) audit.lost(screen, front);
            if (screen instanceof JComponent && !screen.getClass().getName().equals("a.eg") && !Screens.has(screen.getClass().getName())) audit.problems.add("DESENHO ANTIGO | " + screen.getClass().getName());
            for (String p : audit.problems) problem(name + ": " + p);
            javax.imageio.ImageIO.write(image, "png", output.resolve(file).toFile()); return null;
        });
    }
    private static String where() { try { return ask(() -> { StringBuilder b = new StringBuilder(); JFrame f = Shell.host(); JComponent s = Shell.screen(f); b.append(s != null ? s.getClass().getName() : f == null ? "nenhuma janela" : f.getClass().getName()); for (View v : open()) b.append(" > ").append(v.screen == null ? "aviso" : v.screen.getClass().getName()); return b.toString(); }); } catch (Exception e) { return "uma tela que não responde"; } }
    private static List<View> open() { return Shell.views(); }
    private static JComponent career() { JComponent s = Shell.career(); if (s == null) throw new IllegalStateException("fora da tela principal"); return s; }
    private static JComponent screen(String type) { JComponent s = Shell.front(); return s != null && s.getClass().getName().equals(type) ? s : null; }

    /** Looks at the window after each painting. A screen that still changes just after appearing was shown before it was ready. */
    private static final class Camera extends Painter {
        final List<String> painted = Collections.synchronizedList(new ArrayList<>());
        long appeared; private String shown = ""; private int[] last = {}; private boolean busy;
        @Override public void paintDirtyRegions() {
            super.paintDirtyRegions();
            if (busy || held != null || Shell.host() == null) return;
            busy = true; try { compare(Shell.host().getRootPane(), where()); } finally { busy = false; }
        }
        private void compare(JRootPane window, String now) {
            int w = window.getWidth() / 2, h = window.getHeight() / 2, changed = 0; if (w < 1 || h < 1) return;
            BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); Graphics2D g = image.createGraphics(); g.scale(.5, .5); window.paint(g); g.dispose();
            int[] all = image.getRaster().getPixels(0, 0, w, h, (int[]) null); if (all.length != last.length) changed = all.length; else for (int i = 0; i < all.length; i++) if (Math.abs(all[i] - last[i]) > 24) changed++;
            last = all; if (changed < 40) return;
            long time = System.nanoTime(); if (!now.equals(shown)) { shown = now; appeared = time; painted.add(now); return; }
            // The match changes by itself.
            if (appeared != 0 && time - appeared < 400_000_000L && !now.contains("a.dV")) problem("APARECEU INCOMPLETA | " + now + " | mudou " + changed / 3 + " pontos depois de " + (time - appeared) / 1000000 + " ms");
        }
    }

    // ------------------------------------------------------------------ waiting

    private static <T> T ask(Callable<T> question) throws Exception { if (EventQueue.isDispatchThread()) return question.call(); FutureTask<T> t = new FutureTask<>(question); EventQueue.invokeLater(t); return t.get(20, TimeUnit.SECONDS); }
    private interface Step { void run() throws Exception; }
    /** A click may open a screen and wait for it to close, so nobody waits for the click itself. */
    private static void act(Step step) throws Exception { EventQueue.invokeLater(() -> { if (camera != null) camera.appeared = 0; try { step.run(); } catch (Throwable t) { while (t.getCause() != null) t = t.getCause(); problem("ERRO | " + where() + " | " + t); t.printStackTrace(); } }); settle(); }
    private static void settle() throws Exception { String last = ""; for (int same = 0; same < 3; ) { Thread.sleep(40); String now = where(); same = now.equals(last) ? same + 1 : 0; last = now; } }
    private static void until(String what, Callable<Boolean> ready) throws Exception { for (long end = System.currentTimeMillis() + 30000; !ask(ready); Thread.sleep(40)) if (System.currentTimeMillis() > end) throw new IllegalStateException("não apareceu: " + what); settle(); }

    // ------------------------------------------------------------------ a copy of the game

    /** Pictures are never changed by the game and may be shared; everything else is copied. Saves and the files of the mod stay out. */
    private static Path copy(Path game) throws IOException {
        Path to = Files.createTempDirectory("brasfoot-interface-"); Files.createDirectory(to.resolve("sav"));
        for (String name : new String[] { "teams", "selecoes", "conf_estadual", "conf_ligas_nacionais", "img", "sons", "trofeus", "options.bcf" }) if (Files.exists(game.resolve(name))) try (Stream<Path> all = Files.walk(game.resolve(name))) {
            for (Path f : all.collect(Collectors.toList())) {
                Path target = to.resolve(game.relativize(f).toString());
                if (Files.isDirectory(f)) Files.createDirectories(target); else if (!f.toString().matches(".*\\.(png|jpg)")) Files.copy(f, target); else try { Files.createLink(target, f); } catch (IOException otherDisk) { Files.copy(f, target); }
            }
        }
        return to;
    }
    private static void delete(Path folder) throws IOException { try (Stream<Path> all = Files.walk(folder)) { for (Path f : all.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) Files.delete(f); } }
}
