package cl.duoc.barriodigital.bff.client;

import org.junit.jupiter.api.Test;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DomainClientsTest {

    @Test
    void los_filtros_se_codifican_enteros() {
        Map<String, String> filtros = new LinkedHashMap<>();
        filtros.put("persona", "ana+1@duocuc.cl");
        filtros.put("x", "{a}&b=2");

        URI uri = DomainClients.conFiltros("/audit/timeline", filtros)
                .apply(new DefaultUriBuilderFactory("http://audit:8083").builder());

        assertEquals("persona=ana%2B1%40duocuc.cl&x=%7Ba%7D%26b%3D2", uri.getRawQuery());
        assertEquals("/audit/timeline", uri.getPath());
    }
}
