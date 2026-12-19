package tn.enetcom.maintenance.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           SecurityContextRepository securityContextRepository,
                                           CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/api/auth/**",
                                "/",
                                "/connexion",
                                "/inscription",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/error"
                        ).permitAll()
                        .requestMatchers("/api/statistiques", "/api/statistiques/**").hasRole("RESPONSABLE")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/equipements", "/api/equipements/**",
                                "/api/techniciens", "/api/techniciens/**",
                                "/api/utilisateurs", "/api/utilisateurs/**",
                                "/api/planning", "/api/planning/**"
                        ).hasRole("RESPONSABLE")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/equipements", "/api/equipements/**",
                                "/api/techniciens", "/api/techniciens/**",
                                "/api/utilisateurs", "/api/utilisateurs/**",
                                "/api/planning", "/api/planning/**"
                        ).hasRole("RESPONSABLE")
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/equipements", "/api/equipements/**",
                                "/api/techniciens", "/api/techniciens/**",
                                "/api/utilisateurs", "/api/utilisateurs/**",
                                "/api/planning", "/api/planning/**"
                        ).hasRole("RESPONSABLE")
                        .requestMatchers("/api/demandes", "/api/demandes/**").authenticated()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, ex) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
                        .accessDeniedHandler((request, response, ex) ->
                                response.sendError(HttpServletResponse.SC_FORBIDDEN))
                );

        return http.build();
    }
}
