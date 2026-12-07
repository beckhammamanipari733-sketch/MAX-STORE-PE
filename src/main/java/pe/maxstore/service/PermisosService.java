package pe.maxstore.service;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service("permisos")
public class PermisosService {
 public static final List<String> MODULOS=List.of("PRODUCTOS","GESTION_PRODUCTOS","INVENTARIO","ENTRADAS","COMPRAS","VENTAS","CAJA","CLIENTES","PEDIDOS","COTIZACIONES");
 private final JdbcTemplate db; private final AuditoriaService auditoria;
 public PermisosService(JdbcTemplate db,AuditoriaService auditoria){this.db=db;this.auditoria=auditoria;}
 public boolean permite(String permiso){return permite(SecurityContextHolder.getContext().getAuthentication(),permiso);}
 public boolean permite(Authentication a,String permiso){if(a==null||!a.isAuthenticated())return false;return db.queryForObject("SELECT COUNT(*) FROM usuarios u JOIN roles r ON r.id_rol=u.id_rol LEFT JOIN rol_permisos p ON p.id_rol=r.id_rol AND p.permiso=? AND p.habilitado=1 WHERE u.username=? AND u.activo=1 AND (r.nombre='ADMINISTRADOR' OR p.id_rol IS NOT NULL OR ?='INICIO')",Integer.class,permiso,a.getName(),permiso)>0;}
 public List<Map<String,Object>> roles(){return db.queryForList("SELECT id_rol,nombre,descripcion FROM roles ORDER BY nombre");}
 public List<String> asignados(int id){return db.queryForList("SELECT permiso FROM rol_permisos WHERE id_rol=? AND habilitado=1",String.class,id);}
 @Transactional public void guardar(Integer id,String nombre,String descripcion,List<String> seleccion,String usuario){
 nombre=nombre.trim().toUpperCase(Locale.ROOT);if(!nombre.matches("[A-Z][A-Z0-9_]{2,49}")||nombre.equals("ADMINISTRADOR")||descripcion.length()>255||!MODULOS.containsAll(seleccion))throw new IllegalArgumentException("Datos de rol invalidos");
 if(id==null){db.update("INSERT INTO roles(nombre,descripcion) VALUES (?,?)",nombre,descripcion);id=db.queryForObject("SELECT id_rol FROM roles WHERE nombre=?",Integer.class,nombre);}else{String actual=db.queryForObject("SELECT nombre FROM roles WHERE id_rol=? FOR UPDATE",String.class,id);if(actual.equals("ADMINISTRADOR"))throw new IllegalArgumentException("Rol protegido");db.update("UPDATE roles SET descripcion=? WHERE id_rol=?",descripcion,id);}
 Set<String> elegidos=new HashSet<>(seleccion);if(elegidos.contains("GESTION_PRODUCTOS"))elegidos.add("PRODUCTOS");if(elegidos.contains("ENTRADAS"))elegidos.add("INVENTARIO");if(elegidos.contains("VENTAS"))elegidos.add("CAJA");
 for(String permiso:MODULOS)db.update("INSERT INTO rol_permisos(id_rol,permiso,habilitado) VALUES (?,?,?) ON DUPLICATE KEY UPDATE habilitado=VALUES(habilitado)",id,permiso,elegidos.contains(permiso));
 auditoria.registrar(db.queryForObject("SELECT id_usuario FROM usuarios WHERE username=?",Integer.class,usuario),"CONFIGURAR","ROLES",id,"Permisos: "+String.join(", ",elegidos));
 }
}
