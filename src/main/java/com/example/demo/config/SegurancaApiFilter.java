package com.example.demo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Set;

/**
 * Protege as rotas que alteram dados (POST, PUT, PATCH e DELETE).
 *
 * <p>A leitura da wiki (GET) continua pública, mas criar, editar ou apagar
 * um dragão exige o cabeçalho {@code X-API-Key} com o mesmo valor da variável
 * de ambiente {@code DRAGON_API_KEY}. Sem essa chave configurada (ou com uma
 * chave curta demais), as escritas ficam bloqueadas: é melhor a API recusar
 * um cadastro do que aceitar cadastros de qualquer pessoa na internet.</p>
 *
 * <p>A chave nunca deve ir para o front-end nem para o GitHub. Ela fica só no
 * {@code .env} local e nas variáveis de ambiente do serviço de deploy.</p>
 */
@Component
public class SegurancaApiFilter extends OncePerRequestFilter {

    static final String CABECALHO_CHAVE = "X-API-Key";

    /** Métodos que alteram dados e, por isso, exigem a chave. */
    private static final Set<String> METODOS_DE_ESCRITA = Set.of("POST", "PUT", "PATCH", "DELETE");

    /** Chave curta é fácil de adivinhar; abaixo disso tratamos como não configurada. */
    private static final int TAMANHO_MINIMO_DA_CHAVE = 24;

    private final String chaveConfigurada;

    public SegurancaApiFilter(@Value("${app.api-key:}") String chaveConfigurada) {
        this.chaveConfigurada = chaveConfigurada == null ? "" : chaveConfigurada.trim();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta,
                                    FilterChain cadeia) throws ServletException, IOException {
        adicionarCabecalhosDeSeguranca(resposta);

        if (!ehEscritaNaApi(requisicao)) {
            cadeia.doFilter(requisicao, resposta);
            return;
        }

        if (chaveConfigurada.length() < TAMANHO_MINIMO_DA_CHAVE
                || chaveConfigurada.contains("TROQUE")
                || chaveConfigurada.contains("SUA-")) {
            responderErro(resposta, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Cadastro bloqueado: a variável DRAGON_API_KEY não está configurada no servidor.",
                    requisicao.getRequestURI());
            return;
        }

        String chaveEnviada = requisicao.getHeader(CABECALHO_CHAVE);
        if (chaveEnviada == null || !chavesIguais(chaveEnviada.trim(), chaveConfigurada)) {
            responderErro(resposta, HttpServletResponse.SC_UNAUTHORIZED,
                    "Chave de API ausente ou inválida. Envie o cabeçalho X-API-Key para cadastrar, editar ou apagar dragões.",
                    requisicao.getRequestURI());
            return;
        }

        cadeia.doFilter(requisicao, resposta);
    }

    private boolean ehEscritaNaApi(HttpServletRequest requisicao) {
        String caminho = requisicao.getRequestURI();
        return caminho != null
                && (caminho.equals("/api") || caminho.startsWith("/api/"))
                && METODOS_DE_ESCRITA.contains(requisicao.getMethod());
    }

    /** Comparação em tempo constante, para não vazar a chave pelo tempo de resposta. */
    private boolean chavesIguais(String enviada, String configurada) {
        return MessageDigest.isEqual(
                enviada.getBytes(StandardCharsets.UTF_8),
                configurada.getBytes(StandardCharsets.UTF_8));
    }

    private void adicionarCabecalhosDeSeguranca(HttpServletResponse resposta) {
        resposta.setHeader("X-Content-Type-Options", "nosniff");
        resposta.setHeader("X-Frame-Options", "DENY");
        resposta.setHeader("Referrer-Policy", "no-referrer");
        resposta.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
    }

    /** Mesmo formato JSON dos outros erros da API ({@code ApiErro}), sem detalhes internos. */
    private void responderErro(HttpServletResponse resposta, int status, String mensagem, String caminho)
            throws IOException {
        resposta.setStatus(status);
        resposta.setContentType("application/json");
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resposta.getWriter().write(
                "{\"momento\":\"" + Instant.now() + "\",\"status\":" + status
                        + ",\"mensagem\":\"" + escaparJson(mensagem)
                        + "\",\"caminho\":\"" + escaparJson(caminho) + "\"}");
    }

    private String escaparJson(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
