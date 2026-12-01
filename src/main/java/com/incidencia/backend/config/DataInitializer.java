package com.incidencia.backend.config;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.categoria.repository.CategoriaRepository;
import com.incidencia.backend.usuario.entity.Rol;
import com.incidencia.backend.usuario.entity.Usuario;
import com.incidencia.backend.usuario.repository.RolRepository;
import com.incidencia.backend.usuario.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Garantiza que una base de datos nueva tenga los roles, las categorías y las
 * cuentas mínimas para operar la aplicación (administrador, técnico de ejemplo
 * y cuenta de servicio del bot RPA).
 *
 * <p>Las contraseñas se pueden sobrescribir con variables de entorno. En un
 * entorno real deben cambiarse después del primer arranque.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

  private final RolRepository rolRepository;
  private final CategoriaRepository categoriaRepository;
  private final UsuarioRepository usuarioRepository;
  private final PasswordEncoder passwordEncoder;

  @Value("${app.seed.enabled:true}")
  private boolean seedEnabled;

  @Value("${app.seed.admin.username:admin}")
  private String adminUsername;

  @Value("${app.seed.admin.password:Admin123*}")
  private String adminPassword;

  @Value("${app.seed.admin.email:admin@incidencias.local}")
  private String adminEmail;

  @Value("${app.seed.tecnico.username:tecnico}")
  private String tecnicoUsername;

  @Value("${app.seed.tecnico.password:Tecnico123*}")
  private String tecnicoPassword;

  @Value("${app.seed.tecnico.email:tecnico@incidencias.local}")
  private String tecnicoEmail;

  @Value("${app.seed.bot.username:bot.rpa}")
  private String botUsername;

  @Value("${app.seed.bot.password:Bot123*}")
  private String botPassword;

  @Value("${app.seed.bot.email:bot@incidencias.local}")
  private String botEmail;

  @Override
  @Transactional
  public void run(String... args) {
    if (!seedEnabled) {
      log.info("Seed inicial deshabilitado (app.seed.enabled=false).");
      return;
    }

    Rol empleado = asegurarRol("EMPLEADO",
        "Registra incidencias y consulta el estado de sus solicitudes");
    Rol tecnico = asegurarRol("TECNICO",
        "Atiende incidencias, cambia estados y registra diagnósticos");
    Rol admin = asegurarRol("ADMIN",
        "Administra usuarios, categorías, asignaciones y clasificación de la IA");
    Rol bot = asegurarRol("BOT",
        "Cuenta de servicio para el bot de automatización RPA");

    asegurarCategorias();

    boolean creados = false;
    creados |= crearUsuarioSiNoExiste(adminUsername, adminPassword,
        "Administrador del sistema", adminEmail, admin);
    creados |= crearUsuarioSiNoExiste(tecnicoUsername, tecnicoPassword,
        "Técnico de soporte", tecnicoEmail, tecnico);
    creados |= crearUsuarioSiNoExiste(botUsername, botPassword,
        "Bot RPA", botEmail, bot);

    if (creados) {
      log.warn("Se crearon cuentas iniciales con contraseñas por defecto. "
          + "Cámbielas antes de usar el sistema en producción.");
    }
    log.info("Datos iniciales verificados (roles, categorías y cuentas base).");
  }

  private Rol asegurarRol(String nombre, String descripcion) {
    return rolRepository.findByNombre(nombre).orElseGet(() -> {
      Rol rol = new Rol();
      rol.setNombre(nombre);
      rol.setDescripcion(descripcion);
      log.info("Creando rol {}", nombre);
      return rolRepository.save(rol);
    });
  }

  private void asegurarCategorias() {
    List<String[]> categorias = List.of(
        new String[] { "Red y conectividad",
            "Internet, wifi, VPN, DNS, cableado y equipos de red" },
        new String[] { "Hardware y equipos",
            "Computadoras, laptops, monitores, periféricos y mantenimiento" },
        new String[] { "Software y aplicaciones",
            "Errores de aplicaciones, instalación, licencias y rendimiento" },
        new String[] { "Accesos y credenciales",
            "Contraseñas, bloqueo de cuentas, permisos y autenticación" },
        new String[] { "Correo electrónico",
            "Buzones, envío/recepción, adjuntos y configuración de correo" },
        new String[] { "Impresoras",
            "Impresión, escaneo, consumibles y controladores" },
        new String[] { "Seguridad informática",
            "Malware, phishing, accesos no autorizados y fuga de datos" },
        new String[] { "Servidores e infraestructura",
            "Servidores, bases de datos, respaldos y servicios en la nube" });

    for (String[] datos : categorias) {
      if (!categoriaRepository.existsByNombreIgnoreCase(datos[0])) {
        Categoria categoria = new Categoria();
        categoria.setNombre(datos[0]);
        categoria.setDescripcion(datos[1]);
        categoria.setActivo(true);
        categoriaRepository.save(categoria);
        log.info("Creando categoría {}", datos[0]);
      }
    }
  }

  private boolean crearUsuarioSiNoExiste(
      String username,
      String password,
      String nombre,
      String correo,
      Rol rol) {

    if (usuarioRepository.existsByUsername(username)) {
      return false;
    }

    Usuario usuario = new Usuario();
    usuario.setNombre(nombre);
    usuario.setUsername(username);
    usuario.setCorreo(correo.toLowerCase());
    usuario.setPasswordHash(passwordEncoder.encode(password));
    usuario.setRol(rol);
    usuario.setActivo(true);
    usuarioRepository.save(usuario);

    log.info("Creando usuario inicial '{}' con rol {}", username, rol.getNombre());
    return true;
  }
}
