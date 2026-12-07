
package pe.maxstore.service;

import pe.maxstore.model.Categoria;
import pe.maxstore.repository.CategoriaRepository;
import pe.maxstore.repository.ProductoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(
            CategoriaRepository categoriaRepository,
            ProductoRepository productoRepository) {

        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    public List<Categoria> listarTodas() {

        return categoriaRepository.findAll();
    }

    public List<Categoria> listarActivas() {

        return categoriaRepository.findByActivoTrue();
    }

    public Categoria buscarPorId(Integer idCategoria) {

        return categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Categoría no encontrada"
                ));
    }

    @Transactional
    public Categoria registrar(
            String nombre,
            String descripcion) {

        nombre = validarNombre(nombre);
        descripcion = validarDescripcion(descripcion);

        if (categoriaRepository.existsByNombre(nombre)) {

            throw new IllegalArgumentException(
                    "Ya existe una categoría con ese nombre"
            );
        }

        Categoria categoria = new Categoria();

        categoria.setNombre(nombre);
        categoria.setDescripcion(descripcion);
        categoria.setActivo(true);

        return categoriaRepository.save(categoria);
    }

    @Transactional
    public Categoria actualizar(
            Integer idCategoria,
            String nombre,
            String descripcion) {

        Categoria categoria = buscarPorId(idCategoria);

        String nombreValidado =
                validarNombre(nombre);

        String descripcionValidada =
                validarDescripcion(descripcion);

        categoriaRepository
                .findByNombre(nombreValidado)
                .ifPresent(existente -> {

                    if (!existente.getIdCategoria()
                            .equals(idCategoria)) {

                        throw new IllegalArgumentException(
                                "Ya existe una categoría con ese nombre"
                        );
                    }
                });

        categoria.setNombre(nombreValidado);
        categoria.setDescripcion(descripcionValidada);

        return categoriaRepository.save(categoria);
    }

    @Transactional
    public void desactivar(Integer idCategoria) {

        Categoria categoria =
                buscarPorId(idCategoria);

        boolean tieneProductosActivos =
                productoRepository
                        .existsByCategoria_IdCategoriaAndActivoTrue(
                                idCategoria
                        );

        if (tieneProductosActivos) {

            throw new IllegalArgumentException(
                    "No se puede desactivar la categoría "
                            + "porque tiene productos activos asociados. "
                            + "Desactiva o cambia de categoría "
                            + "esos productos primero."
            );
        }

        categoria.setActivo(false);

        categoriaRepository.save(categoria);
    }

    @Transactional
    public void activar(Integer idCategoria) {

        Categoria categoria =
                buscarPorId(idCategoria);

        categoria.setActivo(true);

        categoriaRepository.save(categoria);
    }

    private String validarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre de la categoría es obligatorio"
            );
        }

        nombre = nombre.trim();

        if (nombre.length() > 100) {

            throw new IllegalArgumentException(
                    "El nombre no puede superar los 100 caracteres"
            );
        }

        return nombre;
    }

    private String validarDescripcion(String descripcion) {

        if (descripcion == null || descripcion.isBlank()) {
            return null;
        }

        descripcion = descripcion.trim();

        if (descripcion.length() > 255) {

            throw new IllegalArgumentException(
                    "La descripción no puede superar los 255 caracteres"
            );
        }

        return descripcion;
    }
}
