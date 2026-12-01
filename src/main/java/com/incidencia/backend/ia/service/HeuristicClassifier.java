package com.incidencia.backend.ia.service;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.ia.model.SugerenciaIa;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Clasificador local de respaldo. Permite que el módulo de IA siga siendo útil
 * cuando no hay OPENAI_API_KEY configurada o cuando el servicio externo falla.
 * No reemplaza al modelo: aplica reglas transparentes sobre palabras clave.
 */
@Component
public class HeuristicClassifier {

  private record Tema(
      String id,
      List<String> aliasCategoria,
      List<String> palabrasClave,
      String causa,
      String recomendacion,
      List<String> pasos) {
  }

  private static final List<Tema> TEMAS = List.of(
      new Tema(
          "red",
          List.of("red", "redes", "conectividad", "internet", "comunicaciones", "network", "wifi"),
          List.of("internet", "wifi", "red", "redes", "conexion", "conectividad", "vpn", "latencia",
              "ping", "dns", "proxy", "ethernet", "cable", "router", "switch", "modem", "senal",
              "navegar", "intranet", "caida"),
          "Posible falla en la conectividad de red, configuración de IP/DNS, cableado o en el equipo de red (router/switch).",
          "Verificar la conectividad desde el equipo afectado, revisar el cableado y la configuración de red, y confirmar si el problema afecta a más usuarios.",
          List.of(
              "Confirmar si el problema afecta solo al usuario o a toda el área.",
              "Revisar cable de red, adaptador Wi-Fi y luces del router/switch.",
              "Ejecutar ping a la puerta de enlace y a un DNS público (por ejemplo 8.8.8.8).",
              "Renovar la dirección IP y validar la configuración de DNS.",
              "Escalar al área de redes si el problema persiste o es masivo.")),
      new Tema(
          "hardware",
          List.of("hardware", "equipo", "equipos", "computadora", "computadoras", "laptop", "dispositivo",
              "periferico", "mantenimiento"),
          List.of("computadora", "laptop", "pc", "monitor", "pantalla", "teclado", "mouse", "disco",
              "memoria", "ram", "bateria", "cargador", "enciende", "reinicia", "ruido", "sobrecalienta",
              "hardware", "equipo", "cpu", "ventilador", "usb", "puerto"),
          "Posible deterioro o falla física del equipo o de uno de sus componentes.",
          "Realizar un diagnóstico del hardware, verificar la garantía y respaldar la información antes de cualquier intervención.",
          List.of(
              "Registrar el modelo del equipo y los síntomas observados.",
              "Verificar fuente de alimentación, batería y conexiones de los periféricos.",
              "Ejecutar el diagnóstico del fabricante (disco, memoria y temperatura).",
              "Respaldar la información del usuario antes de reparar o reemplazar componentes.",
              "Gestionar garantía o equipo de reemplazo si la falla es física.")),
      new Tema(
          "software",
          List.of("software", "aplicacion", "aplicaciones", "sistema", "sistemas", "programa", "programas",
              "ofimatica"),
          List.of("aplicacion", "programa", "software", "sistema", "error", "actualizacion", "instalar",
              "instalacion", "licencia", "cuelga", "lento", "rendimiento", "crash", "exe", "windows",
              "office", "excel", "word", "navegador", "actualizar"),
          "Posible error de la aplicación, versión desactualizada, incompatibilidad o configuración incorrecta.",
          "Recopilar el mensaje de error, verificar la versión del software y aplicar actualizaciones o una reinstalación controlada.",
          List.of(
              "Solicitar el mensaje de error exacto y los pasos para reproducirlo.",
              "Verificar la versión instalada y si el problema inició tras una actualización.",
              "Revisar el visor de eventos o los logs de la aplicación.",
              "Aplicar actualización, reparación o reinstalación según el caso.",
              "Validar con el usuario y documentar la solución aplicada.")),
      new Tema(
          "acceso",
          List.of("acceso", "accesos", "credencial", "credenciales", "cuenta", "cuentas", "usuario",
              "usuarios", "autenticacion", "identidad", "permisos"),
          List.of("acceso", "contrasena", "password", "clave", "login", "iniciar sesion", "bloqueado",
              "bloqueada", "permisos", "cuenta", "usuario", "credencial", "autenticacion", "token",
              "restablecer", "no puedo entrar"),
          "Posible contraseña vencida, cuenta bloqueada o permisos insuficientes sobre el sistema.",
          "Validar la identidad del usuario, revisar el estado de la cuenta y restablecer credenciales o permisos según corresponda.",
          List.of(
              "Confirmar el usuario afectado y el sistema al que intenta acceder.",
              "Verificar si la cuenta está bloqueada, inactiva o con contraseña vencida.",
              "Restablecer la contraseña mediante el procedimiento aprobado.",
              "Revisar el rol y los permisos asignados en el sistema.",
              "Solicitar al usuario que valide el acceso y cierre la incidencia.")),
      new Tema(
          "correo",
          List.of("correo", "correos", "email", "outlook", "mensajeria", "comunicacion"),
          List.of("correo", "email", "outlook", "bandeja", "enviar", "recibir", "adjunto", "spam",
              "smtp", "buzon", "gmail"),
          "Posible configuración incorrecta del cliente de correo, cuota excedida o bloqueo del servidor.",
          "Verificar la configuración del cliente, la cuota del buzón y la conectividad con el servidor de correo.",
          List.of(
              "Confirmar si el problema es al enviar, al recibir o en ambos casos.",
              "Revisar la cuota del buzón y el tamaño de los adjuntos.",
              "Validar la configuración del servidor entrante y saliente.",
              "Probar el acceso desde el webmail corporativo.",
              "Escalar a administración de correo si el servidor rechaza la conexión.")),
      new Tema(
          "impresora",
          List.of("impresora", "impresoras", "impresion", "periferico"),
          List.of("impresora", "imprimir", "impresion", "toner", "tinta", "papel", "escaner",
              "escanear", "atascado", "cola de impresion"),
          "Posible problema con el controlador, la cola de impresión o el consumible de la impresora.",
          "Revisar la cola de impresión, reinstalar el controlador y verificar el estado físico del equipo.",
          List.of(
              "Verificar que la impresora esté encendida y conectada a la red o al equipo.",
              "Revisar el nivel de tóner/tinta y si hay papel atascado.",
              "Limpiar la cola de impresión y cancelar trabajos pendientes.",
              "Reinstalar o actualizar el controlador de impresión.",
              "Probar una impresión de página de prueba.")),
      new Tema(
          "seguridad",
          List.of("seguridad", "virus", "malware", "amenaza", "ciberseguridad"),
          List.of("virus", "malware", "ransomware", "phishing", "estafa", "sospechoso", "hackeo",
              "hackeado", "fuga", "datos", "antivirus", "bloqueo de seguridad"),
          "Posible incidente de seguridad: malware, phishing o acceso no autorizado.",
          "Aislar el equipo de la red, no abrir archivos sospechosos y escalar de inmediato al responsable de seguridad.",
          List.of(
              "Aislar el equipo de la red sin apagarlo para preservar evidencia.",
              "No abrir adjuntos, enlaces ni ejecutar archivos sospechosos.",
              "Registrar el origen del mensaje o archivo y las cuentas afectadas.",
              "Ejecutar un análisis antimalware con la herramienta corporativa.",
              "Escalar al responsable de seguridad de la información.")),
      new Tema(
          "infraestructura",
          List.of("servidor", "servidores", "base de datos", "bd", "infraestructura", "nube", "cloud"),
          List.of("servidor", "base de datos", "sql", "servicio", "nube", "backup", "respaldo",
              "disco lleno", "rendimiento", "disponibilidad"),
          "Posible saturación de recursos, falla del servicio o problema en la base de datos.",
          "Revisar los logs del servicio, el consumo de recursos y el estado de la base de datos; escalar a infraestructura.",
          List.of(
              "Confirmar el servicio afectado y el alcance (usuarios o áreas).",
              "Revisar logs, uso de CPU, memoria y disco del servidor.",
              "Verificar el estado de la base de datos y las conexiones activas.",
              "Validar el último respaldo disponible antes de cualquier cambio.",
              "Escalar a infraestructura con la evidencia recopilada.")));

