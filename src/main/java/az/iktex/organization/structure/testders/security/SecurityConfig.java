package az.iktex.organization.structure.testders.security;

import az.iktex.organization.structure.testders.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String[] PUBLIC_URLS = {
            "/api/auth/register", "/api/auth/login", "/api/auth/refresh",
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error"
    };

    // Hər kəs oxuya bilər, MANAGER yaza bilər, yalnız ADMIN silə bilər
    private static final String[] CATALOG_URLS = {
            "/api/students/**", "/api/courses/**", "/api/authors/**", "/api/books/**"
    };

    // Hər kəs oxuya bilər, yazmaq və silmək yalnız ADMIN
    private static final String[] ORGANIZATION_URLS = {"/api/departments/**", "/api/employees/**"};

    // Şəxsi məlumat: oxumaq ADMIN və MANAGER, qalanı yalnız ADMIN
    private static final String USERS_URL = "/api/users/**";

    private final JwtAuthenticationFilter jwtFilter;
    private final RestAuthenticationEntryPoint entryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // CSRF hücumu brauzerin cookie-ni (məs. JSESSIONID) başqa saytdan gələn sorğuya avtomatik
                // əlavə etməsinə əsaslanır. Bizdə cookie/session yoxdur: token Authorization header-ində gedir,
                // brauzer onu özü əlavə etmir, başqa sayt da onu oxuya bilmir. Ona görə CSRF qorunması lazım deyil.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_URLS).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // daha spesifik qaydalar yuxarıda, anyRequest() ən sonda
                        .requestMatchers(HttpMethod.GET, USERS_URL).hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(USERS_URL).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, ORGANIZATION_URLS).authenticated()
                        .requestMatchers(ORGANIZATION_URLS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, CATALOG_URLS).authenticated()
                        .requestMatchers(HttpMethod.POST, CATALOG_URLS).hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.PUT, CATALOG_URLS).hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers(HttpMethod.PATCH, CATALOG_URLS).hasAnyRole("ADMIN", "MANAGER")
                        // Bütün DELETE controller metodlarında əlavə olaraq @PreAuthorize("hasRole('ADMIN')") var:
                        // URL qaydası səhvən silinsə belə metod qorunmuş qalır
                        .requestMatchers(HttpMethod.DELETE, CATALOG_URLS).hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // Filter @Component olduğu üçün Boot onu ümumi servlet filter kimi də qeydə alır.
    // Yalnız security chain daxilində işləsin deyə avtomatik qeydiyyatı söndürürük.
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        var reg = new FilterRegistrationBean<>(filter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
