
package pe.maxstore.config;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, pe.maxstore.service.PermisosService permisos) throws Exception {

        http

                .authorizeHttpRequests(auth -> auth

                        // Procesamiento interno de errores

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // Recursos y paginas publicas

                        .requestMatchers(
                                "/css/**",
                                "/js/**",
                                "/img/**",
                                "/favicon.ico",
                                "/login",
                                "/catalogo",
                                "/catalogo/**"
                        ).permitAll()

                        .requestMatchers("/admin/**", "/usuarios/**", "/roles/**", "/categorias/**", "/reportes/**", "/auditoria/**", "/finanzas/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"ADMIN_ONLY")))
                        .requestMatchers("/productos/nuevo", "/productos/editar/**", "/productos/importar/**", "/productos/etiquetas/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"GESTION_PRODUCTOS")))
                        .requestMatchers(HttpMethod.GET,"/productos/**","/imagenes/productos/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"PRODUCTOS")))
                        .requestMatchers("/productos/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"GESTION_PRODUCTOS")))
                        .requestMatchers(HttpMethod.GET,"/inventario/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"INVENTARIO")))
                        .requestMatchers("/inventario/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"ENTRADAS")))
                        .requestMatchers("/compras/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"COMPRAS")))
                        .requestMatchers(HttpMethod.GET,"/ventas/buscar").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"VENTAS") || permisos.permite(a.get(),"COTIZACIONES")))
                        .requestMatchers("/ventas/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"VENTAS")))
                        .requestMatchers("/caja/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"CAJA")))
                        .requestMatchers("/clientes/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"CLIENTES")))
                        .requestMatchers("/pedidos/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"PEDIDOS")))
                        .requestMatchers("/cotizaciones/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"COTIZACIONES")))
                        .requestMatchers("/", "/dashboard/**").access((a,c)->new org.springframework.security.authorization.AuthorizationDecision(permisos.permite(a.get(),"INICIO")))
                        // Denegar rutas no autorizadas

                        .anyRequest().denyAll()

                )

                // Configuracion del inicio de sesion

                .formLogin(form -> form

                        .loginPage("/login")

                        .loginProcessingUrl("/login")

                        .usernameParameter("username")

                        .passwordParameter("password")

                        .defaultSuccessUrl("/", true)

                        .failureUrl("/login?error")

                        .permitAll()

                )

                // Configuracion del cierre de sesion

                .logout(logout -> logout

                        .logoutUrl("/logout")

                        .logoutSuccessUrl("/login?logout")

                        .invalidateHttpSession(true)

                        .clearAuthentication(true)

                        .deleteCookies("JSESSIONID")

                        .permitAll()

                )

                // Proteccion de la sesion

                .sessionManagement(session -> session

                        .sessionFixation(fixation ->
                                fixation.migrateSession())

                );

        return http.build();
    }
}