  private static final List<String> PALABRAS_CRITICAS = List.of(
      "critico", "critica", "caido", "caida total", "no funciona nada", "toda la empresa",
      "todos los usuarios", "servicio caido", "produccion", "ransomware", "fuga de datos",
      "hackeo", "paralizado", "paralizada");

  private static final List<String> PALABRAS_ALTAS = List.of(
      "es urgente", "muy urgente", "urgencia", "no puedo trabajar", "no puedo entrar",
      "no puedo acceder", "no tengo acceso", "varios usuarios", "varias personas",
      "error grave", "no enciende", "no arranca", "sin internet", "sin red",
      "se reinicia", "bloqueado", "bloqueada");

  private static final List<String> PALABRAS_BAJAS = List.of(
      "consulta", "duda", "cuando pueda", "no es urgente", "leve", "sugerencia", "mejora");

  private static final Tema TEMA_GENERICO = new Tema(
      "general",
      List.of(),
      List.of(),
      "No se identificaron patrones suficientes para determinar una causa concreta.",
      "Recopilar información adicional (mensajes de error, frecuencia y alcance) y validar el problema con el usuario antes de escalar.",
      List.of(
          "Solicitar al usuario el mensaje de error exacto y capturas de pantalla.",
          "Confirmar desde cuándo ocurre y si afecta a más personas.",
          "Reproducir el problema en un entorno controlado.",
          "Escalar al especialista correspondiente con la evidencia recopilada."));

