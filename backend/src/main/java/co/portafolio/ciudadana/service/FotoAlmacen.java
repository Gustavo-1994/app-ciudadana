package co.portafolio.ciudadana.service;

import co.portafolio.ciudadana.config.AppProperties;
import co.portafolio.ciudadana.exception.NoEncontradoException;
import co.portafolio.ciudadana.exception.ReglaNegocioException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class FotoAlmacen {

    public record Guardada(String nombreArchivo, String tipoContenido, long bytes) {
    }

    private final Path directorio;

    public FotoAlmacen(AppProperties props) {
        this.directorio = Path.of(props.fotos().directorio()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el directorio de fotos " + directorio, e);
        }
    }

    public Guardada guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("FOTO_REQUERIDA", "El reporte necesita una foto");
        }
        try {
            byte[] contenido = archivo.getBytes();
            String tipo = tipoPorFirma(contenido)
                    .orElseThrow(() -> new ReglaNegocioException("FOTO_INVALIDA", "La foto debe ser JPEG, PNG o WebP"));
            String nombre = UUID.randomUUID() + extension(tipo);
            Files.write(directorio.resolve(nombre), contenido);
            return new Guardada(nombre, tipo, contenido.length);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto", e);
        }
    }

    public Path ruta(String nombreArchivo) {
        Path ruta = directorio.resolve(nombreArchivo).normalize();
        if (!ruta.startsWith(directorio) || !Files.exists(ruta)) {
            throw new NoEncontradoException("Foto no encontrada");
        }
        return ruta;
    }

    public void eliminar(String nombreArchivo) {
        try {
            Files.deleteIfExists(directorio.resolve(nombreArchivo).normalize());
        } catch (IOException ignorada) {
        }
    }

    public static Optional<String> tipoPorFirma(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of("image/jpeg");
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return Optional.of("image/png");
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of("image/webp");
        }
        return Optional.empty();
    }

    private static String extension(String tipo) {
        return switch (tipo) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }
}
