import { ChangeEvent, FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  AlertTriangle,
  Check,
  CheckCircle2,
  Eye,
  EyeOff,
  UserPlus,
} from "lucide-react";
import { authService, RegistroBailarinRequest, TipoDocumento } from "../services/api";

type Alerta = { tipo: "error" | "exito"; texto: string } | null;

const CATEGORIAS_MARINERA = [
  "Pre-Infante (hasta 6 años)",
  "Infante (7 a 9 años)",
  "Infantil (10 a 13 años)",
  "Junior (14 a 17 años)",
  "Juvenil (18 a 21 años)",
  "Adultos (22 a 34 años)",
  "Senior (35 a 49 años)",
  "Master (50 a 64 años)",
  "Oro (65 años a más)",
];

const inputBase =
  "w-full rounded-btn border-[1.5px] bg-cream py-[11px] px-3.5 text-sm text-ink outline-none transition placeholder:text-[#A8A199] focus:bg-white focus:shadow-[0_0_0_3px_rgba(155,27,48,0.10)]";

export default function RegistroBailarin() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    tipoDocumento: "DNI" as TipoDocumento,
    dni: "",
    nombres: "",
    apellidos: "",
    email: "",
    telefono: "",
    fechaNacimiento: "",
    genero: "",
    categoria: "Adultos (22 a 34 años)",
    clubAcademia: "",
    password: "",
    confirmPassword: "",
    aceptaTerminos: false,
  });

  const [verPassword, setVerPassword] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [procesandoOcr, setProcesandoOcr] = useState(false);
  const [imagenDni, setImagenDni] = useState<File | null>(null);
  const [anioNacimientoDni, setAnioNacimientoDni] = useState<number | null>(null);
  const [anioNacimientoConfirmado, setAnioNacimientoConfirmado] = useState(false);
  const [errorOcr, setErrorOcr] = useState("");
  const [alerta, setAlerta] = useState<Alerta>(null);
  const [errores, setErrores] = useState<Record<string, string>>({});

  const limpiarOcrDni = () => {
    setImagenDni(null);
    setAnioNacimientoDni(null);
    setAnioNacimientoConfirmado(false);
    setErrorOcr("");
  };

  const handleChange = (
    e: ChangeEvent<HTMLInputElement | HTMLSelectElement>
  ) => {
    const { name, value, type } = e.target;
    const checked = (e.target as HTMLInputElement).checked;

    setForm((prev) => ({
      ...prev,
      [name]: type === "checkbox" ? checked : value,
    }));

    if (errores[name]) {
      setErrores((prev) => {
        const nuevos = { ...prev };
        delete nuevos[name];
        return nuevos;
      });
    }
    setAlerta(null);
  };

  const handleDniChange = (e: ChangeEvent<HTMLInputElement>) => {
    const documento = form.tipoDocumento === "DNI"
      ? e.target.value.replace(/\D/g, "").slice(0, 8)
      : e.target.value.replace(/[^A-Za-z0-9]/g, "").slice(0, 20).toUpperCase();
    setForm((prev) => ({ ...prev, dni: documento }));
    limpiarOcrDni();
    if (errores.dni) {
      setErrores((prev) => {
        const nuevos = { ...prev };
        delete nuevos.dni;
        return nuevos;
      });
    }
  };

  const handleImagenDniChange = (e: ChangeEvent<HTMLInputElement>) => {
    const imagen = e.currentTarget.files?.[0] ?? null;
    e.currentTarget.value = "";
    limpiarOcrDni();
    setForm((prev) => ({ ...prev, dni: "" }));

    if (!imagen) {
      return;
    }
    if (!["image/jpeg", "image/png"].includes(imagen.type)) {
      setErrorOcr("Elige una imagen JPG o PNG.");
      return;
    }
    if (imagen.size > 5 * 1024 * 1024) {
      setErrorOcr("La imagen no puede superar los 5 MB.");
      return;
    }

    setImagenDni(imagen);
  };

  const handleDetectarAnioDni = async () => {
    if (!imagenDni) {
      setErrorOcr("Selecciona una foto del DNI.");
      return;
    }

    setProcesandoOcr(true);
    setErrorOcr("");
    setAnioNacimientoDni(null);
    setAnioNacimientoConfirmado(false);
    try {
      const resultado = await authService.detectarAnioNacimientoDni(imagenDni);
      if (!/^\d{8}$/.test(resultado.numeroDni)) {
        setErrorOcr("No se detectaron exactamente 8 dígitos. Toma otra foto frontal del DNI.");
        return;
      }
      setForm((prev) => ({ ...prev, dni: resultado.numeroDni }));
      setAnioNacimientoDni(resultado.anioNacimiento);
    } catch (err: any) {
      setErrorOcr(
        err?.message || "No se pudo leer el DNI. Toma otra foto e inténtalo nuevamente."
      );
    } finally {
      setProcesandoOcr(false);
    }
  };

  const handleTelefonoChange = (e: ChangeEvent<HTMLInputElement>) => {
    const soloNumeros = e.target.value.replace(/\D/g, "").slice(0, 9);
    setForm((prev) => ({ ...prev, telefono: soloNumeros }));
  };

  const validarFormulario = () => {
    const err: Record<string, string> = {};

    const documentoValido = form.tipoDocumento === "DNI"
      ? /^\d{8}$/.test(form.dni.trim())
      : /^[A-Za-z0-9]{6,20}$/.test(form.dni.trim());
    if (!documentoValido) {
      err.dni = form.tipoDocumento === "DNI"
        ? "El DNI debe tener exactamente 8 dígitos."
        : "El Carné de Extranjería debe tener entre 6 y 20 caracteres alfanuméricos.";
    }

    if (form.tipoDocumento === "DNI") {
      if (anioNacimientoDni === null || !anioNacimientoConfirmado) {
        err.fechaNacimiento = "Lee y confirma el año de nacimiento de tu DNI.";
      }
    } else if (!form.fechaNacimiento) {
      err.fechaNacimiento = "Ingresa tu fecha de nacimiento.";
    } else {
      const anio = new Date(form.fechaNacimiento).getFullYear();
      const anioActual = new Date().getFullYear();
      if (!Number.isFinite(anio) || anio < 1900 || anio > anioActual) {
        err.fechaNacimiento = "La fecha de nacimiento no es válida.";
      }
    }

    if (!form.nombres.trim()) {
      err.nombres = "Ingresa tus nombres.";
    }

    if (!form.apellidos.trim()) {
      err.apellidos = "Ingresa tus apellidos.";
    }

    if (form.genero !== "HOMBRE" && form.genero !== "MUJER") {
      err.genero = "Selecciona Hombre o Mujer.";
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      err.email = "Ingresa un correo electrónico válido.";
    }

    if (
      !/^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/.test(form.password)
    ) {
      err.password =
        "Mínimo 8 caracteres, con una mayúscula, un número y un símbolo.";
    }

    if (form.password !== form.confirmPassword) {
      err.confirmPassword = "Las contraseñas no coinciden.";
    }

    if (!form.aceptaTerminos) {
      err.aceptaTerminos = "Debes aceptar los términos y condiciones.";
    }

    setErrores(err);
    return Object.keys(err).length === 0;
  };

  const handleSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (!validarFormulario()) {
      setAlerta({
        tipo: "error",
        texto: "Por favor revisa y completa los campos obligatorios.",
      });
      return;
    }

    const anioNacimiento = form.tipoDocumento === "DNI"
      ? anioNacimientoDni
      : new Date(form.fechaNacimiento).getFullYear();
    if (anioNacimiento === null) {
      setAlerta({ tipo: "error", texto: "Confirma el año de nacimiento antes de continuar." });
      return;
    }

    setCargando(true);
    setAlerta(null);

    const payload: RegistroBailarinRequest = {
      tipoDocumento: form.tipoDocumento,
      dni: form.dni.trim(),
      anioNacimiento,
      password: form.password,
      nombre: form.nombres.trim(),
      apellido: form.apellidos.trim(),
      email: form.email.trim(),
      telefono: form.telefono.trim() || undefined,
      genero: form.genero,
      categoria: form.categoria,
      academiaActual: form.clubAcademia.trim() || undefined,
    };

    try {
      await authService.registrarBailarin(payload);

      setAlerta({
        tipo: "exito",
        texto: "¡Registro exitoso como bailarín! Redirigiendo al inicio de sesión…",
      });

      setTimeout(() => {
        navigate("/login");
      }, 1500);
    } catch (err: any) {
      const mapaCampos: Record<string, string> = {
        nombre: "nombres",
        apellido: "apellidos",
        anioNacimiento: "fechaNacimiento",
        academiaActual: "clubAcademia",
      };

      if (err?.fieldErrors) {
        const erroresServidor: Record<string, string> = {};
        Object.entries(err.fieldErrors as Record<string, string>).forEach(
          ([campo, mensaje]) => {
            erroresServidor[mapaCampos[campo] || campo] = mensaje;
          }
        );
        setErrores(erroresServidor);
      }

      const mensaje =
        err?.message ||
        err?.data?.mensaje ||
        err?.data?.message ||
        "No se pudo completar el registro. Verifica los datos o intenta más tarde.";
      setAlerta({ tipo: "error", texto: mensaje });
    } finally {
      setCargando(false);
    }
  };

  return (
    <div className="grid min-h-screen grid-cols-1 overflow-x-hidden md:grid-cols-12">
      {/* ------------------------- Panel izquierdo: branding ------------------------- */}
      <aside className="relative hidden flex-col justify-between overflow-hidden bg-[linear-gradient(135deg,#A3152E_0%,#5E0C1B_55%,#3F0812_100%)] p-12 text-white md:col-span-4 md:flex lg:col-span-4">
        <div
          className="absolute inset-0"
          style={{
            background:
              "radial-gradient(circle at 20% 30%, rgba(255,255,255,.10) 0%, transparent 45%), radial-gradient(circle at 80% 75%, rgba(201,162,39,.30) 0%, transparent 50%)",
          }}
        />
        <img
          src="/Logooficial.png"
          alt=""
          aria-hidden="true"
          className="pointer-events-none absolute -bottom-10 -right-10 w-[320px] opacity-10 [filter:invert(1)]"
        />

        <div className="relative z-10 flex h-full flex-col">
          <Link to="/" className="mb-auto flex items-center gap-3 text-white no-underline">
            <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-white p-1.5 shadow-sm">
              <img
                src="/Logooficial.png"
                alt="Logo Entre Pañuelos"
                className="h-full w-full object-contain"
              />
            </span>
            <span className="font-display text-2xl font-bold tracking-wide">
              ENTRE <span className="text-accent">PAÑUELOS</span>
            </span>
          </Link>

          <div className="my-auto py-8">
            <span className="mb-2 inline-block rounded-full border border-accent/40 bg-accent/15 px-3 py-1 text-xs font-semibold text-accent uppercase tracking-wider">
              Comunidad de Campeones
            </span>
            <h1 className="mb-4 text-[38px] leading-[1.15] text-white">
              Únete a la pista de marinera más grande del Perú.
            </h1>
            <p className="mb-6 text-[14.5px] leading-relaxed opacity-90">
              Crea tu perfil de bailarín oficial, gestiona tu trayectoria,
              encuentra pareja de baile e inscríbete a los concursos nacionales.
            </p>

            <ul className="space-y-3 text-sm opacity-90">
              <li className="flex items-center gap-2.5">
                <Check size={16} className="text-accent" /> Credencial digital única por DNI
              </li>
              <li className="flex items-center gap-2.5">
                <Check size={16} className="text-accent" /> Historial y ranking oficial actualizado
              </li>
              <li className="flex items-center gap-2.5">
                <Check size={16} className="text-accent" /> Conexión con academias y parejas
              </li>
            </ul>
          </div>
        </div>

        <div className="relative z-10 text-xs opacity-60">
          © {new Date().getFullYear()} Entre Pañuelos · Plataforma de Marinera
        </div>
      </aside>

      {/* ------------------------- Panel derecho: formulario ------------------------- */}
      <main className="flex items-center justify-center bg-white px-5 py-8 md:col-span-8 md:px-10 md:py-12 lg:col-span-8">
        <div className="w-full max-w-[620px]">
          <Link
            to="/"
            className="mb-6 flex items-center justify-center gap-3 font-display text-[22px] font-bold text-primary no-underline md:hidden"
          >
            <img
              src="/Logooficial.png"
              alt="Logo Entre Pañuelos"
              className="h-11 w-11 object-contain"
            />
            <span>ENTRE PAÑUELOS</span>
          </Link>

          <div className="mb-6">
            <div className="mb-1 flex items-center gap-2">
              <UserPlus size={24} className="text-primary" />
              <h2 className="text-[28px] font-bold text-ink">Registro de Bailarín</h2>
            </div>
            <p className="text-sm leading-normal text-ink-muted">
              ¿Ya tienes una cuenta registrada?{" "}
              <Link
                to="/login"
                className="font-semibold text-primary no-underline hover:underline"
              >
                Inicia sesión aquí
              </Link>
            </p>
          </div>

          {/* Alertas */}
          {alerta && (
            <div
              role="alert"
              className={`mb-5 flex items-start gap-2.5 rounded-btn border-l-[3px] px-3.5 py-3 text-[13px] leading-snug ${
                alerta.tipo === "error"
                  ? "border-danger bg-blush text-danger"
                  : "border-success bg-[#EAF5EF] text-success"
              }`}
            >
              {alerta.tipo === "error" ? (
                <AlertTriangle size={16} className="mt-0.5 shrink-0" />
              ) : (
                <CheckCircle2 size={16} className="mt-0.5 shrink-0" />
              )}
              <span>{alerta.texto}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate>
            {/* Sección: Datos de Identidad */}
            <div className="mb-6 rounded-card border border-line bg-cream p-4 sm:p-5">
              <h3 className="mb-4 text-xs font-bold uppercase tracking-wider text-ink-muted">
                1. Datos de Identidad
              </h3>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {/* Documento */}
                <div>
                  <label htmlFor="tipoDocumento" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Tipo de documento <span className="text-primary">*</span>
                  </label>
                  <select
                    id="tipoDocumento"
                    name="tipoDocumento"
                    value={form.tipoDocumento}
                    onChange={(e) => {
                      setForm((prev) => ({
                        ...prev,
                        tipoDocumento: e.target.value as TipoDocumento,
                        dni: "",
                        fechaNacimiento: "",
                      }));
                      limpiarOcrDni();
                      setErrores((prev) => {
                        const next = { ...prev };
                        delete next.dni;
                        return next;
                      });
                    }}
                    className={`${inputBase} mb-2 border-line focus:border-primary`}
                  >
                    <option value="DNI">DNI</option>
                    <option value="CE">Carné de Extranjería</option>
                  </select>
                  {form.tipoDocumento === "DNI" ? (
                    <>
                      <label htmlFor="dni" className="mb-1.5 block text-[13px] font-medium text-ink">
                        Número de DNI <span className="text-primary">*</span>
                      </label>
                      <input
                        id="dni"
                        type="text"
                        inputMode="numeric"
                        value={form.dni}
                        placeholder="Se detectará al leer la foto"
                        readOnly
                        className={`${inputBase} ${
                          errores.dni ? "border-danger !bg-blush" : "border-line"
                        }`}
                      />
                    </>
                  ) : (
                    <>
                      <label htmlFor="dni" className="mb-1.5 block text-[13px] font-medium text-ink">
                        Número de documento <span className="text-primary">*</span>
                      </label>
                      <input
                        id="dni"
                        name="dni"
                        type="text"
                        inputMode="text"
                        maxLength={20}
                        placeholder="ABC123456"
                        value={form.dni}
                        onChange={handleDniChange}
                        className={`${inputBase} ${
                          errores.dni ? "border-danger !bg-blush" : "border-line focus:border-primary"
                        }`}
                      />
                    </>
                  )}
                  {errores.dni && <p className="mt-1 text-xs text-danger">{errores.dni}</p>}
                </div>

                {form.tipoDocumento === "DNI" ? (
                  <div>
                    <label htmlFor="imagenDni" className="mb-1.5 block text-[13px] font-medium text-ink">
                      Foto del DNI <span className="text-primary">*</span>
                    </label>
                    <input
                      id="imagenDni"
                      type="file"
                      accept="image/jpeg,image/png"
                      onChange={handleImagenDniChange}
                      disabled={procesandoOcr || cargando}
                      className={`${inputBase} ${
                        errores.fechaNacimiento
                          ? "border-danger !bg-blush"
                          : "border-line focus:border-primary"
                      }`}
                    />
                    <p className="mt-1 text-xs text-ink-muted">
                      JPG o PNG, máximo 5 MB. Recorta o encuadra el DNI completo para que ocupe casi toda la imagen, sin cortar sus bordes.
                      Debe estar horizontal y nítido. Se lee el número de la casilla superior derecha y el año de nacimiento; la imagen no se guarda.
                    </p>
                    {imagenDni && (
                      <p className="mt-1 break-all text-xs text-ink">
                        Archivo seleccionado: <span className="font-medium">{imagenDni.name}</span>
                      </p>
                    )}
                    {imagenDni && anioNacimientoDni === null && (
                      <button
                        type="button"
                        onClick={handleDetectarAnioDni}
                        disabled={procesandoOcr || cargando}
                        className="mt-2 rounded-btn bg-primary px-3 py-2 text-sm font-semibold text-white disabled:opacity-60"
                      >
                        {procesandoOcr
                          ? "Leyendo DNI…"
                          : "Leer número y año de nacimiento"}
                      </button>
                    )}
                    {anioNacimientoDni !== null && (
                      <div className="mt-3 rounded-btn border border-line bg-white p-3 text-sm">
                        {anioNacimientoConfirmado ? (
                          <div className="font-medium text-success">
                            <p>Número de DNI detectado automáticamente.</p>
                            <p>Año confirmado: {anioNacimientoDni}</p>
                          </div>
                        ) : (
                          <>
                            <p className="mb-1 font-medium text-success">
                              Número de DNI detectado automáticamente.
                            </p>
                            <p className="mb-2 text-ink">
                              Detectamos el año <strong>{anioNacimientoDni}</strong>. ¿Es correcto?
                            </p>
                            <div className="flex flex-wrap gap-2">
                              <button
                                type="button"
                                onClick={() => {
                                  setAnioNacimientoConfirmado(true);
                                  setErrores((prev) => {
                                    const next = { ...prev };
                                    delete next.fechaNacimiento;
                                    return next;
                                  });
                                }}
                                className="rounded-btn bg-success px-3 py-2 font-semibold text-white"
                              >
                                Sí, es correcto
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  limpiarOcrDni();
                                  setForm((prev) => ({ ...prev, dni: "" }));
                                  setErrorOcr("Toma una foto más clara y vuelve a seleccionarla.");
                                }}
                                className="rounded-btn border border-line px-3 py-2 font-semibold text-ink"
                              >
                                No, tomar otra foto
                              </button>
                            </div>
                          </>
                        )}
                      </div>
                    )}
                    {errorOcr && <p className="mt-1 text-xs text-danger">{errorOcr}</p>}
                    {errores.fechaNacimiento && (
                      <p className="mt-1 text-xs text-danger">{errores.fechaNacimiento}</p>
                    )}
                  </div>
                ) : (
                  <div>
                    <label htmlFor="fechaNacimiento" className="mb-1.5 block text-[13px] font-medium text-ink">
                      Fecha de nacimiento <span className="text-primary">*</span>
                    </label>
                    <input
                      id="fechaNacimiento"
                      name="fechaNacimiento"
                      type="date"
                      max={new Date().toISOString().split("T")[0]}
                      value={form.fechaNacimiento}
                      onChange={handleChange}
                      className={`${inputBase} ${
                        errores.fechaNacimiento
                          ? "border-danger !bg-blush"
                          : "border-line focus:border-primary"
                      }`}
                    />
                    {errores.fechaNacimiento && (
                      <p className="mt-1 text-xs text-danger">{errores.fechaNacimiento}</p>
                    )}
                  </div>
                )}

                {/* Nombres */}
                <div>
                  <label htmlFor="nombres" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Nombres <span className="text-primary">*</span>
                  </label>
                  <input
                    id="nombres"
                    name="nombres"
                    type="text"
                    placeholder="Ej. Juan Carlos"
                    value={form.nombres}
                    onChange={handleChange}
                    className={`${inputBase} ${
                      errores.nombres ? "border-danger !bg-blush" : "border-line focus:border-primary"
                    }`}
                  />
                  {errores.nombres && <p className="mt-1 text-xs text-danger">{errores.nombres}</p>}
                </div>

                {/* Apellidos */}
                <div>
                  <label htmlFor="apellidos" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Apellidos <span className="text-primary">*</span>
                  </label>
                  <input
                    id="apellidos"
                    name="apellidos"
                    type="text"
                    placeholder="Ej. Pérez Gómez"
                    value={form.apellidos}
                    onChange={handleChange}
                    className={`${inputBase} ${
                      errores.apellidos ? "border-danger !bg-blush" : "border-line focus:border-primary"
                    }`}
                  />
                  {errores.apellidos && <p className="mt-1 text-xs text-danger">{errores.apellidos}</p>}
                </div>
              </div>
            </div>

            {/* Sección: Datos de Contacto y Marinera */}
            <div className="mb-6 rounded-card border border-line bg-cream p-4 sm:p-5">
              <h3 className="mb-4 text-xs font-bold uppercase tracking-wider text-ink-muted">
                2. Contacto y Categoría
              </h3>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {/* Email */}
                <div>
                  <label htmlFor="email" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Correo electrónico <span className="text-primary">*</span>
                  </label>
                  <input
                    id="email"
                    name="email"
                    type="email"
                    placeholder="tucorreo@ejemplo.com"
                    value={form.email}
                    onChange={handleChange}
                    className={`${inputBase} ${
                      errores.email ? "border-danger !bg-blush" : "border-line focus:border-primary"
                    }`}
                  />
                  {errores.email && <p className="mt-1 text-xs text-danger">{errores.email}</p>}
                </div>

                {/* Teléfono */}
                <div>
                  <label htmlFor="telefono" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Teléfono / WhatsApp
                  </label>
                  <input
                    id="telefono"
                    name="telefono"
                    type="text"
                    inputMode="numeric"
                    maxLength={9}
                    placeholder="987654321"
                    value={form.telefono}
                    onChange={handleTelefonoChange}
                    className={`${inputBase} border-line focus:border-primary`}
                  />
                </div>

                {/* Género */}
                <div>
                  <label htmlFor="genero" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Género
                  </label>
                  <select
                    id="genero"
                    name="genero"
                    value={form.genero}
                    onChange={handleChange}
                    required
                    className={`${inputBase} border-line focus:border-primary cursor-pointer`}
                  >
                    <option value="">Selecciona tu género</option>
                    <option value="MUJER">Mujer</option>
                    <option value="HOMBRE">Hombre</option>
                  </select>
                  {errores.genero && (
                    <p className="mt-1 text-xs text-danger">{errores.genero}</p>
                  )}
                </div>

                {/* Categoría */}
                <div>
                  <label htmlFor="categoria" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Categoría de competencia
                  </label>
                  <select
                    id="categoria"
                    name="categoria"
                    value={form.categoria}
                    onChange={handleChange}
                    className={`${inputBase} border-line focus:border-primary cursor-pointer`}
                  >
                    {CATEGORIAS_MARINERA.map((cat) => (
                      <option key={cat} value={cat}>
                        {cat}
                      </option>
                    ))}
                  </select>
                </div>

                {/* Club / Academia */}
                <div className="sm:col-span-2">
                  <label htmlFor="clubAcademia" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Academia o Club de Marinera (opcional)
                  </label>
                  <input
                    id="clubAcademia"
                    name="clubAcademia"
                    type="text"
                    placeholder="Ej. Taller de Danzas Libertad / Independiente"
                    value={form.clubAcademia}
                    onChange={handleChange}
                    className={`${inputBase} border-line focus:border-primary`}
                  />
                </div>
              </div>
            </div>

            {/* Sección: Seguridad */}
            <div className="mb-6 rounded-card border border-line bg-cream p-4 sm:p-5">
              <h3 className="mb-4 text-xs font-bold uppercase tracking-wider text-ink-muted">
                3. Credenciales de Acceso
              </h3>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {/* Contraseña */}
                <div>
                  <label htmlFor="password" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Contraseña <span className="text-primary">*</span>
                  </label>
                  <div className="relative">
                    <input
                      id="password"
                      name="password"
                      type={verPassword ? "text" : "password"}
                      autoComplete="new-password"
                      placeholder="Mín. 8: mayúscula, número y símbolo"
                      value={form.password}
                      onChange={handleChange}
                      className={`${inputBase} pr-10 ${
                        errores.password ? "border-danger !bg-blush" : "border-line focus:border-primary"
                      }`}
                    />
                    <button
                      type="button"
                      onClick={() => setVerPassword((v) => !v)}
                      aria-label={verPassword ? "Ocultar contraseña" : "Mostrar contraseña"}
                      className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1.5 text-xs text-ink-muted hover:text-ink"
                    >
                      {verPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                    </button>
                  </div>
                  {errores.password ? (
                    <p className="mt-1 text-xs text-danger">{errores.password}</p>
                  ) : (
                    <p className="mt-1 text-xs text-ink-muted">
                      Mínimo 8 caracteres, una mayúscula, un número y un símbolo.
                    </p>
                  )}
                </div>

                {/* Confirmar contraseña */}
                <div>
                  <label htmlFor="confirmPassword" className="mb-1.5 block text-[13px] font-medium text-ink">
                    Confirmar Contraseña <span className="text-primary">*</span>
                  </label>
                  <input
                    id="confirmPassword"
                    name="confirmPassword"
                    type={verPassword ? "text" : "password"}
                    autoComplete="new-password"
                    placeholder="Repite tu contraseña"
                    value={form.confirmPassword}
                    onChange={handleChange}
                    className={`${inputBase} ${
                      errores.confirmPassword ? "border-danger !bg-blush" : "border-line focus:border-primary"
                    }`}
                  />
                  {errores.confirmPassword && (
                    <p className="mt-1 text-xs text-danger">{errores.confirmPassword}</p>
                  )}
                </div>
              </div>
            </div>

            {/* Aceptación de términos */}
            <div className="mb-6">
              <label className="flex cursor-pointer select-none items-start gap-2.5 text-[13px] leading-snug text-ink-muted">
                <input
                  type="checkbox"
                  name="aceptaTerminos"
                  checked={form.aceptaTerminos}
                  onChange={handleChange}
                  className="mt-0.5 h-4 w-4 shrink-0 cursor-pointer accent-primary"
                />
                <span>
                  Declaro que los datos ingresados son verídicos y acepto los{" "}
                  <button
                    type="button"
                    className="font-semibold text-primary underline bg-transparent border-0 p-0 text-[13px]"
                  >
                    Términos y Condiciones
                  </button>{" "}
                  así como la{" "}
                  <button
                    type="button"
                    className="font-semibold text-primary underline bg-transparent border-0 p-0 text-[13px]"
                  >
                    Política de Privacidad
                  </button>{" "}
                  de la plataforma Entre Pañuelos.
                </span>
              </label>
              {errores.aceptaTerminos && (
                <p className="mt-1.5 text-xs text-danger">{errores.aceptaTerminos}</p>
              )}
            </div>

            {/* Botón de Submit */}
            <button
              type="submit"
              disabled={cargando}
              className="inline-flex w-full items-center justify-center gap-2 rounded-btn bg-primary p-3.5 text-sm font-semibold text-white shadow-[0_2px_8px_rgba(155,27,48,0.25)] transition enabled:hover:-translate-y-px enabled:hover:bg-primary-hover enabled:hover:shadow-[0_4px_14px_rgba(155,27,48,0.35)] disabled:cursor-not-allowed disabled:opacity-70"
            >
              {cargando && (
                <span className="h-4 w-4 animate-spin rounded-full border-2 border-white/35 border-t-white" />
              )}
              <span>{cargando ? "Registrando bailarín…" : "Completar Registro"}</span>
            </button>
          </form>

          <p className="mt-6 text-center text-xs text-ink-muted">
            ¿Ya te registraste anteriormente?{" "}
            <Link to="/login" className="font-semibold text-primary no-underline hover:underline">
              Inicia sesión con tu DNI
            </Link>
          </p>
        </div>
      </main>
    </div>
  );
}
