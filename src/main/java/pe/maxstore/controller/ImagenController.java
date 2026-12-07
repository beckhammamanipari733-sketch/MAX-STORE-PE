
package pe.maxstore.controller;

import pe.maxstore.service.ImagenService;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/imagenes/productos")
public class ImagenController {

    private final ImagenService imagenService;

    public ImagenController(
            ImagenService imagenService) {

        this.imagenService = imagenService;
    }

    /* =====================================
       MOSTRAR IMAGEN DE PRODUCTO
       ===================================== */

    @GetMapping("/{nombreArchivo:.+}")
    public ResponseEntity<Resource> mostrarImagen(
            @PathVariable("nombreArchivo")
            String nombreArchivo) {

        try {

            Resource imagen =
                    imagenService.cargar(nombreArchivo);

            MediaType tipoContenido =
                    nombreArchivo.endsWith(".png")
                            ? MediaType.IMAGE_PNG
                            : MediaType.IMAGE_JPEG;

            return ResponseEntity.ok()
                    .contentType(tipoContenido)
                    .cacheControl(
                            CacheControl.maxAge(
                                    1,
                                    TimeUnit.DAYS
                            ).cachePrivate()
                    )
                    .header(
                            "X-Content-Type-Options",
                            "nosniff"
                    )
                    .body(imagen);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.notFound().build();
        }
    }
}
