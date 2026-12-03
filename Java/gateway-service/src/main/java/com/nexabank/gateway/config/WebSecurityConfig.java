package com.nexabank.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // The /transaction API is called with curl/Postman (no browser session), so no CSRF token there.
                .csrf(csrf -> csrf.ignoringRequestMatchers("/transaction"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/transaction", "/login", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/customer/**").hasRole("CUSTOMER")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Demo logins, kept in memory. Passwords are stored BCrypt-hashed. */
    @Bean
    public UserDetailsService users(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("superadmin").password(encoder.encode("Admin#2026")).roles("SUPER_ADMIN").build(),
                User.withUsername("aarav").password(encoder.encode("Aarav#2026")).roles("CUSTOMER").build(),
                User.withUsername("priya").password(encoder.encode("Priya#2026")).roles("CUSTOMER").build());
    }
}
