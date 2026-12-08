package cl.duoc.barriodigital.bff.web;

import cl.duoc.barriodigital.bff.client.DomainClients;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Solo lectura: timeline de auditoria (Admin/Auditor/Funcionario), KPIs y colas (Admin). Reenvia filtros tal cual. */
@RestController
@RequestMapping("/api")
public class InsightsController {

    private final DomainClients clients;

    public InsightsController(DomainClients clients) {
        this.clients = clients;
    }

    /** Funcionario incluido: revisa el historial del vecino que esta atendiendo. */
    @GetMapping("/audit/timeline")
    @PreAuthorize("hasAnyRole('Admin','Auditor','Funcionario')")
    public List<Map<String, Object>> timeline(@RequestParam Map<String, String> filtros, @AuthenticationPrincipal Jwt jwt) {
        return clients.timeline(filtros, jwt.getTokenValue());
    }

    /** Lo que hizo cada persona sin cambiar el estado: papelera, visibilidad, visitas, reglas... */
    @GetMapping("/audit/acciones")
    @PreAuthorize("hasAnyRole('Admin','Auditor','Funcionario')")
    public List<Map<String, Object>> acciones(@RequestParam Map<String, String> filtros, @AuthenticationPrincipal Jwt jwt) {
        return clients.acciones(filtros, jwt.getTokenValue());
    }

    @GetMapping("/report/kpis")
    @PreAuthorize("hasRole('Admin')")
    public Map<String, Object> kpis(@RequestParam Map<String, String> filtros, @AuthenticationPrincipal Jwt jwt) {
        return clients.kpis(filtros, jwt.getTokenValue());
    }

    @GetMapping("/report/top-procedures")
    @PreAuthorize("hasRole('Admin')")
    public List<Map<String, Object>> topProcedures(@RequestParam Map<String, String> filtros, @AuthenticationPrincipal Jwt jwt) {
        return clients.topProcedures(filtros, jwt.getTokenValue());
    }

    /** Estado en vivo de las colas de RabbitMQ, para el panel del Admin. */
    @GetMapping("/admin/queues")
    @PreAuthorize("hasRole('Admin')")
    public List<Map<String, Object>> colas(@AuthenticationPrincipal Jwt jwt) {
        return clients.colas(jwt.getTokenValue());
    }
}
