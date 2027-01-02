package mods;

/** The match, penalty shootouts and the results of the round. */
final class MatchScreens {
    private MatchScreens() {}
    static void register() {
        Screens.add("a.dV", MatchLive::open);
        Screens.add("a.hk", MatchRound::open);
        Screens.add("a.gb", MatchPenalties::kick);
        Screens.add("a.bg", MatchPenalties::shootout);
    }
}
