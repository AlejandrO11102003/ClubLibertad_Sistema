package com.entrepanuelo.dance.service;

import com.entrepanuelo.dance.dto.auth.DniOcrResponse;
import org.springframework.web.multipart.MultipartFile;

public interface DniOcrService {

    DniOcrResponse analizarDni(MultipartFile imagen, String numeroIngresado);
}