  public SugerenciaIa clasificar(String titulo, String descripcion, List<Categoria> categorias) {
    if (categorias == null || categorias.isEmpty()) {
      throw new IllegalStateException(
          "No hay categorías activas configuradas. Crea al menos una categoría antes de usar la IA.");
    }

    String texto = normalizar(titulo + " " + descripcion);
    Tema mejorTema = null;
    Categoria mejorCategoria = null;
    int mejorPuntaje = 0;
    Tema primerTemaConCategoria = null;
    Categoria primeraCategoria = null;

    for (Tema tema : TEMAS) {
      Optional<Categoria> categoria = buscarCategoria(tema, categorias);
      if (categoria.isEmpty()) {
        continue;
      }
      if (primerTemaConCategoria == null) {
        primerTemaConCategoria = tema;
        primeraCategoria = categoria.get();
      }
      int puntaje = contarCoincidencias(texto, tema.palabrasClave());
      if (puntaje > mejorPuntaje) {
        mejorPuntaje = puntaje;
        mejorTema = tema;
        mejorCategoria = categoria.get();
      }
    }

    if (mejorTema == null) {
      if (primerTemaConCategoria != null) {
        mejorTema = primerTemaConCategoria;
        mejorCategoria = primeraCategoria;
      } else {
        mejorTema = TEMA_GENERICO;
        mejorCategoria = categoriaPorTexto(texto, categorias);
      }
    }

    PrioridadIncidencia prioridad = calcularPrioridad(texto);
    double confianza = calcularConfianza(mejorPuntaje, mejorTema);

    return new SugerenciaIa(
        mejorCategoria,
        prioridad,
        construirResumen(titulo, descripcion),
        mejorTema.causa(),
        mejorTema.recomendacion(),
        mejorTema.pasos(),
        confianza);
  }

  private Optional<Categoria> buscarCategoria(Tema tema, List<Categoria> categorias) {
    for (Categoria categoria : categorias) {
      String nombre = normalizar(categoria.getNombre());
      for (String alias : tema.aliasCategoria()) {
        if (coincide(nombre, alias)) {
          return Optional.of(categoria);
        }
      }
    }
    return Optional.empty();
  }

