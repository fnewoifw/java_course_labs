package space.cosmocats.marketplace.shared.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** {@code cosmo.security.*}: GitHub logins that get the ADMIN role after GitHub login. */
@ConfigurationProperties("cosmo.security")
public record CosmoSecurityProperties(@DefaultValue List<String> adminLogins) {
}
