package com.daena.backend.config;

import com.daena.backend.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:3001}")
    private String allowedOrigins;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    // ── CORS: allow Next.js dev server ──────────────────────────────────────
    // CORS: allow configured frontend origins (comma-separated).
    // Set app.cors.allowed-origins / APP_CORS_ALLOWED_ORIGINS in production, e.g.
    // https://your-frontend.up.railway.app,http://localhost:3000
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/actuator/**").permitAll()
                // Public read-only catalog endpoints
                .requestMatchers(org.springframework.http.HttpMethod.GET,
                    "/api/categories/**",
                    "/api/subcategories/**",
                    "/api/products/**",
                    "/api/product-images/**",
                    "/api/product-variants/**",
                    "/api/currency",
                    "/api/currency/**"
                ).permitAll()
                // Stripe webhook (must be public, verified by signature)
                .requestMatchers("/api/stripe/webhook").permitAll()
                .requestMatchers("/api/webhooks/stripe").permitAll()
                // Public order tracking
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/orders/track").permitAll()
                // GET /api/orders/{orderNumber} — open for token-based guest access (controller verifies token)
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/orders/**").permitAll()
                // POST /api/orders/{orderNumber}/upload-receipt — guests use token param
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/orders/*/upload-receipt").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/checkout/**").permitAll()                // Shipping quote — guests and logged-in users both need this
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/shipping/quote").permitAll()
                // Public tier benefits
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/tiers/all").permitAll()
                // Serve uploaded images publicly
                .requestMatchers("/uploads/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
