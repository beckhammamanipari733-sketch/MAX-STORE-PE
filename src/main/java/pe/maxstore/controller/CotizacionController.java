package pe.maxstore.controller;
import pe.maxstore.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.math.BigDecimal;
@Controller @RequestMapping("/cotizaciones")
public class CotizacionController {
 private final ProductoService productos;
 public CotizacionController(ProductoService productos){this.productos=productos;}
 private void base(Model m,Authentication a){m.addAttribute("username",a.getName());m.addAttribute("rol",a.getAuthorities().iterator().next().getAuthority().replace("ROLE_",""));m.addAttribute("titulo","Cotizaciones");m.addAttribute("modulo","cotizaciones");}
 @GetMapping public String inicio(Model m,Authentication a){base(m,a);return "cotizaciones/formulario";}
 @PostMapping public String generar(@RequestParam List<Integer> idProducto,@RequestParam List<Integer> cantidad,@RequestParam(defaultValue="") String cliente,Model m,Authentication a){base(m,a);try{if(idProducto.size()!=cantidad.size()||idProducto.isEmpty()||idProducto.size()>100||cliente.length()>200)throw new IllegalArgumentException("Datos inválidos");Map<Integer,Integer> agrupados=new TreeMap<>();for(int i=0;i<idProducto.size();i++){int n=cantidad.get(i);if(n<=0||n>100000)throw new IllegalArgumentException("Cantidad inválida");agrupados.merge(idProducto.get(i),n,Math::addExact);}List<Map<String,Object>> filas=new ArrayList<>();BigDecimal total=BigDecimal.ZERO;for(var e:agrupados.entrySet()){var p=productos.buscarPorIdConCategoria(e.getKey());if(!p.isActivo()||!p.getCategoria().isActivo())throw new IllegalArgumentException("Producto inactivo");var precio=p.precioParaCantidad(e.getValue());var subtotal=precio.multiply(BigDecimal.valueOf(e.getValue()));total=total.add(subtotal);filas.add(Map.of("codigo",p.getCodigo(),"nombre",p.getNombre(),"cantidad",e.getValue(),"precio",precio,"subtotal",subtotal));}m.addAttribute("filas",filas);m.addAttribute("total",total);m.addAttribute("cliente",cliente);m.addAttribute("fecha",java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")));return "cotizaciones/resultado";}catch(IllegalArgumentException|ArithmeticException ex){m.addAttribute("mensajeError",ex.getMessage());return "cotizaciones/formulario";}}
}
