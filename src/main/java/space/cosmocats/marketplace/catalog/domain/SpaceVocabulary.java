package space.cosmocats.marketplace.catalog.domain;

import java.util.Locale;
import java.util.Set;

/** Words that make a product name "cosmic". Used by the domain rule and by {@code @CosmicWordCheck}. */
public final class SpaceVocabulary {

    public static final Set<String> TERMS = Set.of(
            "star", "galaxy", "galactic", "comet", "cosmic", "cosmos", "nebula", "planet", "moon",
            "asteroid", "meteor", "orbit", "nova", "rocket", "space", "antigravity");

    private SpaceVocabulary() {
    }

    public static boolean mentionedIn(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return TERMS.stream().anyMatch(lower::contains);
    }
}
