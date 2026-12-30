package com.pvpwow.lfg.adapters.in.security;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The filter chain: who may call what.
 *
 * <p>Only ONE endpoint is public, and it is public on purpose: the board
 * (plus the static client build, which carries no data). It
 * is the product, it shows nothing private, and requiring a login to look at
 * it would mean requiring a Battle.net account to see whether the board is
 * worth signing into.
 *
 * <p>Everything else needs a session, which is what the {@code oauth2Login}
 * filter establishes. There is no form login and no basic auth: the only
 * password in this product belongs to Battle.net, and duplicating it here
 * would be inventing a second identity system.
 *
 * <p>CSRF stays ON for the same-site SPA: the token cookie is readable by
 * JavaScript, and mutations must return it in the X-XSRF-TOKEN header. The
 * session cookie's SameSite=Lax attribute is a second barrier, not the guard.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
final class SecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http,
                            BattleNetSignInHandler signIn,
                            ObjectMapper json) throws Exception {
        http
                .authorizeHttpRequests(requests -> requests
                        // The client build (index.html and its hashed assets) is public: it
                        // holds no data, and the login has to be reachable from it.
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/assets/**", "/favicon.*").permitAll()
                        // Render's wake-up interstitial and health probes send HEAD /.
                        .requestMatchers(HttpMethod.HEAD, "/", "/index.html").permitAll()
                        // The board, and only the board.
                        .requestMatchers(HttpMethod.GET, "/api/board").permitAll()
                        // The login handshake itself, plus the container's
                        // error dispatch, which must not bounce through the
                        // entry point or a 404 would become a 401.
                        .requestMatchers("/oauth2/**", "/login/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login.successHandler(signIn))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT)))
                .exceptionHandling(failure -> failure
                        .authenticationEntryPoint(new JsonAuthenticationEntryPoint(json)))
                // Security 7's SPA defaults: readable XSRF-TOKEN cookie
                // and plain X-XSRF-TOKEN header resolution.
                .csrf(csrf -> csrf.spa())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
