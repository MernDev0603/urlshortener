package com.example.urlshortener.web;

import com.example.urlshortener.application.AliasAlreadyTakenException;
import com.example.urlshortener.application.ShortUrlService;
import com.example.urlshortener.config.AppProperties;
import com.example.urlshortener.domain.Alias;
import com.example.urlshortener.domain.FullUrl;
import com.example.urlshortener.persistence.ShortUrlEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UrlController.class)
@Import(UrlControllerTest.TestConfig.class)
class UrlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShortUrlService service;

    @TestConfiguration
    static class TestConfig {
        @Bean
        AppProperties appProperties() {
            return new AppProperties("http://localhost:8080", List.of("*"));
        }
    }

    // ---- POST /shorten ----------------------------------------------------

    @Test
    void shortenWithCustomAliasReturns201AndShortUrl() throws Exception {
        when(service.shorten(eq(FullUrl.of("https://example.com")), eq(Optional.of(Alias.of("my-alias")))))
                .thenReturn(new ShortUrlEntity(1L, "my-alias", "https://example.com"));

        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"https://example.com","customAlias":"my-alias"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/my-alias"));
    }

    @Test
    void shortenWithoutCustomAliasUsesGeneratedAlias() throws Exception {
        when(service.shorten(eq(FullUrl.of("https://example.com")), eq(Optional.empty())))
                .thenReturn(new ShortUrlEntity(1L, "ab12CD", "https://example.com"));

        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"https://example.com"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/ab12CD"));
    }

    @Test
    void shortenReturns400WhenFullUrlIsMissing() throws Exception {
        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(service, never()).shorten(any(), any());
    }

    @Test
    void shortenReturns400WhenFullUrlIsBlank() throws Exception {
        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"   "}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shortenReturns400WhenFullUrlIsInvalid() throws Exception {
        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"ftp://example.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("http")));
    }

    @Test
    void shortenReturns400WhenCustomAliasIsInvalid() throws Exception {
        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"https://example.com","customAlias":"not valid!"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shortenReturns400WhenCustomAliasAlreadyTaken() throws Exception {
        when(service.shorten(any(), any()))
                .thenThrow(new AliasAlreadyTakenException(Alias.of("taken")));

        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"https://example.com","customAlias":"taken"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("taken")));
    }

    @Test
    void shortenTreatsBlankCustomAliasAsAbsent() throws Exception {
        when(service.shorten(eq(FullUrl.of("https://example.com")), eq(Optional.empty())))
                .thenReturn(new ShortUrlEntity(1L, "rand", "https://example.com"));

        mockMvc.perform(post("/shorten")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullUrl":"https://example.com","customAlias":"   "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/rand"));
    }

    // ---- GET /{alias} -----------------------------------------------------

    @Test
    void redirectsToFullUrlWhenAliasFound() throws Exception {
        when(service.findByAlias(Alias.of("hello")))
                .thenReturn(Optional.of(new ShortUrlEntity(1L, "hello", "https://example.com/foo")));

        mockMvc.perform(get("/hello"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/foo"));
    }

    @Test
    void returns404WhenAliasNotFoundOnRedirect() throws Exception {
        when(service.findByAlias(Alias.of("missing"))).thenReturn(Optional.empty());

        mockMvc.perform(get("/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returns400WhenRedirectAliasIsInvalidShape() throws Exception {
        mockMvc.perform(get("/has space"))
                .andExpect(status().isBadRequest());
    }

    // ---- DELETE /{alias} --------------------------------------------------

    @Test
    void deleteReturns204WhenAliasDeleted() throws Exception {
        when(service.deleteByAlias(Alias.of("doomed"))).thenReturn(true);

        mockMvc.perform(delete("/doomed"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns404WhenAliasNotFound() throws Exception {
        when(service.deleteByAlias(Alias.of("ghost"))).thenReturn(false);

        mockMvc.perform(delete("/ghost"))
                .andExpect(status().isNotFound());
    }

    // ---- GET /urls --------------------------------------------------------

    @Test
    void listsAllShortenedUrlsWithBuiltShortUrl() throws Exception {
        when(service.findAll()).thenReturn(List.of(
                new ShortUrlEntity(1L, "first", "https://first.com"),
                new ShortUrlEntity(2L, "second", "https://second.com")
        ));

        mockMvc.perform(get("/urls"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].alias").value("first"))
                .andExpect(jsonPath("$[0].fullUrl").value("https://first.com"))
                .andExpect(jsonPath("$[0].shortUrl").value("http://localhost:8080/first"))
                .andExpect(jsonPath("$[1].alias").value("second"))
                .andExpect(jsonPath("$[1].shortUrl").value("http://localhost:8080/second"));
    }

    @Test
    void listsEmptyArrayWhenNoUrls() throws Exception {
        when(service.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/urls"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }
}
