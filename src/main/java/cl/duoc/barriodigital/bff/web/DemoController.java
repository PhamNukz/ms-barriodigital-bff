package cl.duoc.barriodigital.bff.web;

import cl.duoc.barriodigital.bff.client.DomainClients;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Pantalla de defensa del examen: reenvia a rabbitadmin y kafkaadmin. Solo Admin. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('Admin')")
public class DemoController {

    private final DomainClients clients;

    public DemoController(DomainClients clients) {
        this.clients = clients;
    }

    @GetMapping("/rabbit/cluster")
    public Object cluster(@AuthenticationPrincipal Jwt jwt) {
        return clients.leerRabbit(jwt.getTokenValue(), "/admin/demo/cluster");
    }

    @PostMapping("/rabbit/publicar")
    public Object publicar(@RequestBody Map<String, Object> body, @AuthenticationPrincipal Jwt jwt) {
        return clients.enviarRabbit(jwt.getTokenValue(), body, "/admin/demo/publicar");
    }

    @GetMapping("/rabbit/dlq/{cola}")
    public Object dlq(@PathVariable String cola, @AuthenticationPrincipal Jwt jwt) {
        return clients.leerRabbit(jwt.getTokenValue(), "/admin/demo/dlq/{cola}", cola);
    }

    /** {cola} es email, crew o certificate; solo se puede vaciar su DLQ, nunca la cola de trabajo. */
    @PostMapping("/rabbit/dlq/{cola}/purgar")
    public Object purgar(@PathVariable String cola, @AuthenticationPrincipal Jwt jwt) {
        return clients.enviarRabbit(jwt.getTokenValue(), null, "/admin/queues/{nombre}/purge", "q.cmd." + cola + ".dlq");
    }

    @GetMapping("/mensajes")
    public Object mensajes(@AuthenticationPrincipal Jwt jwt) {
        return clients.registroMensajes(jwt.getTokenValue());
    }

    @GetMapping("/kafka/cluster")
    public Object kafka(@AuthenticationPrincipal Jwt jwt) {
        return clients.leerKafka(jwt.getTokenValue(), "/admin/cluster");
    }

    @GetMapping("/kafka/topics/{nombre}")
    public Object topico(@PathVariable String nombre, @AuthenticationPrincipal Jwt jwt) {
        return clients.leerKafka(jwt.getTokenValue(), "/admin/topics/{nombre}", nombre);
    }
}
