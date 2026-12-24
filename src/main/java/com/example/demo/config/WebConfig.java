package com.example.demo.config;

import com.example.demo.dragon.Elemento;
import com.example.demo.dragon.Fonte;
import com.example.demo.dragon.Raridade;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * Origens que podem chamar a API pelo navegador, separadas por vírgula.
     * Por padrão, só o front-end rodando no próprio computador (Live Server,
     * arquivo aberto direto etc.). Em produção, defina a variável
     * {@code CORS_ALLOWED_ORIGINS} com o domínio exato do site publicado,
     * por exemplo {@code https://minha-wiki.vercel.app}.
     *
     * <p>CORS não é autenticação: ele só limita navegadores. Quem protege o
     * cadastro/edição/exclusão é a chave de API (veja {@link SegurancaApiFilter}).</p>
     */
    private final String[] origensPermitidas;

    public WebConfig(@Value("${app.cors.allowed-origins:http://localhost:*,http://127.0.0.1:*,null}")
                     String origensPermitidas) {
        this.origensPermitidas = Arrays.stream(origensPermitidas.split(","))
                .map(String::trim)
                .filter(origem -> !origem.isEmpty())
                .toArray(String[]::new);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(origensPermitidas)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", SegurancaApiFilter.CABECALHO_CHAVE)
                .maxAge(3600);
    }

    /**
     * Faz os parâmetros da busca aceitarem "fogo", "Fogo", "FOGO" ou "agua".
     */
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, Elemento.class, Elemento::de);
        registry.addConverter(String.class, Raridade.class, Raridade::de);
        registry.addConverter(String.class, Fonte.class, Fonte::de);
    }
}
