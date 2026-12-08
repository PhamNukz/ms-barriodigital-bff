package cl.duoc.barriodigital.bff.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Clientes hacia los microservicios de dominio; reenvian el bearer del usuario. */
@Component
public class DomainClients {

    private final RestClient requests;
    private final RestClient catalog;
    private final RestClient audit;
    private final RestClient report;
    private final RestClient rabbitadmin;
    private final RestClient kafkaadmin;
    private final RestClient notify;

    public DomainClients(@Value("${barriodigital.requests.base-url}") String requestsUrl,
                         @Value("${barriodigital.catalog.base-url}") String catalogUrl,
                         @Value("${barriodigital.audit.base-url}") String auditUrl,
                         @Value("${barriodigital.report.base-url}") String reportUrl,
                         @Value("${barriodigital.rabbitadmin.base-url}") String rabbitadminUrl,
                         @Value("${barriodigital.kafkaadmin.base-url}") String kafkaadminUrl,
                         @Value("${barriodigital.notify.base-url}") String notifyUrl) {
        this.requests = clientePara(requestsUrl);
        this.catalog = clientePara(catalogUrl);
        this.audit = clientePara(auditUrl);
        this.report = clientePara(reportUrl);
        this.rabbitadmin = clientePara(rabbitadminUrl);
        this.kafkaadmin = clientePara(kafkaadminUrl);
        this.notify = clientePara(notifyUrl);
    }

    /**
     * Timeouts acotados: sin esto, un microservicio colgado dejaba la peticion
     * del usuario esperando indefinidamente (el API Gateway corta a los 30s).
     */
    private static RestClient clientePara(String baseUrl) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(3))
                .withReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(ClientHttpRequestFactories.get(settings))
                .build();
    }

    /**
     * Nombres y valores van como variables de la plantilla para que se codifiquen enteros: pegados
     * como texto, un "+" llegaba como espacio, un "&" partia el filtro y un "{" daba 500.
     */
    static Function<UriBuilder, URI> conFiltros(String path, Map<String, String> filtros) {
        return builder -> {
            builder.path(path);
            List<String> variables = new ArrayList<>();
            filtros.forEach((nombre, valor) -> {
                builder.queryParam("{n" + variables.size() + "}", "{v" + variables.size() + "}");
                variables.add(nombre);
                variables.add(valor);
            });
            return builder.build(variables.toArray());
        };
    }

    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<Map<String, Object>> ONE =
            new ParameterizedTypeReference<>() {};

    // ---- requests ----
    public List<Map<String, Object>> listarRequests(Map<String, String> filtros, String bearer) {
        return requests.get().uri(conFiltros("/requests", filtros))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    public Map<String, Object> obtenerRequest(Long id, String bearer) {
        return requests.get().uri("/requests/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(ONE);
    }

    public List<Map<String, Object>> cuposDeHoy(String bearer) {
        return requests.get().uri("/requests/cupos")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    public Map<String, Object> crearRequest(Object body, String bearer) {
        return requests.post().uri("/requests")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).body(body).retrieve().body(ONE);
    }

    public Map<String, Object> cambiarEstadoRequest(Long id, Object body, String bearer) {
        return requests.put().uri("/requests/{id}/status", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).body(body).retrieve().body(ONE);
    }

    public List<Map<String, Object>> seguimiento(Long id, String bearer) {
        return requests.get().uri("/requests/{id}/seguimiento", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    public List<Map<String, Object>> planificarPaso(Long id, String estado, Object body, String bearer) {
        return requests.put().uri("/requests/{id}/seguimiento/{estado}", id, estado)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).body(body).retrieve().body(LIST);
    }

    /** Subrutas de accion de un tramite (responsable, visita, visita/respuesta, en-camino); body puede ser null. */
    public Map<String, Object> accionRequest(HttpMethod metodo, Long id, String accion, Object body, String bearer) {
        var spec = requests.method(metodo).uri("/requests/{id}/" + accion, id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer);
        if (body != null) spec.body(body);
        return spec.retrieve().body(ONE);
    }

    /** Papelera: el motivo va en la query; la plantilla de la URI lo codifica (espacios, tildes). */
    public Map<String, Object> eliminarRequest(Long id, String motivo, String bearer) {
        return requests.delete().uri("/requests/{id}?motivo={motivo}", id, motivo == null ? "" : motivo)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(ONE);
    }

    public Map<String, Object> reglas(String bearer) {
        return requests.get().uri("/requests/reglas")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(ONE);
    }

    public Map<String, Object> cambiarReglas(Object body, String bearer) {
        return requests.put().uri("/requests/reglas")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).body(body).retrieve().body(ONE);
    }

    // ---- catalog ----
    public List<Map<String, Object>> listarCatalogo(String bearer) {
        return catalog.get().uri("/catalog/procedures")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    public Map<String, Object> crearTipoTramite(Object body, String bearer) {
        return catalog.post().uri("/catalog/procedures")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).body(body).retrieve().body(ONE);
    }

    public Map<String, Object> actualizarTipoTramite(Long id, Object body, String bearer) {
        return catalog.put().uri("/catalog/procedures/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).body(body).retrieve().body(ONE);
    }

    // ---- audit / report (solo lectura; los filtros se reenvian) ----
    public List<Map<String, Object>> acciones(Map<String, String> filtros, String bearer) {
        return audit.get().uri(conFiltros("/audit/acciones", filtros))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    public List<Map<String, Object>> timeline(Map<String, String> filtros, String bearer) {
        return audit.get().uri(conFiltros("/audit/timeline", filtros))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    public Map<String, Object> kpis(Map<String, String> filtros, String bearer) {
        return report.get().uri(conFiltros("/report/kpis", filtros))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(ONE);
    }

    public List<Map<String, Object>> topProcedures(Map<String, String> filtros, String bearer) {
        return report.get().uri(conFiltros("/report/top-procedures", filtros))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }

    // ---- defensa del examen: respuestas tal cual de rabbitadmin y kafkaadmin ----
    public Object leerRabbit(String bearer, String path, Object... variables) {
        return rabbitadmin.get().uri(path, variables)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(Object.class);
    }

    public Object enviarRabbit(String bearer, Object body, String path, Object... variables) {
        var spec = rabbitadmin.post().uri(path, variables).header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer);
        if (body != null) spec.body(body);
        return spec.retrieve().body(Object.class);
    }

    /** Recorrido de cada comando consumido, del mas nuevo al mas viejo. */
    public Object registroMensajes(String bearer) {
        return notify.get().uri("/admin/registro")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(Object.class);
    }

    public Object leerKafka(String bearer, String path, Object... variables) {
        return kafkaadmin.get().uri(path, variables)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(Object.class);
    }

    // ---- rabbitadmin (mensajes y consumidores de cada cola) ----
    public List<Map<String, Object>> colas(String bearer) {
        return rabbitadmin.get().uri("/admin/queues")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer).retrieve().body(LIST);
    }
}
