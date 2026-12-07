
package pe.maxstore.config;

import pe.maxstore.model.Rol;
import pe.maxstore.model.Usuario;

import pe.maxstore.repository.RolRepository;
import pe.maxstore.repository.UsuarioRepository;

import pe.maxstore.service.UsuarioService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final UsuarioService usuarioService;

    public AdminInitializer(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            UsuarioService usuarioService) {

        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(String... args) {

        String username = "admin";

        String password = System.getenv("ADMIN_PASSWORD");

        if (password == null || password.isBlank()) {
            return;
        }

        if (usuarioRepository.existsByUsername(username)) {
            return;
        }

        Rol rol = rolRepository.findAll()
                .stream()
                .filter(r -> "ADMINISTRADOR".equals(r.getNombre()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol ADMINISTRADOR"
                ));

        Usuario administrador = new Usuario();

        administrador.setNombres("Administrador");
        administrador.setApellidos("General");
        administrador.setUsername(username);

        usuarioService.registrar(
                administrador,
                rol.getIdRol(),
                password
        );

        System.out.println(
                "MAX-STORE PE: Administrador creado correctamente."
        );
    }
}
