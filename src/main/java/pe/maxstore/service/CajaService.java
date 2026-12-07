package pe.maxstore.service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
public class CajaService {
 @PersistenceContext private EntityManager em;
 private void lock(Integer u) {
   em.createNativeQuery("SELECT id_usuario FROM usuarios WHERE id_usuario=?1 AND activo=1 FOR UPDATE").setParameter(1,u).getSingleResult();
 }
 private BigDecimal money(BigDecimal x) {
   if(x==null || x.signum()<0 || x.scale()>2 || x.compareTo(new BigDecimal("9999999999.99"))>0) throw new IllegalArgumentException("Importe inválido");
   return x;
 }
 private Number active(Integer u) {
   List<?> rows=em.createNativeQuery("SELECT id_caja FROM cajas WHERE id_usuario=?1 AND cierre IS NULL").setParameter(1,u).getResultList();
   return rows.isEmpty()?null:(Number)rows.get(0);
 }
 @Transactional
 public void abrir(Integer u, BigDecimal inicial) {
   lock(u); money(inicial);
   if(active(u)!=null) throw new IllegalArgumentException("Ya tienes una caja abierta");
   em.createNativeQuery("INSERT INTO cajas(id_usuario,inicial,apertura) VALUES(?1,?2,NOW())").setParameter(1,u).setParameter(2,inicial).executeUpdate();
 }
 @Transactional
 public void cobrar(Integer u,Integer venta,String metodo,BigDecimal total,BigDecimal recibido) {
   lock(u); Number id=active(u);
   if(id==null) throw new IllegalArgumentException("Abre tu caja antes de vender");
   BigDecimal pago="EFECTIVO".equals(metodo)?money(recibido):total;
   if(pago.compareTo(total)<0) throw new IllegalArgumentException("Efectivo insuficiente");
   em.createNativeQuery("INSERT INTO caja_cobros(id_caja,id_venta,metodo,total,recibido,vuelto) VALUES(?1,?2,?3,?4,?5,?6)")
     .setParameter(1,id).setParameter(2,venta).setParameter(3,metodo).setParameter(4,total).setParameter(5,pago).setParameter(6,pago.subtract(total)).executeUpdate();
 }
 private static final String QUERY="SELECT c.id_caja,c.apertura,c.cierre,c.inicial,COALESCE(SUM(CASE WHEN p.metodo='EFECTIVO' THEN p.total-COALESCE((SELECT SUM(r.importe) FROM devoluciones r JOIN detalle_ventas d ON d.id_detalle_venta=r.id_detalle_venta WHERE d.id_venta=p.id_venta),0) ELSE 0 END),0),COALESCE(SUM(CASE WHEN p.metodo='YAPE' THEN p.total-COALESCE((SELECT SUM(r.importe) FROM devoluciones r JOIN detalle_ventas d ON d.id_detalle_venta=r.id_detalle_venta WHERE d.id_venta=p.id_venta),0) ELSE 0 END),0),c.contado,c.diferencia FROM cajas c LEFT JOIN caja_cobros p ON p.id_caja=c.id_caja WHERE c.id_usuario=?1 GROUP BY c.id_caja,c.apertura,c.cierre,c.inicial,c.contado,c.diferencia ORDER BY c.id_caja DESC";
 @Transactional(readOnly=true)
 public List<Map<String,Object>> historial(Integer u) {
   List<?> rows=em.createNativeQuery(QUERY).setParameter(1,u).getResultList();
   return rows.stream().map(o->{
     Object[] a=(Object[])o; Map<String,Object> m=new LinkedHashMap<>();
     String[] keys={"id","apertura","cierre","inicial","efectivo","yape","contado","diferencia"};
     for(int i=0;i<keys.length;i++)m.put(keys[i],a[i]);
     m.put("esperado",new BigDecimal(a[3].toString()).add(new BigDecimal(a[4].toString())));
     return m;
   }).toList();
 }
 @Transactional
 public void cerrar(Integer u,BigDecimal contado) {
   lock(u); money(contado); Number id=active(u);
   if(id==null) throw new IllegalArgumentException("No tienes caja abierta");
   BigDecimal esperado=(BigDecimal)historial(u).get(0).get("esperado");
   em.createNativeQuery("UPDATE cajas SET cierre=NOW(),contado=?1,diferencia=?2 WHERE id_caja=?3").setParameter(1,contado).setParameter(2,contado.subtract(esperado)).setParameter(3,id).executeUpdate();
 }
}
