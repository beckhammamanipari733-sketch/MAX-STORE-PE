
package pe.maxstore.service;

import pe.maxstore.model.Auditoria;
import pe.maxstore.model.Usuario;
import pe.maxstore.repository.AuditoriaRepository;
import pe.maxstore.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public AuditoriaService(
            AuditoriaRepository auditoriaRepository,
            UsuarioRepository usuarioRepository) {

        this.auditoriaRepository = auditoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Auditoria registrar(
            Integer idUsuario,
            String accion,
            String modulo,
            Integer idRegistro,
            String descripcion) {

        Usuario usuario = idUsuario == null ? null : usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"
                ));

        validarTexto(accion, 50);
        validarTexto(modulo, 50);
        validarTexto(descripcion, 500);

        Auditoria auditoria = new Auditoria();

        auditoria.setUsuario(usuario);
        auditoria.setAccion(accion.trim());
        auditoria.setModulo(modulo.trim());
        auditoria.setIdRegistro(idRegistro);
        auditoria.setDescripcion(descripcion.trim());

        return auditoriaRepository.save(auditoria);
    }

    public List<Auditoria> listarTodas() {
        return auditoriaRepository.findAll();
    }

    public List<Auditoria> listarPorUsuario(Integer idUsuario) {
        return auditoriaRepository.findByUsuario_IdUsuario(idUsuario);
    }

    public List<Auditoria> listarPorModulo(String modulo) {
        return auditoriaRepository.findByModulo(modulo);
    }

    public List<Auditoria> listarPorAccion(String accion) {
        return auditoriaRepository.findByAccion(accion);
    }

    public List<Auditoria> listarPorFechas(
            LocalDateTime inicio,
            LocalDateTime fin) {

        if (inicio == null || fin == null || inicio.isAfter(fin)) {
            throw new IllegalArgumentException(
                    "Rango de fechas no valido"
            );
        }

        return auditoriaRepository.findByFechaEventoBetween(inicio, fin);
    }

    private void validarTexto(String texto, int maximo) {

        if (texto == null
                || texto.isBlank()
                || texto.trim().length() > maximo) {

            throw new IllegalArgumentException(
                    "Datos de auditoria no validos"
            );
        }
    }
}
