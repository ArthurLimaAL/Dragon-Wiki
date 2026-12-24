package com.example.demo.dragon;

import com.example.demo.dragon.dto.DragonRequest;
import com.example.demo.dragon.dto.DragonResponse;
import com.example.demo.dragon.dto.OpcoesResponse;
import com.example.demo.erro.ConflitoException;
import com.example.demo.erro.RecursoNaoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DragonService {

    private final DragonRepository repositorio;

    /**
     * Busca por qualquer combinação de filtros. Sem filtros, devolve todos os dragões.
     */
    @Transactional(readOnly = true)
    public List<DragonResponse> buscar(String nome, Elemento elemento, Raridade raridade, Integer numero, Fonte fonte) {
        String nomeNormalizado = (nome == null || nome.isBlank()) ? null : nome.trim();
        if (nomeNormalizado != null && nomeNormalizado.length() > 120) {
            throw new IllegalArgumentException("O nome buscado deve ter no máximo 120 caracteres.");
        }
        if (nomeNormalizado != null) {
            // %, _ e \ são curingas do LIKE: escapados, viram texto comum na busca.
            nomeNormalizado = nomeNormalizado
                    .replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
        }
        List<Dragon> encontrados = repositorio.buscar(nomeNormalizado, elemento, raridade, numero, fonte);
        return DragonResponse.de(encontrados);
    }

    @Transactional(readOnly = true)
    public DragonResponse buscarPorId(Long id) {
        return DragonResponse.de(obter(id));
    }

    @Transactional
    public DragonResponse criar(DragonRequest pedido) {
        garantirNumeroLivre(pedido.numero(), null);

        Dragon dragon = new Dragon();
        aplicar(pedido, dragon);
        return DragonResponse.de(repositorio.save(dragon));
    }

    @Transactional
    public DragonResponse atualizar(Long id, DragonRequest pedido) {
        Dragon dragon = obter(id);
        garantirNumeroLivre(pedido.numero(), id);

        aplicar(pedido, dragon);
        return DragonResponse.de(repositorio.save(dragon));
    }

    @Transactional
    public void remover(Long id) {
        repositorio.delete(obter(id));
    }

    public OpcoesResponse opcoes() {
        return OpcoesResponse.de();
    }

    private Dragon obter(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Dragão não encontrado para o id " + id + "."));
    }

    private void garantirNumeroLivre(Integer numero, Long idDoProprioDragao) {
        boolean numeroEmUso = idDoProprioDragao == null
                ? repositorio.existsByNumero(numero)
                : repositorio.existsByNumeroAndIdNot(numero, idDoProprioDragao);

        if (numeroEmUso) {
            throw new ConflitoException("Já existe um dragão com o número " + numero + ".");
        }
    }

    private void aplicar(DragonRequest pedido, Dragon dragon) {
        dragon.setNome(pedido.nome().trim());
        dragon.setElementos(new LinkedHashSet<>(pedido.elementos()));
        dragon.setFontes(new LinkedHashSet<>(pedido.fontes()));
        dragon.setRaridade(pedido.raridade());
        dragon.setNumero(pedido.numero());
        dragon.setFotoPerfil(pedido.fotoPerfil().trim());
        dragon.setDescricao(pedido.descricao().trim());
    }
}
