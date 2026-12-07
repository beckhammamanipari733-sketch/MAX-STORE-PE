
package pe.maxstore.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class AlmacenamientoConfig {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AlmacenamientoConfig.class
            );

    @Value("${maxstore.almacenamiento.productos}")
    private String directorioProductos;

    @Bean("directorioImagenesProductos")
    public Path directorioImagenesProductos() {

        try {

            Path directorio = Paths.get(directorioProductos)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(directorio);

            if (!Files.isDirectory(directorio)) {

                throw new IllegalStateException(
                        "La ruta de almacenamiento no es un directorio."
                );
            }

            if (!Files.isWritable(directorio)) {

                throw new IllegalStateException(
                        "El directorio de almacenamiento no permite escritura."
                );
            }

            Path rutaReal = directorio.toRealPath();

            logger.info(
                    "MAX-STORE PE: Almacenamiento de imagenes: {}",
                    rutaReal
            );

            return rutaReal;

        } catch (IOException e) {

            throw new IllegalStateException(
                    "No se pudo inicializar el almacenamiento de imagenes.",
                    e
            );
        }
    }
}
