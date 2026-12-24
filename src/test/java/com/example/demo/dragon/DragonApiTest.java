package com.example.demo.dragon;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa a API HTTP de ponta a ponta (controller, validação, busca e erros)
 * usando o banco H2 em memória.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DragonApiTest {

    @Autowired
    private MockMvc mockMvc;

    /** Mesma chave de src/test/resources/application.properties. */
    private static final String CHAVE_DE_TESTE = "chave-de-teste-com-mais-de-24-caracteres";

    @Autowired
    private DragonRepository repositorio;

    @BeforeEach
    void popular() {
        repositorio.deleteAll();
        repositorio.saveAll(List.of(
                new Dragon("Ignis", Set.of(Elemento.FOGO), Set.of(Fonte.LOJA), Raridade.COMUM, 1,
                        "https://exemplo.com/ignis.png", "Dragão de fogo."),
                new Dragon("Aquor", Set.of(Elemento.AGUA), Set.of(Fonte.LOJA), Raridade.RARO, 2,
                        "https://exemplo.com/aquor.png", "Dragão de água."),
                new Dragon("Glacies", Set.of(Elemento.GELO, Elemento.AGUA), Set.of(Fonte.EVENTO, Fonte.PROCRIACAO), Raridade.RARO, 3,
                        "https://exemplo.com/glacies.png", "Dragão de gelo."),
                new Dragon("Zephyros", Set.of(Elemento.AR, Elemento.SONHO), Set.of(Fonte.EVENTO), Raridade.LENDARIO, 4,
                        "https://exemplo.com/zephyros.png", "Dragão dos sonhos.")));
    }

    @Test
    @DisplayName("GET /api/dragons sem filtros devolve todos")
    void buscarSemFiltros() throws Exception {
        mockMvc.perform(get("/api/dragons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].numero").value(1))
                .andExpect(jsonPath("$[0].nome").value("Ignis"))
                .andExpect(jsonPath("$[0].raridade").value("COMUM"))
                .andExpect(jsonPath("$[0].fotoPerfil").value("https://exemplo.com/ignis.png"));
    }

    @Test
    @DisplayName("GET /api/dragons?nome= busca por trecho, sem diferenciar maiúsculas")
    void buscarPorNome() throws Exception {
        mockMvc.perform(get("/api/dragons").param("nome", "gla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Glacies"));
    }

    @Test
    @DisplayName("GET /api/dragons?elemento= aceita minúsculas e sem acento")
    void buscarPorElemento() throws Exception {
        mockMvc.perform(get("/api/dragons").param("elemento", "agua"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nome").value("Aquor"))
                .andExpect(jsonPath("$[1].nome").value("Glacies"));
    }

    @Test
    @DisplayName("GET /api/dragons?raridade= aceita o rótulo com acento")
    void buscarPorRaridade() throws Exception {
        mockMvc.perform(get("/api/dragons").param("raridade", "Lendário"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Zephyros"));
    }

    @Test
    @DisplayName("GET /api/dragons?numero= busca pelo número exato")
    void buscarPorNumero() throws Exception {
        mockMvc.perform(get("/api/dragons").param("numero", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Aquor"));
    }

    @Test
    @DisplayName("GET /api/dragons?fonte= aceita minúsculas e sem acento")
    void buscarPorFonte() throws Exception {
        mockMvc.perform(get("/api/dragons").param("fonte", "procriacao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Glacies"))
                .andExpect(jsonPath("$[0].fontes", hasItems("EVENTO", "PROCRIACAO")));
    }

    @Test
    @DisplayName("filtros podem ser combinados")
    void buscarCombinandoFiltros() throws Exception {
        mockMvc.perform(get("/api/dragons")
                        .param("elemento", "agua")
                        .param("raridade", "raro")
                        .param("numero", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Glacies"));
    }

    @Test
    @DisplayName("elemento desconhecido devolve 400 com os valores aceitos")
    void elementoInvalido() throws Exception {
        mockMvc.perform(get("/api/dragons").param("elemento", "fumaca"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem", containsString("Valores aceitos")));
    }

    @Test
    @DisplayName("GET /api/dragons/opcoes lista elementos, raridades e fontes para o front-end")
    void opcoes() throws Exception {
        mockMvc.perform(get("/api/dragons/opcoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos.length()").value(Elemento.values().length))
                .andExpect(jsonPath("$.raridades.length()").value(Raridade.values().length))
                .andExpect(jsonPath("$.fontes.length()").value(Fonte.values().length))
                .andExpect(jsonPath("$.fontes[2].valor").value("PROCRIACAO"))
                .andExpect(jsonPath("$.fontes[2].rotulo").value("Procriação"))
                .andExpect(jsonPath("$.raridades[2].valor").value("EPICO"))
                .andExpect(jsonPath("$.raridades[2].rotulo").value("Épico"));
    }

    @Test
    @DisplayName("dragão inexistente devolve 404")
    void buscarPorIdInexistente() throws Exception {
        mockMvc.perform(get("/api/dragons/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem", containsString("não encontrado")));
    }

    @Test
    @DisplayName("POST /api/dragons cria o dragão")
    void criar() throws Exception {
        String corpo = """
                {
                  "nome": "Fumarel",
                  "elementos": ["FOGO", "Ar"],
                  "fontes": ["LOJA", "procriacao"],
                  "raridade": "epico",
                  "numero": 10,
                  "fotoPerfil": "https://exemplo.com/fumarel.png",
                  "descricao": "Dragão feito de fumaça."
                }
                """;

        mockMvc.perform(post("/api/dragons").header("X-API-Key", CHAVE_DE_TESTE).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Fumarel"))
                .andExpect(jsonPath("$.elementos", hasItems("FOGO", "AR")))
                .andExpect(jsonPath("$.fontes", hasItems("LOJA", "PROCRIACAO")))
                .andExpect(jsonPath("$.raridade").value("EPICO"))
                .andExpect(jsonPath("$.numero").value(10));
    }

    @Test
    @DisplayName("POST /api/dragons com número repetido devolve 409")
    void criarComNumeroRepetido() throws Exception {
        String corpo = """
                {
                  "nome": "Outro",
                  "elementos": ["FOGO"],
                  "fontes": ["LOJA"],
                  "raridade": "comum",
                  "numero": 1,
                  "fotoPerfil": "https://exemplo.com/outro.png",
                  "descricao": "Já existe alguém com o número 1."
                }
                """;

        mockMvc.perform(post("/api/dragons").header("X-API-Key", CHAVE_DE_TESTE).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("POST /api/dragons com dados inválidos devolve 400 e os detalhes")
    void criarComDadosInvalidos() throws Exception {
        String corpo = """
                {
                  "nome": " ",
                  "elementos": [],
                  "fontes": [],
                  "raridade": null,
                  "numero": 0,
                  "fotoPerfil": "",
                  "descricao": ""
                }
                """;

        mockMvc.perform(post("/api/dragons").header("X-API-Key", CHAVE_DE_TESTE).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos."))
                .andExpect(jsonPath("$.detalhes", hasItems(
                        containsString("nome"),
                        containsString("elementos"),
                        containsString("fontes"),
                        containsString("raridade"),
                        containsString("numero"))));
    }

    @Test
    @DisplayName("PUT /api/dragons/{id} atualiza o dragão")
    void atualizar() throws Exception {
        String corpo = """
                {
                  "nome": "Ignis Renascido",
                  "elementos": ["FOGO", "MAGIA"],
                  "fontes": ["EVENTO"],
                  "raridade": "lendario",
                  "numero": 1,
                  "fotoPerfil": "https://exemplo.com/ignis-novo.png",
                  "descricao": "Descrição atualizada."
                }
                """;

        mockMvc.perform(put("/api/dragons/" + idDo("Ignis"))
                        .header("X-API-Key", CHAVE_DE_TESTE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ignis Renascido"))
                .andExpect(jsonPath("$.raridade").value("LENDARIO"))
                .andExpect(jsonPath("$.descricao").value("Descrição atualizada."));
    }

    @Test
    @DisplayName("DELETE /api/dragons/{id} remove o dragão")
    void remover() throws Exception {
        Long id = idDo("Aquor");

        mockMvc.perform(delete("/api/dragons/" + id).header("X-API-Key", CHAVE_DE_TESTE))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/dragons/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST sem a chave de API devolve 401 e não cria nada")
    void criarSemChave() throws Exception {
        String corpo = """
                {
                  "nome": "Invasor",
                  "elementos": ["FOGO"],
                  "fontes": ["LOJA"],
                  "raridade": "comum",
                  "numero": 99,
                  "fotoPerfil": "https://exemplo.com/invasor.png",
                  "descricao": "Tentativa sem chave."
                }
                """;

        mockMvc.perform(post("/api/dragons").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/dragons").param("numero", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("DELETE com chave errada devolve 401 e mantém o dragão")
    void removerComChaveErrada() throws Exception {
        Long id = idDo("Aquor");

        mockMvc.perform(delete("/api/dragons/" + id).header("X-API-Key", "chave-errada"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/dragons/" + id))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST com fotoPerfil perigosa (javascript:) devolve 400")
    void criarComFotoPerigosa() throws Exception {
        String corpo = """
                {
                  "nome": "Perigoso",
                  "elementos": ["FOGO"],
                  "fontes": ["LOJA"],
                  "raridade": "comum",
                  "numero": 98,
                  "fotoPerfil": "javascript:alert(1)",
                  "descricao": "Foto com esquema perigoso."
                }
                """;

        mockMvc.perform(post("/api/dragons").header("X-API-Key", CHAVE_DE_TESTE)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("busca por nome trata % como texto comum, não como curinga")
    void buscarNomeComCuringa() throws Exception {
        mockMvc.perform(get("/api/dragons").param("nome", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("GET /favicon.ico devolve 404, não 500")
    void faviconNaoEhErroDoServidor() throws Exception {
        mockMvc.perform(get("/favicon.ico"))
                .andExpect(status().isNotFound());
    }

    private Long idDo(String nome) {
        return repositorio.buscar(nome, null, null, null, null).stream()
                .filter(dragon -> dragon.getNome().equals(nome))
                .findFirst()
                .orElseThrow()
                .getId();
    }
}
