package space.cosmocats.marketplace.shared.security;

import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Who is logged in through GitHub and which marketplace roles they got. */
@RestController
public class MeController {

    public record MeResponse(String login, String name, List<String> roles) {
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal OAuth2User user) {
        if (user == null) {
            // no-auth profile: nobody is logged in
            return new MeResponse("anonymous", null, List.of());
        }
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .sorted()
                .toList();
        return new MeResponse(user.getAttribute("login"), user.getAttribute("name"), roles);
    }
}
