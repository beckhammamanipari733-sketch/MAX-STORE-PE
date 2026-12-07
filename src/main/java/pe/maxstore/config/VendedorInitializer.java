
package pe.maxstore.config;

import pe.maxstore.model.Rol;
import pe.maxstore.model.Usuario;
import pe.maxstore.repository.RolRepository;
import pe.maxstore.repository.UsuarioRepository;
import pe.maxstore.service.UsuarioService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class VendedorInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final UsuarioService usuarioService;

    public VendedorInitializer(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            UsuarioService usuarioService) {

        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(String... args) {

        String username = "vendedor";

        String password = System.getenv("VENDEDOR_PASSWORD");

        if (password == null || password.isBlank()) {
            return;
        }

        if (usuarioRepository.existsByUsername(username)) {
            return;
        }

        Rol rol = rolRepository.findAll()
                .stream()
                .filter(r -> "VENDEDOR".equals(r.getNombre()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol VENDEDOR"
                ));

        Usuario vendedor = new Usuario();

        vendedor.setNombres("Vendedor");
        vendedor.setApellidos("General");
        vendedor.setUsername(username);

        usuarioService.registrar(
                vendedor,
                rol.getIdRol(),
                password
        );

        System.out.println(
                "MAX-STORE PE: Vendedor creado correctamente."
        );
    }
}
