package com.example.demo.dragon.dto;

import com.example.demo.dragon.Elemento;
import com.example.demo.dragon.Fonte;
import com.example.demo.dragon.Raridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Corpo usado no cadastro (POST) e na edição (PUT) de um dragão.
 */
public record DragonRequest(

        @NotBlank(message = "o nome é obrigatório")
        @Size(max = 120, message = "o nome deve ter no máximo 120 caracteres")
        String nome,

        @NotEmpty(message = "informe pelo menos um elemento")
        @Size(max = 2, message = "um dragão pode ter no máximo dois elementos")
        Set<Elemento> elementos,

        @NotEmpty(message = "informe pelo menos uma fonte (loja, evento ou procriação)")
        @Size(max = 2, message = "um dragão pode ter no máximo duas fontes")
        Set<Fonte> fontes,

        @NotNull(message = "a raridade é obrigatória")
        Raridade raridade,

        @NotNull(message = "o número é obrigatório")
        @Positive(message = "o número deve ser maior que zero")
        Integer numero,

        @NotBlank(message = "a foto de perfil é obrigatória")
        @Size(max = 1000, message = "a foto de perfil deve ter no máximo 1000 caracteres")
        // Só endereço https ou nome/caminho relativo de imagem (ex.: Terra_Dragon_i1.webp).
        // Bloqueia esquemas perigosos (javascript:, data:) e fuga de pasta (../).
        @Pattern(regexp = "^(https://[^\\s\"'<>\\\\]+|(?!.*\\.\\.)[A-Za-z0-9._/-]+)$",
                message = "a foto de perfil deve ser um endereço https ou o nome do arquivo da imagem")
        String fotoPerfil,

        @NotBlank(message = "a descrição é obrigatória")
        @Size(max = 4000, message = "a descrição deve ter no máximo 4000 caracteres")
        String descricao
) {
}
