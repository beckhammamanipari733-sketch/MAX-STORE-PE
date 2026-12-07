
package pe.maxstore.controller;

import pe.maxstore.service.DashboardService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@Controller
public class HomeController {

    private final DashboardService dashboardService;
    @org.springframework.beans.factory.annotation.Autowired private pe.maxstore.service.ReporteService reportes;

    public HomeController(
            DashboardService dashboardService) {

        this.dashboardService = dashboardService;
    }

    @GetMapping({"/", "/dashboard"})
    public String inicio(
            Authentication authentication,
            Model model) {

        // Usuario autenticado

        String username = authentication.getName();

        // Rol del usuario

        String rol = authentication.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority())
                .filter(authority ->
                        authority.startsWith("ROLE_"))
                .map(authority ->
                        authority.substring(5))
                .findFirst()
                .orElse("SIN ROL");

        if (!"ADMINISTRADOR".equals(rol) && !"VENDEDOR".equals(rol)) {
            model.addAttribute("username",username);model.addAttribute("rol",rol);model.addAttribute("titulo","Inicio");model.addAttribute("modulo","dashboard");return "roles/inicio";
        }
        // Obtener indicadores reales

        Map<String, Object> resumen =
                dashboardService.obtenerResumen();

        // Informacion general de la interfaz

        model.addAttribute("username", username);
        model.addAttribute("rol", rol);
        model.addAttribute("titulo", "Panel de control");
        model.addAttribute("modulo", "dashboard");

        // Indicadores del negocio

        model.addAttribute("resumen", resumen);

        var hoy=java.time.LocalDate.now(java.time.ZoneId.of("America/Lima"));var dias=new java.util.ArrayList<java.util.Map<String,Object>>();var ventas=reportes.reporteVentas(hoy.minusDays(6),hoy);var totales=new java.util.ArrayList<java.math.BigDecimal>();for(int i=6;i>=0;i--){var dia=hoy.minusDays(i);totales.add(ventas.stream().filter(v->v.getFechaVenta().toLocalDate().equals(dia)).map(pe.maxstore.model.Venta::getTotal).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add));}var max=totales.stream().max(java.math.BigDecimal::compareTo).orElse(java.math.BigDecimal.ZERO);for(int i=0;i<7;i++){var t=totales.get(i);dias.add(java.util.Map.of("fecha",hoy.minusDays(6-i),"total",t,"porcentaje",max.signum()==0?0:t.multiply(java.math.BigDecimal.valueOf(100)).divide(max,0,java.math.RoundingMode.HALF_UP).intValue()));}model.addAttribute("dias",dias);return "dashboard/dashboard";
    }
}
