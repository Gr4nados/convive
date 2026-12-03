package com.convive.app.acceso;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import com.convive.app.acceso.ReglasAcceso.Regla;

/** RNF-01, RNF-02, RNF-04: BCrypt, permisos en el servidor y proteccion CSRF (activa por defecto). */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    @Bean
    public PasswordEncoder codificadorContrasenas() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http, ManejadorAccesoDenegado accesoDenegado,
            ManejadorFalloLogin falloLogin) throws Exception {
        http
                .authorizeHttpRequests(autorizacion -> {
                    // "/" es publica: sin sesion muestra la pagina de presentacion y con sesion el inicio
                    autorizacion.requestMatchers("/", "/login", "/error", "/css/**").permitAll();
                    for (Regla regla : ReglasAcceso.REGLAS) {
                        String[] roles = regla.roles().stream().map(Rol::name).toArray(String[]::new);
                        if (regla.metodo() == null) {
                            autorizacion.requestMatchers(regla.patrones()).hasAnyRole(roles);
                        } else {
                            autorizacion.requestMatchers(regla.metodo(), regla.patrones()).hasAnyRole(roles);
                        }
                    }
                    autorizacion.anyRequest().authenticated();
                })
                .formLogin(login -> login
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .failureHandler(falloLogin)
                        .permitAll())
                .logout(salida -> salida
                        .logoutSuccessUrl("/login?salio")
                        .permitAll())
                .exceptionHandling(excepciones -> excepciones.accessDeniedHandler(accesoDenegado));
        return http.build();
    }
}
