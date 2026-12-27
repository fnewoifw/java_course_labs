package space.cosmocats.marketplace.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Turns on {@code @PreAuthorize} on the services (see {@link space.cosmocats.marketplace.shared.security.Access}).
 * Off in the no-auth profile, where nobody is logged in.
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@Profile("!no-auth")
public class MethodSecurityConfig {
}
