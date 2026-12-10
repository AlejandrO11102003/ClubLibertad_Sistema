package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.dto.auth.DniOcrResponse;
import com.entrepanuelo.dance.exception.BusinessException;
import com.entrepanuelo.dance.service.DniOcrService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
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
    private static final long OCR_TIMEOUT_SECONDS = 8;
    private static final Pattern MRZ_DNI_PATTERN = Pattern.compile("(?i)PER(\\d{8})");
    private static final Pattern MRZ_BIRTH_DATE_PATTERN = Pattern.compile(
            "(?<!\\d)(\\d{6})\\d[MF]");
    private static final String MRZ_CHARACTERS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ<";
    private static final String DIGIT_CHARACTERS = "0123456789";
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");

    private final String comandoTesseract;

    public DniOcrServiceImpl(
            @Value("${app.ocr.tesseract-command:tesseract}") String comandoTesseract) {
        this.comandoTesseract = comandoTesseract;
    }

    @Override
    public DniOcrResponse analizarDni(MultipartFile imagen) {
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        long inicioSolicitud = System.nanoTime();
        long imageBytes = imagen == null ? 0 : imagen.getSize();
        log.info("DNI_OCR id={} stage=UPLOAD event=RECEIVED filePresent={} imageBytes={}",
                requestId, imagen != null && !imagen.isEmpty(), imageBytes);

        try {
            if (imagen == null || imagen.isEmpty()) {
                log.warn("DNI_OCR id={} stage=UPLOAD event=REJECTED reason=empty_file", requestId);
                throw new BusinessException("Selecciona una foto del DNI para continuar.");
            }
            if (imageBytes > MAX_BYTES) {
                log.warn("DNI_OCR id={} stage=UPLOAD event=REJECTED reason=file_too_large imageBytes={}",
                        requestId, imageBytes);
                throw new BusinessException("La imagen del DNI no puede superar los 5 MB.");
            }

            byte[] contenido;
            try {
                contenido = imagen.getBytes();
            } catch (IOException ex) {
                log.error("DNI_OCR id={} stage=UPLOAD event=READ_FAILED", requestId, ex);
                throw new BusinessException("No se pudo leer la imagen. Inténtalo nuevamente.");
            }
            log.info("DNI_OCR id={} stage=UPLOAD event=READ_COMPLETE imageBytes={}",
                    requestId, contenido.length);

            validarImagen(contenido, requestId);
            BufferedImage imagenProcesada = leerImagen(contenido, requestId);
            String numeroRojo = extraerNumeroDniRojo(imagenProcesada, requestId);
            log.info("DNI_OCR id={} stage=RED_NUMBER event=RESULT found={}",
                    requestId, numeroRojo != null);

            BufferedImage recorteMrz = recortarMrz(imagenProcesada, requestId);
            String textoMrz = ejecutarOcr(
                    codificarPng(recorteMrz, requestId, "MRZ_OCR"),
                    6,
                    MRZ_CHARACTERS,
                    OCR_TIMEOUT_SECONDS,
                    requestId,
                    "MRZ_OCR");
            String numeroMrz = extraerNumeroDniMrz(textoMrz, requestId);
            log.info("DNI_OCR id={} stage=MRZ_NUMBER event=RESULT found={}",
                    requestId, numeroMrz != null);
            String numeroDetectado = numeroRojo != null ? numeroRojo : numeroMrz;

            if (numeroDetectado == null) {
                log.warn("DNI_OCR id={} stage=NUMBER_MATCH event=FAILED reason=not_found", requestId);
                throw new BusinessException(
                        "No pudimos leer el número del DNI. Toma una foto frontal, horizontal y completa.");
            }
            if (numeroRojo != null && numeroMrz != null && !numeroRojo.equals(numeroMrz)) {
                log.warn("DNI_OCR id={} stage=NUMBER_MATCH event=FAILED reason=values_disagree",
                        requestId);
                throw new BusinessException(
                        "La lectura del número no fue consistente. Toma otra foto frontal del DNI.");
            }
            log.info("DNI_OCR id={} stage=NUMBER_MATCH event=SUCCESS source={}",
                    requestId, numeroRojo != null ? "red_print" : "mrz");

            int anioNacimiento = extraerAnioNacimientoMrz(textoMrz, requestId);
            log.info("DNI_OCR id={} stage=RESPONSE event=SUCCESS numberDigits={} birthYearFound=true elapsedMs={}",
                    requestId,
                    numeroDetectado.length(),
                    (System.nanoTime() - inicioSolicitud) / 1_000_000);
            return new DniOcrResponse(numeroDetectado, anioNacimiento);
        } catch (BusinessException ex) {
            log.warn("DNI_OCR id={} stage=REQUEST event=FAILED elapsedMs={}",
                    requestId, (System.nanoTime() - inicioSolicitud) / 1_000_000);
            throw ex;
        }
    }

    private BufferedImage leerImagen(byte[] contenido, String requestId) {
        try {
            BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(contenido));
            if (imagen == null) {
                log.warn("DNI_OCR id={} stage=IMAGE_DECODE event=FAILED reason=unsupported_image",
                        requestId);
                throw new BusinessException("La imagen no se pudo decodificar. Toma otra foto.");
            }
            log.info("DNI_OCR id={} stage=IMAGE_DECODE event=SUCCESS width={} height={}",
                    requestId, imagen.getWidth(), imagen.getHeight());
            return imagen;
        } catch (IOException ex) {
            log.error("DNI_OCR id={} stage=IMAGE_DECODE event=FAILED", requestId, ex);
            throw new BusinessException("La imagen no se pudo leer. Inténtalo nuevamente.");
        }
    }

    private void validarImagen(byte[] contenido, String requestId) {
        log.info("DNI_OCR id={} stage=IMAGE_VALIDATION event=START", requestId);
        try (ImageInputStream entrada = new MemoryCacheImageInputStream(
                new ByteArrayInputStream(contenido))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                log.warn("DNI_OCR id={} stage=IMAGE_VALIDATION event=FAILED reason=no_image_reader",
                        requestId);
                throw new BusinessException("Usa una imagen JPG o PNG válida.");
            }

            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada);
                String formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals("jpeg") && !formato.equals("jpg") && !formato.equals("png")) {
                    log.warn("DNI_OCR id={} stage=IMAGE_VALIDATION event=FAILED reason=unsupported_format format={}",
                            requestId, formato);
                    throw new BusinessException("Usa una imagen JPG o PNG.");
                }

                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                long pixeles = (long) ancho * alto;
                if (pixeles > MAX_PIXELS) {
                    log.warn("DNI_OCR id={} stage=IMAGE_VALIDATION event=FAILED reason=too_many_pixels width={} height={} pixels={}",
                            requestId, ancho, alto, pixeles);
                    throw new BusinessException("La resolución de la imagen es demasiado alta.");
                }
                log.info("DNI_OCR id={} stage=IMAGE_VALIDATION event=SUCCESS format={} width={} height={} pixels={}",
                        requestId, formato, ancho, alto, pixeles);
            } finally {
                lector.dispose();
            }
        } catch (IOException ex) {
            log.error("DNI_OCR id={} stage=IMAGE_VALIDATION event=FAILED reason=read_error",
                    requestId, ex);
            throw new BusinessException("La imagen no se pudo leer. Toma otra foto en JPG o PNG.");
        }
    }

    private String ejecutarOcr(
            byte[] contenido,
            int segmentacion,
            String caracteresPermitidos,
            long timeoutSeconds,
            String requestId,
            String stage) {
        long inicioOcr = System.nanoTime();
        log.info("DNI_OCR id={} stage={} event=START inputBytes={} psm={} timeoutSeconds={}",
                requestId, stage, contenido.length, segmentacion, timeoutSeconds);
        List<String> comando = new ArrayList<>(List.of(
                comandoTesseract, "stdin", "stdout", "-l", "eng",
                "--oem", "1",
                "--psm", Integer.toString(segmentacion),
                "-c", "tessedit_char_whitelist=" + caracteresPermitidos));

        Process proceso;
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(comando)
                    .redirectError(ProcessBuilder.Redirect.DISCARD);
            processBuilder.environment().put("OMP_THREAD_LIMIT", "1");
            proceso = processBuilder.start();
        } catch (IOException ex) {
            log.error("DNI_OCR id={} stage={} event=PROCESS_START_FAILED", requestId, stage, ex);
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

            if (!proceso.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                proceso.destroyForcibly();
                proceso.waitFor(1, TimeUnit.SECONDS);
                log.warn("DNI_OCR id={} stage={} event=TIMEOUT elapsedMs={} timeoutSeconds={}",
                        requestId, stage, (System.nanoTime() - inicioOcr) / 1_000_000,
                        timeoutSeconds);
                throw new BusinessException(
                        "El OCR tardó demasiado. Toma una foto frontal y vuelve a intentar.");
            }

            String texto = salida.get(2, TimeUnit.SECONDS);
            if (proceso.exitValue() != 0) {
                log.warn("DNI_OCR id={} stage={} event=PROCESS_FAILED exitCode={} elapsedMs={} outputCharacters={}",
                        requestId, stage, proceso.exitValue(),
                        (System.nanoTime() - inicioOcr) / 1_000_000, texto.length());
                throw new BusinessException(
                        "No se pudo procesar la imagen. Toma otra foto del DNI e inténtalo nuevamente.");
            }
            log.info("DNI_OCR id={} stage={} event=COMPLETE elapsedMs={} exitCode=0 outputCharacters={}",
                    requestId, stage, (System.nanoTime() - inicioOcr) / 1_000_000, texto.length());
            return texto;
        } catch (IOException ex) {
            proceso.destroyForcibly();
            log.error("DNI_OCR id={} stage={} event=PROCESS_IO_FAILED", requestId, stage, ex);
            throw new BusinessException("No se pudo procesar la imagen. Inténtalo nuevamente.");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            proceso.destroyForcibly();
            log.warn("DNI_OCR id={} stage={} event=INTERRUPTED", requestId, stage);
            throw new BusinessException("La lectura se interrumpió. Inténtalo nuevamente.");
        } catch (ExecutionException | TimeoutException ex) {
            proceso.destroyForcibly();
            log.error("DNI_OCR id={} stage={} event=OUTPUT_READ_FAILED", requestId, stage, ex);
            throw new BusinessException("No se pudo completar la lectura. Inténtalo nuevamente.");
        } finally {
            lectorSalida.shutdownNow();
        }
    }

    private String extraerNumeroDniRojo(BufferedImage imagen, String requestId) {
        int inicioX = imagen.getWidth() * 50 / 100;
        int limiteX = imagen.getWidth() * 95 / 100;
        int inicioY = imagen.getHeight() * 15 / 100;
        int limiteY = imagen.getHeight() * 33 / 100;
        int altoRegion = limiteY - inicioY;
        if (inicioX >= limiteX || inicioY >= limiteY) {
            log.warn("DNI_OCR id={} stage=RED_SCAN event=FAILED reason=invalid_roi", requestId);
            return null;
        }
        log.info("DNI_OCR id={} stage=RED_SCAN event=START roiX={} roiY={} roiWidth={} roiHeight={}",
                requestId, inicioX, inicioY, limiteX - inicioX, altoRegion);
        int[] pixelesRojosPorFila = new int[altoRegion];
        int pixelesRojos = 0;
        for (int y = inicioY; y < limiteY; y++) {
            for (int x = inicioX; x < limiteX; x++) {
                if (esRojo(imagen.getRGB(x, y))) {
                    pixelesRojosPorFila[y - inicioY]++;
                    pixelesRojos++;
                }
            }
        }

        if (pixelesRojos < 15) {
            log.info("DNI_OCR id={} stage=RED_SCAN event=NO_PIXELS redPixelCount={} minimum=15",
                    requestId, pixelesRojos);
            return null;
        }

        int altoBanda = Math.max(12, imagen.getHeight() / 24);
        altoBanda = Math.min(altoBanda, altoRegion);
        int[] sumaAcumulada = new int[altoRegion + 1];
        for (int y = 0; y < altoRegion; y++) {
            sumaAcumulada[y + 1] = sumaAcumulada[y] + pixelesRojosPorFila[y];
        }

        int inicioBanda = 0;
        int maxPixelesBanda = 0;
        for (int y = 0; y + altoBanda <= altoRegion; y++) {
            int pixelesBanda = sumaAcumulada[y + altoBanda] - sumaAcumulada[y];
            if (pixelesBanda > maxPixelesBanda) {
                maxPixelesBanda = pixelesBanda;
                inicioBanda = y;
            }
        }
        if (maxPixelesBanda < 15) {
            log.info("DNI_OCR id={} stage=RED_SCAN event=NO_DENSE_BAND redPixelCount={} minimum=15",
                    requestId, maxPixelesBanda);
            return null;
        }

        int minX = limiteX;
        int minY = inicioY + inicioBanda + altoBanda;
        int maxX = -1;
        int maxY = inicioY + inicioBanda;
        for (int y = inicioY + inicioBanda; y < inicioY + inicioBanda + altoBanda; y++) {
            for (int x = inicioX; x < limiteX; x++) {
                if (esRojo(imagen.getRGB(x, y))) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        int padding = Math.max(3, (maxY - minY + 1) / 2);
        int paddingX = Math.max(padding, imagen.getWidth() / 24);
        minX = Math.max(inicioX, minX - paddingX);
        maxX = Math.min(limiteX - 1, maxX + paddingX);
        minY = Math.max(inicioY, minY - padding);
        maxY = Math.min(limiteY - 1, maxY + padding);

        int anchoRecorte = maxX - minX + 1;
        int altoRecorte = maxY - minY + 1;
        if (anchoRecorte < 20 || altoRecorte < 4) {
            log.info("DNI_OCR id={} stage=RED_CROP event=REJECTED reason=crop_too_small width={} height={}",
                    requestId, anchoRecorte, altoRecorte);
            return null;
        }
        log.info("DNI_OCR id={} stage=RED_CROP event=READY x={} y={} width={} height={} redPixelCount={} bandRedPixelCount={}",
                requestId, minX, minY, anchoRecorte, altoRecorte, pixelesRojos, maxPixelesBanda);

        BufferedImage mascara = new BufferedImage(anchoRecorte, altoRecorte, BufferedImage.TYPE_BYTE_GRAY);
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                mascara.setRGB(x - minX, y - minY, esRojo(imagen.getRGB(x, y))
                        ? 0xFF000000
                        : 0xFFFFFFFF);
            }
        }

        int escala = Math.max(3, Math.min(8, 72 / altoRecorte));
        BufferedImage ampliada = new BufferedImage(
                anchoRecorte * escala, altoRecorte * escala, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graficos = ampliada.createGraphics();
        try {
            graficos.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graficos.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graficos.drawImage(
                    mascara, 0, 0, ampliada.getWidth(), ampliada.getHeight(), null);
        } finally {
            graficos.dispose();
        }

        try {
            String resultado = ejecutarOcr(
                    codificarPng(ampliada, requestId, "RED_OCR"),
                    7,
                    DIGIT_CHARACTERS,
                    OCR_TIMEOUT_SECONDS,
                    requestId,
                    "RED_OCR");
            String digitos = resultado.replaceAll("\\D", "");
            log.info("DNI_OCR id={} stage=RED_PARSE event=COMPLETE digitCount={} eightDigitsFound={}",
                    requestId, digitos.length(), digitos.length() >= 8);
            return digitos.length() >= 8 ? digitos.substring(0, 8) : null;
        } catch (BusinessException ex) {
            log.warn("DNI_OCR id={} stage=RED_OCR event=FALLBACK_TO_MRZ", requestId);
            return null;
        }
    }

    private BufferedImage recortarMrz(BufferedImage imagen, String requestId) {
        int x = imagen.getWidth() * 10 / 100;
        int y = imagen.getHeight() * 63 / 100;
        int ancho = imagen.getWidth() * 80 / 100;
        int alto = imagen.getHeight() * 13 / 100;
        int escala = 2;
        if (ancho < 1 || alto < 1) {
            log.warn("DNI_OCR id={} stage=MRZ_CROP event=FAILED reason=image_too_small width={} height={}",
                    requestId, imagen.getWidth(), imagen.getHeight());
            throw new BusinessException("La imagen del DNI tiene una resolución demasiado baja.");
        }
        BufferedImage regionMrz = imagen.getSubimage(x, y, ancho, alto);
        BufferedImage ampliada = new BufferedImage(
                ancho * escala, alto * escala, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graficos = ampliada.createGraphics();
        try {
            graficos.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graficos.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graficos.drawImage(
                    regionMrz, 0, 0, ampliada.getWidth(), ampliada.getHeight(), null);
        } finally {
            graficos.dispose();
        }
        log.info("DNI_OCR id={} stage=MRZ_CROP event=READY x={} y={} width={} height={} scale={} targetLines=2",
                requestId, x, y, ancho, alto, escala);
        return ampliada;
    }

    private byte[] codificarPng(BufferedImage imagen, String requestId, String stage) {
        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            if (!ImageIO.write(imagen, "png", salida)) {
                log.error("DNI_OCR id={} stage={} event=PNG_ENCODING_FAILED reason=no_writer",
                        requestId, stage);
                throw new BusinessException("No se pudo preparar la imagen para su lectura.");
            }
            byte[] png = salida.toByteArray();
            log.info("DNI_OCR id={} stage={} event=PNG_ENCODING_COMPLETE width={} height={} pngBytes={}",
                    requestId, stage, imagen.getWidth(), imagen.getHeight(), png.length);
            return png;
        } catch (IOException ex) {
            log.error("DNI_OCR id={} stage={} event=PNG_ENCODING_FAILED", requestId, stage, ex);
            throw new BusinessException("No se pudo preparar la imagen para su lectura.");
        }
    }

    private boolean esRojo(int color) {
        int rojo = (color >> 16) & 0xFF;
        int verde = (color >> 8) & 0xFF;
        int azul = color & 0xFF;
        return rojo >= 65
                && rojo - verde >= 15
                && rojo - azul >= 10
                && rojo > verde * 1.08
                && rojo > azul * 1.05;
    }

    private String extraerNumeroDniMrz(String textoMrz, String requestId) {
        Matcher matcher = MRZ_DNI_PATTERN.matcher(textoMrz.replaceAll("\\s+", ""));
        if (!matcher.find()) {
            log.info("DNI_OCR id={} stage=MRZ_NUMBER_PARSE event=NOT_FOUND", requestId);
            return null;
        }
        log.info("DNI_OCR id={} stage=MRZ_NUMBER_PARSE event=FOUND digitCount={}",
                requestId, matcher.group(1).length());
        return matcher.group(1);
    }

    private int extraerAnioNacimientoMrz(String textoMrz, String requestId) {
        Matcher matcher = MRZ_BIRTH_DATE_PATTERN.matcher(textoMrz.replaceAll("\\s+", ""));
        int anioActual = LocalDate.now(ZONA_PERU).getYear();

        while (matcher.find()) {
            String fecha = matcher.group(1);
            int anioCorto = Integer.parseInt(fecha.substring(0, 2));
            int mes = Integer.parseInt(fecha.substring(2, 4));
            int dia = Integer.parseInt(fecha.substring(4, 6));
            int anio = anioCorto > anioActual % 100 ? 1900 + anioCorto : 2000 + anioCorto;

            try {
                LocalDate.of(anio, mes, dia);
                if (anio >= 1900 && anio <= anioActual) {
                    log.info("DNI_OCR id={} stage=BIRTH_DATE_PARSE event=FOUND validDate=true",
                            requestId);
                    return anio;
                }
            } catch (DateTimeException ignored) {
                log.info("DNI_OCR id={} stage=BIRTH_DATE_PARSE event=INVALID_DATE_CANDIDATE",
                        requestId);
            }
        }

        log.warn("DNI_OCR id={} stage=BIRTH_DATE_PARSE event=NOT_FOUND_OR_INVALID", requestId);
        throw new BusinessException(
                "No pudimos leer la fecha de nacimiento en la zona inferior del DNI. Toma otra foto frontal.");
    }
}
