package space.cosmocats.marketplace.shared.config;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;
import space.cosmocats.marketplace.shared.security.CosmoSecurityProperties;
import space.cosmocats.marketplace.shared.security.GithubAuthoritiesMapper;

/**
 * Two filter chains:
 * <ul>
 *   <li>{@code /api/**} - stateless, every request needs a Bearer token (JWT) from the OAuth 2.0 server.
 *       Roles come from the {@code roles} claim, e.g. {@code ["USER"]} -> ROLE_USER.</li>
 *   <li>everything else - browser login with GitHub (OAuth 2.0 client), session based.</li>
 * </ul>
 * Errors of both API checks (no token, bad token, not allowed) are answered as problem details
 * by {@link space.cosmocats.marketplace.shared.web.ProblemDetailsAdvice}, like any other API error.
 */
@Configuration(proxyBeanMethods = false)
@Profile("!no-auth")
@EnableConfigurationProperties(CosmoSecurityProperties.class)
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain apiFilterChain(HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, ex) ->
                resolver.resolveException(request, response, null, ex);
        AccessDeniedHandler forbidden = (request, response, ex) ->
                resolver.resolveException(request, response, null, ex);
        http.securityMatcher("/api/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesFromJwt()))
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // no cookies on the API, so there is nothing for CSRF to protect
                .csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain browserFilterChain(HttpSecurity http, GithubAuthoritiesMapper githubRoles) throws Exception {
        http.authorizeHttpRequests(requests -> requests
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login.userInfoEndpoint(userInfo -> userInfo.userAuthoritiesMapper(githubRoles)))
                .logout(withDefaults());
        return http.build();
    }

    @Bean
    GithubAuthoritiesMapper githubAuthoritiesMapper(CosmoSecurityProperties properties) {
        return new GithubAuthoritiesMapper(properties);
    }

    static JwtAuthenticationConverter rolesFromJwt() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
