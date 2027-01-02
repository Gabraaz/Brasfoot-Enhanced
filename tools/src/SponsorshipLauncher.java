package mods;

/** Entry point of the executable, which carries this name since the first version of the mod: it dresses Swing before Brasfoot builds its first window. */
public final class SponsorshipLauncher {
    private SponsorshipLauncher() {}

    public static void main(String[] args) {
        Theme.install();
        try { Class.forName("best.h2").getMethod("main", String[].class).invoke(null, new Object[] { args }); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Não foi possível iniciar o Brasfoot.", error); }
    }
}
