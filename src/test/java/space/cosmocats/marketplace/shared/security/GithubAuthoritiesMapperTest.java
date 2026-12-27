package space.cosmocats.marketplace.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;

class GithubAuthoritiesMapperTest {

    private final GithubAuthoritiesMapper mapper =
            new GithubAuthoritiesMapper(new CosmoSecurityProperties(List.of(" Boss-Cat ")));

    private static OAuth2UserAuthority github(String login) {
        return new OAuth2UserAuthority(Map.of("id", 1, "login", login));
    }

    @Test
    void everyGithubUserIsUser() {
        assertThat(mapper.mapAuthorities(List.of(github("kitten"))))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("OAUTH2_USER", "ROLE_USER");
    }

    @Test
    void loginsFromTheListAreAlsoAdmin() {
        assertThat(mapper.mapAuthorities(List.of(github("boss-cat"))))
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_USER", "ROLE_ADMIN");
    }
}
