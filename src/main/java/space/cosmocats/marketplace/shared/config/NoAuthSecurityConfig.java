package space.cosmocats.marketplace.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Local run without any login: {@code ./gradlew bootRun --args='--spring.profiles.active=no-auth'}.
 * Every request is let through and the role checks on the services are off.
 * Never use it outside a developer machine.
 */
@Configuration(proxyBeanMethods = false)
@Profile(NoAuthSecurityConfig.PROFILE)
public class NoAuthSecurityConfig {

    public static final String PROFILE = "no-auth";

    @Bean
    SecurityFilterChain openFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable());
        return http.build();
    }
}
