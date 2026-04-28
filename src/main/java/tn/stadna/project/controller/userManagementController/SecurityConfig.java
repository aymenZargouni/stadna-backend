package tn.stadna.project.controller.userManagementController;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter)
            throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {})
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error", "/error/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users/login", "/api/users/register", "/api/users/login-face")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/stadiums/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/stadiums/**").hasAnyRole("ADMIN", "STADIUM_OWNER")
                        .requestMatchers(HttpMethod.PUT, "/api/stadiums/**").hasAnyRole("ADMIN", "STADIUM_OWNER")
                        .requestMatchers(HttpMethod.DELETE, "/api/stadiums/**").hasAnyRole("ADMIN", "STADIUM_OWNER")
                        .requestMatchers(HttpMethod.GET, "/api/bookings/stadium/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/bookings/queue/stadium/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/bookings/queue/count/stadium/**").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/bookings/cleanup/declined").hasRole("ADMIN")
                        .requestMatchers("/api/bookings/**").authenticated()
                        .requestMatchers("/api/notifications/stream/**").permitAll()
                        .requestMatchers("/api/notifications/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users/me/face").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/users/me/face").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/forums/*/vote").authenticated()
                        .requestMatchers("/api/forums/**").permitAll()
                        .requestMatchers("/ws/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/me").authenticated()
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .requestMatchers("/uploads/**").permitAll()
                        .anyRequest().authenticated()




                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(List.of("http://localhost:4200"));
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cfg.setExposedHeaders(List.of("Authorization"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
