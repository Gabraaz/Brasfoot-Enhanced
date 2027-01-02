package mods;

import best.ah;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/** The sponsor of a club: the offers, the contract in force and its payments. Nothing goes into Brasfoot's own saves: a file of the mod has one line for each save and club. */
final class Sponsorship {
    private static final String[] BRANDS = { "Spotify", "Emirates", "adidas", "Nike", "Betano", "Qatar Airways", "Mercado Livre" };
    private Sponsorship() {}

    static final class Offer {
        final String brand; final long yearly; final int seasons;
        Offer(String brand, long yearly, int seasons) { this.brand = brand; this.yearly = yearly; this.seasons = seasons; }
    }
    /** What was signed, how many payments are still to come and the season of the last one. Brasfoot counts the seasons from 1 (see {@link Game#year}). */
    static final class Contract {
        final String brand; final long yearly; final int seasons; int left, paid;
        Contract(String brand, long yearly, int seasons, int left, int paid) { this.brand = brand; this.yearly = yearly; this.seasons = seasons; this.left = left; this.paid = paid; }
        String encode() { return brand.replace("|", "") + "|" + yearly + "|" + seasons + "|" + left + "|" + paid; }
        static Contract parse(String line) {
            String[] f = line == null ? new String[0] : line.split("\\|", -1);
            if (f.length != 5) return null;
            try { return new Contract(f[0], Long.parseLong(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])); } catch (NumberFormatException damaged) { return null; }
        }
        boolean active(int season) { return left > 0 || paid >= season; }
        int last() { return paid + Math.max(0, left); }
    }

    /** Three brands each season. Strength, fame and cash decide how much they pay. */
    static Offer[] offers(ah club, int season) {
        int quality = Math.max(1, club.getNivel() + club.getReputacao() / 3); long floor = 25000L + quality * 15000L;
        long base = Math.max(floor, Math.round(Math.max(0, club.kb()) * (.018 + Math.min(quality, 25) * .0015)));
        Offer[] offers = new Offer[3]; int first = Math.abs(club.lk() * 31 + season) % BRANDS.length;
        for (int i = 0; i < offers.length; i++) offers[i] = new Offer(BRANDS[(first + i) % BRANDS.length], base * (100 + i * 18) / 100, 1 + ((club.lk() + season + i) & 1));
        return offers;
    }
    static synchronized Contract contract(ah club) { return Contract.parse(load().getProperty(key(club))); }
    /** The first payment comes with the signature. */
    static synchronized void sign(ah club, Offer offer, int season) { pay(club, offer.yearly); save(club, new Contract(offer.brand, offer.yearly, offer.seasons, Math.max(0, offer.seasons - 1), season)); }
    /** Pays what a new season owes. Called for every new main screen. */
    static synchronized void settle(ah club, int season) {
        Contract c = contract(club);
        if (c == null || c.left <= 0 || season <= c.paid) return;
        int seasons = Math.min(c.left, season - c.paid); pay(club, c.yearly * seasons); c.left -= seasons; c.paid += seasons; save(club, c);
    }
    private static void pay(ah club, long amount) { club.e(Math.max(0, club.kb() + amount)); }

    // ------------------------------------------------------------------ the file

    private static String key(ah club) { return "save:" + TransferNegotiation.careerKey() + "#club:" + club.lk(); }
    private static File file() { return new File(new File(System.getProperty("user.dir"), "mods"), "patrocinios.properties"); }
    private static void save(ah club, Contract c) { Properties all = load(); all.setProperty(key(club), c.encode()); write(all); }
    private static Properties load() { Properties all = new Properties(); if (file().isFile()) try (InputStream in = new FileInputStream(file())) { all.load(in); } catch (IOException unreadable) { /* As if nothing had been signed. */ } return all; }
    /** The new file only takes the place of the old one when it is complete. */
    private static void write(Properties all) {
        File folder = file().getParentFile(); Path next = new File(folder, "patrocinios.tmp").toPath();
        try {
            Files.createDirectories(folder.toPath());
            try (OutputStream out = Files.newOutputStream(next)) { all.store(out, "Brasfoot sponsorship contracts by save"); }
            try { Files.move(next, file().toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); } catch (AtomicMoveNotSupportedException e) { Files.move(next, file().toPath(), StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) { throw new IllegalStateException("Não foi possível salvar o patrocínio", e); }
    }
}
