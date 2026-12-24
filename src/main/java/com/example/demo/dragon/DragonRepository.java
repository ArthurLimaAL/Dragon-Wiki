package com.example.demo.dragon;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DragonRepository extends JpaRepository<Dragon, Long> {

    boolean existsByNumero(Integer numero);

    boolean existsByNumeroAndIdNot(Integer numero, Long id);

    /**
     * Busca por qualquer combinação de filtros. Um filtro {@code null} é ignorado.
     * O nome é comparado por "contém", sem diferenciar maiúsculas de minúsculas.
     * Elemento e fonte são procurados nas duas colunas ({@code elemento} e
     * {@code elemento_2}, {@code fonte} e {@code fonte_2}).
     *
     * <p>O {@code cast(:nome as string)} é necessário no PostgreSQL (Supabase):
     * sem ele, quando o nome vem {@code null}, o banco não sabe o tipo do
     * parâmetro dentro do {@code concat}, trata como {@code bytea} e a consulta
     * quebra com "function lower(bytea) does not exist". No H2 dos testes
     * isso não aparece.</p>
     */
    @Query("""
            select distinct d
            from Dragon d
            left join d.elementosRow e
            left join d.fontesRow f
            where (cast(:nome as string) is null
                   or lower(d.nome) like lower(concat('%', cast(:nome as string), '%')) escape '\\')
              and (:elemento is null or e.elemento = :elemento or e.elemento2 = :elemento)
              and (:raridade is null or d.raridade = :raridade)
              and (:numero is null or d.numero = :numero)
              and (:fonte is null or f.fonte = :fonte or f.fonte2 = :fonte)
            order by d.numero
            """)
    List<Dragon> buscar(@Param("nome") String nome,
                        @Param("elemento") Elemento elemento,
                        @Param("raridade") Raridade raridade,
                        @Param("numero") Integer numero,
                        @Param("fonte") Fonte fonte);
}
