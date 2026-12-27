package space.cosmocats.marketplace.shared.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;
import org.springframework.test.web.servlet.MockMvc;
import space.cosmocats.marketplace.shared.config.SecurityConfig;

/** Browser filter chain: login through GitHub (OAuth 2.0 client). */
@WebMvcTest(MeController.class)
@Import(SecurityConfig.class)
class GithubLoginTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void anonymousVisitorIsSentToGithubLogin() throws Exception {
        mvc.perform(get("/me"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/oauth2/authorization/github"));
    }

    @Test
    void loggedInCatSeesItsGithubLoginAndRoles() throws Exception {
        Map<String, Object> github = Map.of("id", 42, "login", "cosmo-cat", "name", "Cosmo Cat");

        mvc.perform(get("/me").with(oauth2Login()
                        .attributes(attributes -> attributes.putAll(github))
                        .authorities(new OAuth2UserAuthority(github), GithubAuthoritiesMapper.ROLE_USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("cosmo-cat"))
                .andExpect(jsonPath("$.name").value("Cosmo Cat"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));
    }
}
