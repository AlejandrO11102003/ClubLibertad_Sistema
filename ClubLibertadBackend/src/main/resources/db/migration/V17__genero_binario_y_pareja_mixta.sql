-- V17: Limitar el género personal a hombre o mujer y las categorías a parejas mixtas

UPDATE perfiles
SET genero = CASE lower(trim(genero))
    WHEN 'hombre' THEN 'HOMBRE'
    WHEN 'masculino' THEN 'HOMBRE'
    WHEN 'male' THEN 'HOMBRE'
    WHEN 'mujer' THEN 'MUJER'
    WHEN 'femenino' THEN 'MUJER'
    WHEN 'female' THEN 'MUJER'
    ELSE NULL
END
WHERE genero IS NOT NULL;

ALTER TABLE perfiles
    ADD CONSTRAINT chk_perfil_genero
        CHECK (genero IS NULL OR genero IN ('HOMBRE', 'MUJER'));

UPDATE categorias
SET genero = 'Mixto';

ALTER TABLE categorias
    ADD CONSTRAINT chk_categoria_modalidad
        CHECK (genero IS NULL OR genero = 'Mixto');

COMMENT ON COLUMN perfiles.genero IS
    'Género del bailarín: HOMBRE o MUJER';
COMMENT ON COLUMN categorias.genero IS
    'Modalidad de pareja de la categoría: Mixto (hombre y mujer)';
