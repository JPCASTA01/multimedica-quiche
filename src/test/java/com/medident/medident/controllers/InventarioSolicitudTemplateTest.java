package com.medident.medident.controllers;

import com.medident.medident.model.*;
import com.medident.medident.repositories.UsuarioRepository;
import com.medident.medident.services.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.*;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InventarioSolicitudController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = GlobalUserModelAdvice.class))
@AutoConfigureMockMvc(addFilters = false)
@Import(com.medident.medident.config.PublicAssetCacheHeaders.class)
@WithMockUser(username = "inventario")
class InventarioSolicitudTemplateTest {
    @Autowired MockMvc mvc;
    @Autowired org.thymeleaf.spring6.SpringTemplateEngine templateEngine;
    @MockBean InventarioSolicitudService solicitudes;
    @MockBean InventarioHistorialService historial;
    @MockBean UsuarioRepository usuarios;
    MockHttpServletRequestBuilder request(String url, boolean admin) {
        var usuario = new Usuario(); usuario.setRol("ADMIN");
        var clinica = mock(Clinica.class); when(clinica.getId()).thenReturn(1L); usuario.setClinica(clinica);
        when(usuarios.findByUsername("inventario")).thenReturn(Optional.of(usuario));
        return get(url).requestAttr("_csrf", new DefaultCsrfToken("X-CSRF-TOKEN","_csrf","qa-token"))
                .flashAttr("esAdmin",admin).flashAttr("modulosPermitidos",Set.of("INV_ENFERMERIA"))
                .flashAttr("usuarioNombreTopbar","Usuario de prueba");
    }
    @Test void listaRenderizaSolicitudYModalSeguro() throws Exception {
        var s = new InventarioSolicitudService.Detalle(1L,InventarioSolicitud.Tipo.NUEVO_REQUERIMIENTO,
                InventarioSolicitud.Estado.PENDIENTE,HistorialEnvioInventarioDestino.ENFERMERIA,"enfermera",
                "Encargada",null,null,LocalDateTime.now(),null,null,List.of());
        when(solicitudes.listar(any(),eq("general"),eq(1)))
                .thenReturn(new PageImpl<>(List.of(s),PageRequest.of(0,20),1));
        String html = mvc.perform(request("/solicitudes-inventario/general",true)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Solicitud / Requerimiento","enfermera","solDialog","solAccept","solReject");
        export("solicitudes.html",html);
    }
    @ParameterizedTest
    @ValueSource(strings={"enfermeria","sala-operaciones","uso-paciente-interno","carrito-rojo"})
    void historialSecundarioSoloMuestraVerYPaginacion(String scope) throws Exception {
        var row = new InventarioHistorialService.Fila(LocalDateTime.now(),2L,true,2L,"Requerimiento #2","",15,"Encargada",
                HistorialEnvioInventarioDestino.ENFERMERIA,"farmacia",true,true,3L,"NUEVO_REQUERIMIENTO","APROBADA");
        when(historial.listar(any(),eq(scope),eq(1))).thenReturn(new PageImpl<>(Collections.nCopies(25,row),PageRequest.of(0,25),26));
        String html = mvc.perform(request("/solicitudes-inventario/" + scope + "/historial",false)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Nueva Devolución","farmacia","mini-pager","page=2","size=25","Aceptada","Ver solicitud")
                .doesNotContain("class=\"sol-return\"","Ver devolución","Retornar medicamentos","Mis solicitudes","onclick=\"HistorialInv.openEdit","onclick=\"HistorialInv.openDelete");
        export("historial.html",html);
    }
    @Test void listaVaciaSecundariaTieneBotonNuevo() throws Exception {
        when(historial.listar(any(),eq("enfermeria"),eq(1))).thenReturn(Page.empty(PageRequest.of(0,25)));
        String html = mvc.perform(request("/solicitudes-inventario/enfermeria/historial?nuevo=true",false)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("No hay registros para mostrar","Nuevo Requerimiento","SolInv.nueva();").doesNotContain("Mis solicitudes");
        export("nueva.html",html);
    }
    @Test void enlacesAntiguosRedirigenAlHistorialYConservanNuevo() throws Exception {
        mvc.perform(request("/solicitudes-inventario/enfermeria?page=2&nuevo=true",false))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl(
                    "/solicitudes-inventario/enfermeria/historial?page=2&nuevo=true"));
        mvc.perform(request("/solicitudes-inventario/carrito-rojo",false))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl(
                    "/solicitudes-inventario/carrito-rojo/historial?page=1"));
    }
    @Test void historialMuestraEstadosSinRetornarPorFila() throws Exception {
        var rows = List.of(
            new InventarioHistorialService.Fila(LocalDateTime.now(),2L,true,2L,"Requerimiento #2","",15,"Encargada",
                HistorialEnvioInventarioDestino.ENFERMERIA,"farmacia",false,false,3L,"NUEVO_REQUERIMIENTO","APROBADA"),
            new InventarioHistorialService.Fila(LocalDateTime.now(),4L,false,2L,"Solicitud #S-4","",2,"Encargada",
                HistorialEnvioInventarioDestino.ENFERMERIA,"enfermera",false,false,4L,"DEVOLUCION","RECHAZADA"),
            new InventarioHistorialService.Fila(LocalDateTime.now(),5L,false,null,"Solicitud #S-5","",2,"Encargada",
                HistorialEnvioInventarioDestino.ENFERMERIA,"enfermera",false,false,5L,"NUEVO_REQUERIMIENTO","PENDIENTE"));
        when(historial.listar(any(),eq("enfermeria"),eq(1))).thenReturn(new PageImpl<>(rows,PageRequest.of(0,25),3));
        String html = mvc.perform(request("/solicitudes-inventario/enfermeria/historial",false)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Rechazada","Pendiente","Ver rechazo","Devolución · Requerimiento #2")
                .doesNotContain("Retornar medicamentos","class=\"sol-return\"","Mis solicitudes","aria-label=\"Ver devolución\"");
        export("historial-estados.html",html);
    }
    @Test void generalConservaVerDevolucion() {
        var row = new InventarioHistorialService.Fila(LocalDateTime.now(),2L,true,2L,"Requerimiento #2","",15,"Encargada",
                HistorialEnvioInventarioDestino.ENFERMERIA,"farmacia",true,true,3L,"NUEVO_REQUERIMIENTO","APROBADA");
        var context = new org.thymeleaf.context.Context();
        context.setVariables(Map.of("scope", "general", "esAdmin", true, "item", row));
        String html = templateEngine.process("medicamentos/interna-historial", Set.of("div.sol-history-actions"), context);
        assertThat(html).contains("Ver solicitud", "Ver devolución", "SolInv.devoluciones(event, this)")
                .doesNotContain("Retornar medicamentos");
    }

    private void export(String name, String html) throws Exception {
        String head = html.substring(0, html.indexOf("</head>"));
        String body = html.substring(html.indexOf("<body"));
        assertThat(head).contains("/css/inventario-solicitudes.css?v=");
        assertThat(body).doesNotContain("rel=\"stylesheet\"", "<style");
        assertThat(html.split("/css/inventario-solicitudes.css", -1)).hasSize(2);
        Path dir=Path.of("target","solicitudes-qa"); Files.createDirectories(dir);
        Files.writeString(dir.resolve(name),html);
    }

    @Test void nuevaDevolucionRenderizaSinRequerimientoNiReversion() throws Exception {
        var row = new InventarioHistorialService.Fila(LocalDateTime.now(),9L,false,null,"Solicitud #S-9","",3,"Encargada",
                HistorialEnvioInventarioDestino.ENFERMERIA,"enfermera",false,false,9L,"DEVOLUCION","APROBADA");
        when(historial.listar(any(),eq("enfermeria"),eq(1))).thenReturn(new PageImpl<>(List.of(row)));
        String html = mvc.perform(request("/solicitudes-inventario/enfermeria/historial?devolucion=true",false))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Nueva Devolución", "#A66B00", "SolInv.nueva('DEVOLUCION');", "Devolución a Farmacia General")
                .doesNotContain("Requerimiento #null", "Retornar medicamentos", "Ver devolución");
        assertThat(html.indexOf("Nuevo Requerimiento")).isLessThan(html.indexOf("Nueva Devolución"));
        export("devolucion.html", html);
    }
}
