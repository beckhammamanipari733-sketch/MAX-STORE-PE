package pe.maxstore.service;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;
@Service("negocio")
public class NegocioService {
 private final JdbcTemplate db; private final ImagenService imagenes; private final AuditoriaService auditoria;
 @Value("${maxstore.whatsapp.numero:}") private String numero;
 public NegocioService(JdbcTemplate db, ImagenService imagenes, AuditoriaService auditoria){this.db=db;this.imagenes=imagenes;this.auditoria=auditoria;}
 public Map<String,Object> datos(){var m=db.queryForMap("SELECT nombre,ruc,direccion,telefono,whatsapp,logo FROM negocio WHERE id=1"); if(m.get("whatsapp")==null)m.put("whatsapp",numero.matches("[1-9][0-9]{7,14}")?numero:"");return m;}
 @Transactional public void guardar(String nombre,String ruc,String direccion,String telefono,String whatsapp,MultipartFile archivo,String usuario){
 nombre=nombre.trim();ruc=ruc.trim();direccion=direccion.trim();telefono=telefono.trim();whatsapp=whatsapp.trim();
 if(nombre.isBlank()||nombre.length()>100||!ruc.matches("(?:[0-9]{11})?")||direccion.length()>255||!telefono.matches("[0-9+ ()-]{0,25}")||!whatsapp.matches("(?:[1-9][0-9]{7,14})?"))throw new IllegalArgumentException("Revise los datos comerciales");
 String logo=(String)db.queryForObject("SELECT logo FROM negocio WHERE id=1 FOR UPDATE",String.class);
 if(archivo!=null&&!archivo.isEmpty()) {String nuevo=imagenes.guardar(archivo);String anterior=logo;org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){public void afterCompletion(int estado){if(estado==STATUS_COMMITTED&&anterior!=null)imagenes.eliminar(anterior);else if(estado==STATUS_ROLLED_BACK)imagenes.eliminar(nuevo);}});logo=nuevo;}
 db.update("UPDATE negocio SET nombre=?,ruc=?,direccion=?,telefono=?,whatsapp=?,logo=? WHERE id=1",nombre,ruc,direccion,telefono,whatsapp,logo);
 auditoria.registrar(db.queryForObject("SELECT id_usuario FROM usuarios WHERE username=?",Integer.class,usuario),"CONFIGURAR","NEGOCIO",1,"Actualizacion de datos comerciales");
 }
 public int pendientes(){return db.queryForObject("SELECT COUNT(*) FROM pedidos WHERE estado='PENDIENTE'",Integer.class);}
}
