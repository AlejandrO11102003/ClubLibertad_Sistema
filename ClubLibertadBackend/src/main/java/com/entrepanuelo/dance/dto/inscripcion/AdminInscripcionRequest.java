package com.entrepanuelo.dance.dto.inscripcion;

import com.entrepanuelo.dance.entity.enums.TipoDocumento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AdminInscripcionRequest {

    @NotNull(message = "El concurso es obligatorio")
    private Long concursoId;

    @NotNull(message = "La categoría es obligatoria")
    private Long categoriaId;

    @NotNull(message = "El tipo de documento del primer bailarín es obligatorio")
    private TipoDocumento solicitanteTipoDocumento = TipoDocumento.DNI;

    @NotBlank(message = "El documento del primer bailarín es obligatorio")
    @Pattern(regexp = "^[A-Za-z0-9]{6,20}$", message = "El documento no es válido")
    private String solicitanteDni;

    @NotNull(message = "El tipo de documento de la pareja es obligatorio")
    private TipoDocumento parejaTipoDocumento = TipoDocumento.DNI;

    @NotBlank(message = "El documento de la pareja es obligatorio")
    @Pattern(regexp = "^[A-Za-z0-9]{6,20}$", message = "El documento no es válido")
    private String parejaDni;
}
