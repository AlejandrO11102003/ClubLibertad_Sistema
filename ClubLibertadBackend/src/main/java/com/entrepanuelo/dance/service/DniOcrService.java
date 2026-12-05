package com.entrepanuelo.dance.service;

import org.springframework.web.multipart.MultipartFile;

public interface DniOcrService {

    int detectarAnioNacimiento(MultipartFile imagen);
}
