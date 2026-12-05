package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.dto.auth.DniOcrResponse;
import com.entrepanuelo.dance.exception.BusinessException;
import com.entrepanuelo.dance.service.DniOcrService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class DniOcrServiceImpl implements DniOcrService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELS = 20_000_000L;
    private static final Pattern FECHA_PATTERN = Pattern.compile(
            "(?<!\\d)(\\d{1,2})(?:\\s*[/.-]\\s*|\\s+)(\\d{1,2})(?:\\s*[/.-]\\s*|\\s+)(\\d{4})(?!\\d)");
    private static final Pattern ANIO_PATTERN = Pattern.compile("(?<!\\d)(\\d{4})(?!\\d)");
    private static final Pattern DNI_ETIQUETA_PATTERN = Pattern.compile("(?i)\\bDNI\\b");
    private static final Pattern DNI_NUMERO_PATTERN = Pattern.compile(
            "(?i)\\bDNI\\b[^\\d\\r\\n]{0,20}((?:\\d[\\s-]*){8})(?:\\d)?");
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");

    private final String comandoTesseract;

    public DniOcrServiceImpl(
            @Value("${app.ocr.tesseract-command:tesseract}") String comandoTesseract) {
        this.comandoTesseract = comandoTesseract;
    }

    @Override
    public DniOcrResponse analizarDni(MultipartFile imagen) {
        if (imagen == null || imagen.isEmpty()) {
            throw new BusinessException("Selecciona una foto del DNI para continuar.");
        }
        if (imagen.getSize() > MAX_BYTES) {
            throw new BusinessException("La imagen del DNI no puede superar los 5 MB.");
        }

        log.info("DNI OCR iniciado (imageBytes={})", imagen.getSize());
        byte[] contenido;
        try {
            contenido = imagen.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("No se pudo leer la imagen. Inténtalo nuevamente.");
        }

        validarImagen(contenido);
        long inicioOcr = System.nanoTime();
        String texto = ejecutarOcr(contenido);
        log.info("DNI OCR finalizado (elapsedMs={}, outputCharacters={})",
                (System.nanoTime() - inicioOcr) / 1_000_000,
                texto.length());
        String numeroDetectado = extraerNumeroDni(texto);
        int anioNacimiento = extraerAnioNacimiento(texto);
        log.info("DNI OCR campos reconocidos (numeroDigits={}, birthYearDetected=true)",
                numeroDetectado.length());
        return new DniOcrResponse(numeroDetectado, anioNacimiento);
    }

    private void validarImagen(byte[] contenido) {
        try (ImageInputStream entrada = new MemoryCacheImageInputStream(
                new ByteArrayInputStream(contenido))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new BusinessException("Usa una imagen JPG o PNG válida.");
            }

            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada);
                String formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals("jpeg") && !formato.equals("jpg") && !formato.equals("png")) {
                    throw new BusinessException("Usa una imagen JPG o PNG.");
                }

                long pixeles = (long) lector.getWidth(0) * lector.getHeight(0);
                if (pixeles > MAX_PIXELS) {
                    throw new BusinessException("La resolución de la imagen es demasiado alta.");
                }
            } finally {
                lector.dispose();
            }
        } catch (IOException ex) {
            throw new BusinessException("La imagen no se pudo leer. Toma otra foto en JPG o PNG.");
        }
    }

    private String ejecutarOcr(byte[] contenido) {
        Process proceso;
        try {
            proceso = new ProcessBuilder(
                    comandoTesseract, "stdin", "stdout", "-l", "spa", "--psm", "6")
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException ex) {
            log.error("No se pudo iniciar el proceso Tesseract", ex);
            throw new BusinessException(
                    "El servicio de lectura del DNI no está disponible. Inténtalo más tarde.");
        }

        ExecutorService lectorSalida = Executors.newSingleThreadExecutor();
        try {
            Future<String> salida = lectorSalida.submit(() -> {
                try (InputStream stream = proceso.getInputStream()) {
                    return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                }
            });

            try (OutputStream entrada = proceso.getOutputStream()) {
                entrada.write(contenido);
            }

            if (!proceso.waitFor(20, TimeUnit.SECONDS)) {
                proceso.destroyForcibly();
                log.warn("DNI OCR agotó el límite de tiempo (timeoutSeconds=20)");
                throw new BusinessException(
                        "El OCR superó el límite de tiempo. Inténtalo nuevamente; si persiste, el servicio de lectura está demorando.");
            }

            String texto = salida.get(2, TimeUnit.SECONDS);
            if (proceso.exitValue() != 0) {
                log.warn("Tesseract terminó con error (exitCode={})", proceso.exitValue());
                throw new BusinessException(
                        "No se pudo procesar la imagen. Toma otra foto del DNI e inténtalo nuevamente.");
            }
            return texto;
        } catch (IOException ex) {
            proceso.destroyForcibly();
            throw new BusinessException("No se pudo procesar la imagen. Inténtalo nuevamente.");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
            throw new BusinessException("La lectura se interrumpió. Inténtalo nuevamente.");
        } catch (ExecutionException | TimeoutException ex) {
            proceso.destroyForcibly();
            throw new BusinessException("No se pudo completar la lectura. Inténtalo nuevamente.");
        } finally {
            lectorSalida.shutdownNow();
        }
    }

    private String extraerNumeroDni(String texto) {
        String[] lineas = texto.split("\\R");
        boolean etiquetaEncontrada = false;
        int digitosCercanos = 0;
        for (int indice = 0; indice < lineas.length; indice++) {
            Matcher etiqueta = DNI_ETIQUETA_PATTERN.matcher(lineas[indice]);
            if (!etiqueta.find()) {
                continue;
            }
            etiquetaEncontrada = true;

            String contexto = lineas[indice]
                    + (indice + 1 < lineas.length ? " " + lineas[indice + 1] : "");
            Matcher matcher = DNI_NUMERO_PATTERN.matcher(contexto);
            if (matcher.find()) {
                String numero = matcher.group(1).replaceAll("\\D", "");
                if (numero.length() >= 8) {
                    return numero.substring(0, 8);
                }
            }

            String textoCercano = contexto.substring(etiqueta.start());
            digitosCercanos = Math.max(
                    digitosCercanos,
                    textoCercano.replaceAll("\\D", "").length());
        }

        log.warn("DNI OCR no encontró número válido (labelFound={}, nearbyDigitCount={})",
                etiquetaEncontrada,
                digitosCercanos);
        throw new BusinessException(
                "No pudimos leer los 8 dígitos junto a la palabra DNI. Toma otra foto frontal.");
    }

    private int extraerAnioNacimiento(String texto) {
        String[] lineas = texto.split("\\R");
        int anioActual = LocalDate.now(ZONA_PERU).getYear();

        for (int indice = 0; indice < lineas.length; indice++) {
            if (!normalizar(lineas[indice]).contains("nacim")) {
                continue;
            }

            String contexto = lineas[indice]
                    + (indice + 1 < lineas.length ? " " + lineas[indice + 1] : "");
            Matcher matcher = FECHA_PATTERN.matcher(contexto);
            while (matcher.find()) {
                try {
                    int dia = Integer.parseInt(matcher.group(1));
                    int mes = Integer.parseInt(matcher.group(2));
                    int anio = Integer.parseInt(matcher.group(3));
                    LocalDate.of(anio, mes, dia);
                    if (anio >= 1900 && anio <= anioActual) {
                        return anio;
                    }
                } catch (DateTimeException | NumberFormatException ignored) {
                    // Ignora fechas mal reconocidas por el OCR y continúa buscando.
                }
            }

            Matcher anioMatcher = ANIO_PATTERN.matcher(contexto);
            while (anioMatcher.find()) {
                int anio = Integer.parseInt(anioMatcher.group(1));
                if (anio >= 1900 && anio <= anioActual) {
                    return anio;
                }
            }
        }

        throw new BusinessException(
                "No pudimos leer la fecha de nacimiento. Toma una foto más nítida y vuelve a intentar.");
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }
}
