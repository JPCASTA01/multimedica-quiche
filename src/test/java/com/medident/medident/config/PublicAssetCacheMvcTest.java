package com.medident.medident.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(PublicAssetCacheMvcTest.Config.class)
@WebAppConfiguration
class PublicAssetCacheMvcTest {
    @Autowired WebApplicationContext context;
    private MockMvc mvc;
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, ReadinessRoute.class})
    static class Config implements WebMvcConfigurer {
        @Bean ApplicationAvailability availability() {
            return org.mockito.Mockito.mock(ApplicationAvailability.class);
        }
        @Bean PublicAssetCacheHeaders publicAssets() { return new PublicAssetCacheHeaders(); }
        @Bean TestController testController() { return new TestController(); }
        @Bean com.medident.medident.services.UserDetailsServiceImpl users() {
            return org.mockito.Mockito.mock(com.medident.medident.services.UserDetailsServiceImpl.class);
        }
        @Bean com.medident.medident.repositories.UsuarioRepository repository() {
            return org.mockito.Mockito.mock(com.medident.medident.repositories.UsuarioRepository.class);
        }
        @Bean com.medident.medident.services.RegistroActividadService activity() {
            return org.mockito.Mockito.mock(com.medident.medident.services.RegistroActividadService.class);
        }
        @Bean com.medident.medident.services.LoginRateLimitService loginLimits() {
            return org.mockito.Mockito.mock(com.medident.medident.services.LoginRateLimitService.class);
        }
        @Bean com.medident.medident.services.ApiRateLimitService apiLimits() {
            return org.mockito.Mockito.mock(com.medident.medident.services.ApiRateLimitService.class);
        }
        @Override public void addResourceHandlers(ResourceHandlerRegistry registry) {
            registry.addResourceHandler("/css/**").addResourceLocations("classpath:/static/css/");
            registry.addResourceHandler("/js/**").addResourceLocations("classpath:/static/js/");
            registry.addResourceHandler("/img/**").addResourceLocations("classpath:/static/img/");
        }
        @Bean SpringResourceTemplateResolver templates() {
            var resolver = new SpringResourceTemplateResolver();
            resolver.setPrefix("classpath:/templates/");
            resolver.setSuffix(".html");
            resolver.setCharacterEncoding("UTF-8");
            return resolver;
        }
        @Bean SpringTemplateEngine engine() {
            var engine = new SpringTemplateEngine();
            engine.setTemplateResolver(templates());
            return engine;
        }
        @Bean ThymeleafViewResolver views() {
            var resolver = new ThymeleafViewResolver();
            resolver.setTemplateEngine(engine());
            resolver.setCharacterEncoding("UTF-8");
            return resolver;
        }
    }
    @Controller static class TestController {
        @GetMapping("/login") String login() { return "login"; }
        @GetMapping({"/private", "/admin"}) @ResponseBody String secret() { return "synthetic"; }
    }

    @Test void readinessUsesTheSecurityChainAndNeverCreatesASession() throws Exception {
        var availability = context.getBean(ApplicationAvailability.class);
        for (var state : ReadinessState.values()) {
            org.mockito.Mockito.when(availability.getReadinessState()).thenReturn(state);
            var result = mvc.perform(get("/health/ready"))
                    .andExpect(status().is(state == ReadinessState.ACCEPTING_TRAFFIC ? 204 : 503))
                    .andExpect(header().doesNotExist("Set-Cookie"))
                    .andExpect(content().string(""))
                    .andReturn();
            assertThat(result.getRequest().getSession(false)).isNull();
        }
        mvc.perform(get("/health/ready/private")).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test void actualResourceHandlerDeliversCacheAnd304WithNoBody() throws Exception {
        String version = PublicAssetCacheHeaders.VERSION;
        var first = mvc.perform(get("/css/app.css").param("v", version))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "public, max-age=86400"))
                .andReturn().getResponse();
        assertThat(first.getContentAsByteArray()).isNotEmpty();
        mvc.perform(get("/css/app.css").param("v", version)
                        .header("If-Modified-Since", first.getHeader("Last-Modified")))
                .andExpect(status().isNotModified())
                .andExpect(header().string("Cache-Control", "public, max-age=86400"))
                .andExpect(content().string(""));
        mvc.perform(get("/css/app.css")).andExpect(header().string("Cache-Control", "no-cache"));
        mvc.perform(get("/css/app.css").param("v", "old"))
                .andExpect(header().string("Cache-Control", "no-cache"));
        mvc.perform(head("/js/app.js").param("v", version))
                .andExpect(header().string("Cache-Control", "public, max-age=86400"));
    }

    @Test void privateDeniedCsrfErrorsAndMissingAssetsNeverCache() throws Exception {
        mvc.perform(get("/private")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/private").with(user("synthetic")))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/usuarios").with(user("synthetic").roles("USER")))
                .andExpect(redirectedUrl("/acceso-denegado")).andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(post("/private").with(user("synthetic")))
                .andExpect(redirectedUrl("/login?error")).andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/img/missing.webp").param("v", PublicAssetCacheHeaders.VERSION))
                .andExpect(status().isNotFound()).andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(post("/logout").with(user("synthetic")).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test void extractedAssetsArePublicOnlyWithTheCurrentVersion() throws Exception {
        for (String path : PublicAssetCacheHeaders.PUBLIC_PATHS) {
            mvc.perform(get(path).param("v", PublicAssetCacheHeaders.VERSION))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "public, max-age=86400"));
        }
        mvc.perform(get("/css/pages/medicamentos/interna-historial.css").param("v", "old"))
                .andExpect(header().string("Cache-Control", "no-cache"));
        mvc.perform(get("/js/pages/not-reviewed.js").param("v", PublicAssetCacheHeaders.VERSION))
                .andExpect(status().isNotFound()).andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test void realLoginTemplateUsesOneVersionForCssJsAndLogos() throws Exception {
        var response = mvc.perform(get("/login"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse();
        String html = response.getContentAsString();
        for (String path : java.util.List.of("/css/app.css", "/js/app.js",
                "/img/Logo-Icono.webp", "/img/logo-multimedica-index.webp")) {
            assertThat(html).contains(path + "?v=" + PublicAssetCacheHeaders.VERSION);
        }
    }
}