  private Categoria categoriaPorTexto(String texto, List<Categoria> categorias) {
    return categorias.stream()
        .max(Comparator.comparingInt(categoria -> {
          String nombre = normalizar(categoria.getNombre());
          return contarCoincidencias(texto, palabrasDe(nombre));
        }))
        .orElse(categorias.getFirst());
  }

  private List<String> palabrasDe(String texto) {
    return Arrays.stream(texto.split("\\s+"))
        .filter(palabra -> palabra.length() >= 4)
        .toList();
  }

  private int contarCoincidencias(String texto, List<String> palabrasClave) {
    int total = 0;
    for (String palabra : palabrasClave) {
      if (contiene(texto, palabra)) {
        total++;
      }
    }
    return total;
  }

  private boolean contiene(String texto, String palabra) {
    String clave = normalizar(palabra);
    if (clave.isBlank()) {
      return false;
    }
    if (clave.length() <= 4) {
      return Pattern.compile("\\b" + Pattern.quote(clave) + "\\b").matcher(texto).find();
    }
    return texto.contains(clave);
  }

  private boolean coincide(String nombreCategoria, String alias) {
    String clave = normalizar(alias);
    if (clave.length() <= 4) {
      return Pattern.compile("\\b" + Pattern.quote(clave) + "\\b").matcher(nombreCategoria).find();
    }
    return nombreCategoria.contains(clave);
  }

  private PrioridadIncidencia calcularPrioridad(String texto) {
    if (contieneAlguna(texto, PALABRAS_CRITICAS)) {
      return PrioridadIncidencia.CRITICA;
    }
    if (contieneAlguna(texto, PALABRAS_ALTAS)) {
      return PrioridadIncidencia.ALTA;
    }
    if (contieneAlguna(texto, PALABRAS_BAJAS)) {
      return PrioridadIncidencia.BAJA;
    }
    return PrioridadIncidencia.MEDIA;
  }

  private boolean contieneAlguna(String texto, List<String> palabras) {
    for (String palabra : palabras) {
      if (contiene(texto, palabra) && !estaNegada(texto, palabra)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Evita falsos positivos como "no es urgente" o "sin internet" cuando se
   * evalúan palabras que expresan gravedad. Devuelve true solo si todas las
   * apariciones de la palabra están precedidas por una negación.
   */
  private boolean estaNegada(String texto, String palabra) {
    String clave = normalizar(palabra);
    int indice = texto.indexOf(clave);
    if (indice < 0) {
      return false;
    }
    boolean encontrada = false;
    while (indice >= 0) {
      encontrada = true;
      String antes = texto.substring(Math.max(0, indice - 24), indice);
      boolean negada = antes.endsWith("no ")
          || antes.endsWith("sin ")
          || antes.endsWith("no es ")
          || antes.endsWith("nada de ")
          || antes.endsWith("ni ");
      if (!negada) {
        return false;
      }
      indice = texto.indexOf(clave, indice + clave.length());
    }
    return encontrada;
  }

  private double calcularConfianza(int puntaje, Tema tema) {
    if (tema == TEMA_GENERICO) {
      return 0.3;
    }
    if (puntaje == 0) {
      return 0.4;
    }
    return Math.min(0.88, 0.58 + 0.07 * puntaje);
  }

  private String construirResumen(String titulo, String descripcion) {
    String limpio = descripcion == null ? "" : descripcion.strip().replaceAll("\\s+", " ");
    if (limpio.isBlank()) {
      limpio = titulo == null ? "" : titulo.strip();
    }
    if (limpio.length() <= 240) {
      return limpio;
    }
    return limpio.substring(0, 237) + "...";
  }

  private String normalizar(String valor) {
    if (valor == null) {
      return "";
    }
    String sinAcentos = Normalizer.normalize(valor.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "");
    return sinAcentos.strip();
  }
}
