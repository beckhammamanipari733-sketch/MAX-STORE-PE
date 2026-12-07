
package pe.maxstore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import javax.imageio.ImageWriteParam;
import javax.imageio.IIOImage;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import java.io.IOException;
import java.io.InputStream;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.LinkOption;

import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ImagenService {

    private static final Logger logger =
            LoggerFactory.getLogger(ImagenService.class);

    private static final long TAMANIO_MAXIMO =
            5L * 1024 * 1024;

    private static final int DIMENSION_MAXIMA = 6000;

    private static final long PIXELES_MAXIMOS =
            20_000_000L;

    private static final int RESOLUCION_SALIDA = 1600;

    private static final Pattern NOMBRE_VALIDO =
            Pattern.compile(
                    "^[a-f0-9]{8}-[a-f0-9]{4}-"
                            + "[a-f0-9]{4}-[a-f0-9]{4}-"
                            + "[a-f0-9]{12}\\.(jpg|png)$"
            );

    private final Path directorioProductos;

    public ImagenService(
            @Qualifier("directorioImagenesProductos")
            Path directorioProductos) {

        this.directorioProductos = directorioProductos;
    }

    /* =====================================
       GUARDAR IMAGEN
       ===================================== */

    public String guardar(MultipartFile archivo) {

        validarArchivo(archivo);

        BufferedImage original = null;
        BufferedImage optimizada = null;

        Path destino = null;

        boolean guardadoCorrectamente = false;

        try (
                InputStream entrada =
                        archivo.getInputStream();

                ImageInputStream imagenEntrada =
                        ImageIO.createImageInputStream(entrada)
        ) {

            if (imagenEntrada == null) {

                throw new IllegalArgumentException(
                        "No se pudo interpretar la imagen."
                );
            }

            Iterator<ImageReader> lectores =
                    ImageIO.getImageReaders(imagenEntrada);

            if (!lectores.hasNext()) {

                throw new IllegalArgumentException(
                        "El archivo no contiene una imagen valida."
                );
            }

            ImageReader lector = lectores.next();

            String formato;

            try {

                lector.setInput(
                        imagenEntrada,
                        true,
                        true
                );

                formato = lector.getFormatName()
                        .toLowerCase(Locale.ROOT);

                validarFormato(formato);

                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);

                validarDimensiones(ancho, alto);

                original = lector.read(0);

                if (original == null) {

                    throw new IllegalArgumentException(
                            "La imagen no se pudo decodificar."
                    );
                }

            } finally {

                lector.dispose();
            }

            boolean esPng = formato.equals("png");

            optimizada = redimensionar(
                    original,
                    esPng
            );

            String extension = esPng ? ".png" : ".jpg";

            String nombreArchivo =
                    UUID.randomUUID() + extension;

            destino = resolverRuta(nombreArchivo);

            Files.createFile(destino);

            if (esPng) {

                boolean resultado = ImageIO.write(
                        optimizada,
                        "png",
                        destino.toFile()
                );

                if (!resultado) {

                    throw new IOException(
                            "No se pudo codificar la imagen PNG."
                    );
                }

            } else {

                guardarJpeg(optimizada, destino);
            }

            if (Files.size(destino) > TAMANIO_MAXIMO) {

                throw new IllegalArgumentException(
                        "La imagen procesada supera el limite de 5 MB."
                );
            }

            guardadoCorrectamente = true;

            return nombreArchivo;

        } catch (IOException e) {

            logger.error(
                    "Error al procesar una imagen de producto.",
                    e
            );

            throw new IllegalArgumentException(
                    "No se pudo procesar o almacenar la imagen."
            );

        } finally {

            if (original != null) {
                original.flush();
            }

            if (optimizada != null) {
                optimizada.flush();
            }

            if (!guardadoCorrectamente && destino != null) {

                try {

                    Files.deleteIfExists(destino);

                } catch (IOException e) {

                    logger.warn(
                            "No se pudo limpiar una imagen incompleta.",
                            e
                    );
                }
            }
        }
    }

    /* =====================================
       VALIDAR ARCHIVO
       ===================================== */

    private void validarArchivo(MultipartFile archivo) {

        if (archivo == null || archivo.isEmpty()) {

            throw new IllegalArgumentException(
                    "Selecciona una imagen valida."
            );
        }

        if (archivo.getSize() > TAMANIO_MAXIMO) {

            throw new IllegalArgumentException(
                    "La imagen no puede superar los 5 MB."
            );
        }

        String nombre = archivo.getOriginalFilename();

        if (nombre == null) {

            throw new IllegalArgumentException(
                    "El archivo no tiene un nombre valido."
            );
        }

        nombre = nombre.toLowerCase(Locale.ROOT);

        if (!nombre.endsWith(".jpg")
                && !nombre.endsWith(".jpeg")
                && !nombre.endsWith(".png")) {

            throw new IllegalArgumentException(
                    "Solo se permiten imagenes JPG, JPEG y PNG."
            );
        }
    }

    /* =====================================
       VALIDAR FORMATO REAL
       ===================================== */

    private void validarFormato(String formato) {

        if (!formato.equals("jpeg")
                && !formato.equals("jpg")
                && !formato.equals("png")) {

            throw new IllegalArgumentException(
                    "El contenido real del archivo no corresponde "
                            + "a una imagen JPG o PNG."
            );
        }
    }

    /* =====================================
       VALIDAR DIMENSIONES
       ===================================== */

    private void validarDimensiones(
            int ancho,
            int alto) {

        if (ancho <= 0 || alto <= 0) {

            throw new IllegalArgumentException(
                    "Las dimensiones de la imagen no son validas."
            );
        }

        if (ancho > DIMENSION_MAXIMA
                || alto > DIMENSION_MAXIMA
                || (long) ancho * alto > PIXELES_MAXIMOS) {

            throw new IllegalArgumentException(
                    "La imagen supera las dimensiones permitidas."
            );
        }
    }

    /* =====================================
       OPTIMIZAR RESOLUCION
       ===================================== */

    private BufferedImage redimensionar(
            BufferedImage original,
            boolean conservarTransparencia) {

        int anchoOriginal = original.getWidth();
        int altoOriginal = original.getHeight();

        double escala = Math.min(
                1.0,
                (double) RESOLUCION_SALIDA
                        / Math.max(
                        anchoOriginal,
                        altoOriginal
                )
        );

        int nuevoAncho = Math.max(
                1,
                (int) Math.round(anchoOriginal * escala)
        );

        int nuevoAlto = Math.max(
                1,
                (int) Math.round(altoOriginal * escala)
        );

        int tipo = conservarTransparencia
                ? BufferedImage.TYPE_INT_ARGB
                : BufferedImage.TYPE_INT_RGB;

        BufferedImage resultado = new BufferedImage(
                nuevoAncho,
                nuevoAlto,
                tipo
        );

        Graphics2D graficos = resultado.createGraphics();

        try {

            graficos.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );

            graficos.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY
            );

            graficos.drawImage(
                    original,
                    0,
                    0,
                    nuevoAncho,
                    nuevoAlto,
                    null
            );

        } finally {

            graficos.dispose();
        }

        return resultado;
    }

    /* =====================================
       COMPRESION JPEG
       ===================================== */

    private void guardarJpeg(
            BufferedImage imagen,
            Path destino) throws IOException {

        Iterator<ImageWriter> escritores =
                ImageIO.getImageWritersByFormatName("jpeg");

        if (!escritores.hasNext()) {

            throw new IOException(
                    "No existe un codificador JPEG disponible."
            );
        }

        ImageWriter escritor = escritores.next();

        try (
                ImageOutputStream salida =
                        ImageIO.createImageOutputStream(
                                destino.toFile()
                        )
        ) {

            if (salida == null) {

                throw new IOException(
                        "No se pudo crear el archivo de salida."
                );
            }

            escritor.setOutput(salida);

            ImageWriteParam parametros =
                    escritor.getDefaultWriteParam();

            if (parametros.canWriteCompressed()) {

                parametros.setCompressionMode(
                        ImageWriteParam.MODE_EXPLICIT
                );

                parametros.setCompressionQuality(0.85f);
            }

            escritor.write(
                    null,
                    new IIOImage(imagen, null, null),
                    parametros
            );

        } finally {

            escritor.dispose();
        }
    }

    /* =====================================
       CARGAR IMAGEN
       ===================================== */

    public Resource cargar(String nombreArchivo) {

        Path ruta = resolverRuta(nombreArchivo);

        try {

            if (!Files.isRegularFile(
                    ruta,
                    LinkOption.NOFOLLOW_LINKS)
                    || !Files.isReadable(ruta)) {

                throw new IllegalArgumentException(
                        "La imagen no existe."
                );
            }

            return new UrlResource(ruta.toUri());

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "No se pudo cargar la imagen."
            );
        }
    }

    /* =====================================
       ELIMINAR IMAGEN
       ===================================== */

    public void eliminar(String nombreArchivo) {

        if (nombreArchivo == null
                || nombreArchivo.isBlank()) {

            return;
        }

        Path ruta = resolverRuta(nombreArchivo);

        try {

            Files.deleteIfExists(ruta);

        } catch (IOException e) {

            logger.warn(
                    "No se pudo eliminar la imagen {}",
                    nombreArchivo,
                    e
            );
        }
    }

    /* =====================================
       VALIDAR RUTA
       ===================================== */

    private Path resolverRuta(String nombreArchivo) {

        if (nombreArchivo == null
                || !NOMBRE_VALIDO.matcher(
                nombreArchivo
        ).matches()) {

            throw new IllegalArgumentException(
                    "Nombre de imagen no valido."
            );
        }

        Path ruta = directorioProductos
                .resolve(nombreArchivo)
                .normalize();

        if (!directorioProductos.equals(ruta.getParent())) {

            throw new IllegalArgumentException(
                    "Ruta de almacenamiento no permitida."
            );
        }

        return ruta;
    }
}
