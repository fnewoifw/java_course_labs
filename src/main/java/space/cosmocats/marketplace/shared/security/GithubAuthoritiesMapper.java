package space.cosmocats.marketplace.shared.security;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;

/**
 * Turns a GitHub login into marketplace roles: everyone who logs in is USER,
 * the logins from {@code cosmo.security.admin-logins} are ADMIN as well.
 */
public class GithubAuthoritiesMapper implements GrantedAuthoritiesMapper {

    static final SimpleGrantedAuthority ROLE_USER = new SimpleGrantedAuthority("ROLE_USER");
    static final SimpleGrantedAuthority ROLE_ADMIN = new SimpleGrantedAuthority("ROLE_ADMIN");

    private final Set<String> adminLogins;

    public GithubAuthoritiesMapper(CosmoSecurityProperties properties) {
        this.adminLogins = properties.adminLogins().stream()
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Collection<? extends GrantedAuthority> mapAuthorities(Collection<? extends GrantedAuthority> authorities) {
        Set<GrantedAuthority> mapped = new LinkedHashSet<>(authorities);
        for (GrantedAuthority authority : authorities) {
            if (authority instanceof OAuth2UserAuthority user) {
                mapped.add(ROLE_USER);
                Object login = user.getAttributes().get("login");
                if (login != null && adminLogins.contains(login.toString().toLowerCase())) {
                    mapped.add(ROLE_ADMIN);
                }
            }
        }
        return mapped;
    }
}
