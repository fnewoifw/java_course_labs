package space.cosmocats.marketplace.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SpaceVocabularyTest {

    @ParameterizedTest
    @ValueSource(strings = {"Star Bowl", "GALAXY milk", "antigravity yarn", "Rocket-shaped toy"})
    void findsCosmicWordsInAnyCase(String name) {
        assertThat(SpaceVocabulary.mentionedIn(name)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Plain Bowl", "", "Cat food"})
    void rejectsNamesWithoutCosmicWords(String name) {
        assertThat(SpaceVocabulary.mentionedIn(name)).isFalse();
    }
}
