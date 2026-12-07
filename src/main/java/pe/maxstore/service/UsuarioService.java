
package pe.maxstore.service;

import pe.maxstore.model.Usuario;
import pe.maxstore.model.Rol;
import pe.maxstore.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolService rolService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder(12);

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolService rolService) {

        this.usuarioRepository = usuarioRepository;
        this.rolService = rolService;
    }

    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }

    public List<Usuario> listarActivos() {
        return usuarioRepository.findByActivoTrue();
    }

    public Usuario buscarPorId(Integer idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"
                ));
    }

    public Usuario buscarPorUsername(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"
                ));
    }

    @Transactional
    public Usuario registrar(
            Usuario datos,
            Integer idRol,
            String password) {

        validarDatos(datos);
        validarPassword(password);

        String username = datos.getUsername().trim();
        String correo = limpiar(datos.getCorreo());

        if (usuarioRepository.existsByUsername(username)) {
            throw new IllegalArgumentException(
                    "El nombre de usuario ya existe"
            );
        }

        if (correo != null
                && usuarioRepository.existsByCorreo(correo)) {

            throw new IllegalArgumentException(
                    "El correo ya esta registrado"
            );
        }

        Rol rol = rolService.buscarPorId(idRol);

        Usuario usuario = new Usuario();

        usuario.setNombres(datos.getNombres().trim());
        usuario.setApellidos(datos.getApellidos().trim());
        usuario.setUsername(username);
        usuario.setCorreo(correo);
        usuario.setRol(rol);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setActivo(true);

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void cambiarPassword(
            Integer idUsuario,
            String nuevaPassword) {

        validarPassword(nuevaPassword);

        Usuario usuario = buscarPorId(idUsuario);

        usuario.setPassword(
                passwordEncoder.encode(nuevaPassword)
        );

        usuarioRepository.save(usuario);
    }

    @Transactional
    public void activar(Integer idUsuario) {

        Usuario usuario = buscarPorId(idUsuario);

        usuario.setActivo(true);

        usuarioRepository.save(usuario);
    }

    @Transactional
    public void desactivar(Integer idUsuario) {

        Usuario usuario = buscarPorId(idUsuario);

        if ("ADMINISTRADOR".equals(
                usuario.getRol().getNombre())) {

            throw new IllegalArgumentException(
                    "No se permite desactivar administradores por ahora"
            );
        }

        usuario.setActivo(false);

        usuarioRepository.save(usuario);
    }

    private void validarDatos(Usuario usuario) {

        if (usuario == null) {
            throw new IllegalArgumentException(
                    "Datos del usuario obligatorios"
            );
        }

        validarTexto(usuario.getNombres(), 100, "Nombres");
        validarTexto(usuario.getApellidos(), 100, "Apellidos");
        validarTexto(usuario.getUsername(), 50, "Username");

        String correo = limpiar(usuario.getCorreo());

        if (correo != null
                && (correo.length() > 150
                || !correo.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {

            throw new IllegalArgumentException(
                    "Correo electronico no valido"
            );
        }
    }

    private void validarPassword(String password) {

        if (password == null
                || password.length() < 12
                || password.getBytes(
                StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "La clave debe tener al menos 12 caracteres "
                            + "y un maximo de 72 bytes"
            );
        }
    }

    private void validarTexto(
            String valor,
            int maximo,
            String campo) {

        if (valor == null
                || valor.isBlank()
                || valor.trim().length() > maximo) {

            throw new IllegalArgumentException(
                    campo + " no valido"
            );
        }
    }

    private String limpiar(String valor) {

        return valor == null || valor.isBlank()
                ? null
                : valor.trim();
    }
}
