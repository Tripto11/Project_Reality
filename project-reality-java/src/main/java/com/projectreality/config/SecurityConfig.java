package com.projectreality.config;

import com.projectreality.repository.UserAccountRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

/**
 * Public pages are view-only for everyone (no sign-in needed).
 * Only the owner/admin can edit projects; verifiers review reports;
 * authority and journalist accounts get their own dashboards.
 * Sign-up is required before login: an unregistered email cannot log in,
 * and a wrong password never logs in (BCrypt verification).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UserAccountRepository users) {
        return email -> users.findByEmailIgnoreCase(email.trim())
                .map(u -> new User(u.getEmail(), u.getPasswordHash(),
                        List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name()))))
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No account found for this email. Please create an account first."));
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/projects", "/projects/**", "/map",
                        "/report", "/track", "/track/**", "/about", "/compare", "/assistant",
                        "/login", "/signup", "/signup/**", "/css/**", "/js/**",
                        "/uploads/**", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/verifier/**").hasAnyRole("VERIFIER", "ADMIN")
                .requestMatchers("/authority/**").hasAnyRole("AUTHORITY", "ADMIN")
                .requestMatchers("/journalist/**").hasAnyRole("JOURNALIST", "ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/dashboard", false)
                .failureUrl("/login?error=true")
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/?loggedOut=true")
                .permitAll());
        return http.build();
    }
}
