package br.com.artevidros.config;

import br.com.artevidros.business.auth.JwtAuthFilter;
import br.com.artevidros.core.controllers.response.ApiResponse;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** O acesso é só por token; impede a criação do usuário padrão com senha gerada no console. */
    @Bean
    UserDetailsService semUsuariosEmMemoria() {
        return nome -> {
            throw new UsernameNotFoundException("Autenticação por token");
        };
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, JwtAuthFilter jwtFilter, ObjectMapper json) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/renovar", "/api/auth/recuperar-senha",
                                "/api/auth/redefinir-senha", "/api/auth/redefinir-senha/validar").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/publico/propostas/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/publico/projeto-3d/*", "/api/publico/projeto-3d/*/foto").permitAll()
                        .requestMatchers("/api/auth/sair", "/api/auth/trocar-senha").authenticated()
                        .anyRequest().hasRole("ADMIN"))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escrever(res, json, HttpStatus.UNAUTHORIZED,
                                "Sessão expirada. Entre novamente."))
                        .accessDeniedHandler((req, res, ex) -> escrever(res, json, HttpStatus.FORBIDDEN,
                                "Acesso negado.")))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static void escrever(jakarta.servlet.http.HttpServletResponse res, ObjectMapper json, HttpStatus status,
            String mensagem) throws java.io.IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(json.writeValueAsString(ApiResponse.erro(mensagem)));
    }
}
