package cl.humboldt.sistema_documental.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Si ves este log al iniciar Spring, significa que ESTA config se está cargando.
        log.warn("[SecurityConfig] CARGADO ✅  (modo DEV: CSRF desactivado y permitAll)");

        http
            // ✅ Para desarrollo: evita 403 por CSRF en POST/PUT/DELETE
            .csrf(csrf -> csrf.disable())

            // ✅ Para desarrollo: deja todo accesible sin login
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }
}