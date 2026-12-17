package br.com.cc.pessoas.unificacao.escola.escRepository.escPessoa;

import br.com.cc.pessoas.unificacao.escola.escDto.EscPessoaDTO;
import br.com.cc.pessoas.unificacao.escola.escFilter.EscPessoaFilter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class EscPessoaRepositoryCustomImpl implements EscPessoaRepositoryCustom {

    /*
     * Já existe no Cadastro Único, vindo de qualquer origem:
     * mesmo CPF e mesmo nome normalizado (mesma regra do Saneamento).
     */
    private static final String EXISTE_CAD_UNICO = """
            exists (
                select 1
                  from dbo_ccm_pessoas.cad_unico_pessoa cup
                 where cup.cpf_cnpj = p.cgc_cpf
                   and cup.pessoas_cd_unico is not null
                   and replace(DBO_CODAU_SANEAMENTO.FN_NORMALIZA_TEXTO(cup.nome), ' ', '') =
                       replace(DBO_CODAU_SANEAMENTO.FN_NORMALIZA_TEXTO(p.nome), ' ', '')
            )
            """;

    @PersistenceContext
    private EntityManager manager;

    @Override
    public Page<EscPessoaDTO> filtrarListaEscola(EscPessoaFilter filter, Pageable pageable) {

        StringBuilder fromWhere = new StringBuilder();

        fromWhere.append("""
           from dbo_ccm_pessoas.esco_pessoas p
          where p.fisica_juridica = 'F'

            /*
             * Somente quem tem nome e CPF.
             */
            and trim(p.nome) is not null
            and p.cgc_cpf is not null
            and p.cgc_cpf > 0

            /*
             * Ainda não foi migrada.
             */
            and not exists (
                  select 1
                    from dbo_ccm_pessoas.cad_unico_pessoa cup_esc
                   where cup_esc.cd_origem = p.pessoa
                     and cup_esc.banco = 'ESCOLA'
            )

            /*
             * Não foi recusada pelo usuário.
             */
            and not exists (
                  select 1
                    from dbo_ccm_pessoas.controle_migracao_pessoa cmp
                   where cmp.cd_origem = p.pessoa
                     and cmp.banco = 'ESCOLA'
                     and cmp.status_migracao = 'N'
            )

            /*
             * CPF não se repete na Escola (repetido = mesmo CPF,
             * sem olhar o nome). Repetidos ficam fora nesta etapa.
             */
            and not exists (
                  select 1
                    from dbo_ccm_pessoas.esco_pessoas p2
                   where p2.fisica_juridica = 'F'
                     and p2.cgc_cpf = p.cgc_cpf
                     and p2.pessoa <> p.pessoa
            )
        """);

        if (filter.getPessoa() != null) {
            fromWhere.append(" and p.pessoa = :pessoa ");
        }

        if (StringUtils.hasText(filter.getNome())) {
            fromWhere.append(" and upper(p.nome) like :nome ");
        }

        if (filter.getCpf() != null) {
            fromWhere.append(" and p.cgc_cpf = :cpf ");
        }

        if (filter.getDataNascimento() != null) {
            fromWhere.append(" and p.data_nascimento >= :dataNascimentoIni ");
            fromWhere.append(" and p.data_nascimento < :dataNascimentoFim ");
        }

        if (StringUtils.hasText(filter.getStatusCadastro())) {

            String status = filter.getStatusCadastro().trim().toUpperCase();

            if ("JA_EXISTE_CAD_UNICO".equals(status)) {
                fromWhere.append(" and ").append(EXISTE_CAD_UNICO);
            }

            if ("UNICO_ESCOLA".equals(status)) {
                fromWhere.append(" and not ").append(EXISTE_CAD_UNICO);
            }
        }

        int inicio = (int) pageable.getOffset() + 1;
        int fim = (int) pageable.getOffset() + pageable.getPageSize();

        String sqlIds = """
            select pessoa
              from (
                    select p.pessoa,
                           row_number() over(order by p.nome, p.cgc_cpf, p.pessoa) rn
                    %s
                   )
             where rn between :inicio and :fim
             order by rn
        """.formatted(fromWhere);

        String sqlCount = "select count(*) " + fromWhere;

        Query queryIds = manager.createNativeQuery(sqlIds);
        Query queryCount = manager.createNativeQuery(sqlCount);

        aplicarParametros(filter, queryIds);
        aplicarParametros(filter, queryCount);

        queryIds.setParameter("inicio", inicio);
        queryIds.setParameter("fim", fim);

        @SuppressWarnings("unchecked")
        List<Number> idsRaw = queryIds.getResultList();

        long total = ((Number) queryCount.getSingleResult()).longValue();

        if (idsRaw == null || idsRaw.isEmpty()) {
            return new PageImpl<>(new ArrayList<>(), pageable, total);
        }

        List<Long> ids = idsRaw.stream()
                .map(Number::longValue)
                .toList();

        String sqlDados = """
            select
                p.pessoa,
                p.digito,
                p.nome,
                p.nome_reduzido,
                p.fisica_juridica,
                p.data_cadastro,
                p.cgc_cpf,
                p.tipo_pessoa,

                p.cidade,
                p.distrito,
                p.bairro,
                p.logradouro,
                p.numero,
                p.complemento,
                p.cep,

                p.data_nascimento,
                p.estado_civil,
                p.sexo,
                p.pais,

                p.tipo_documento,
                p.numero_docto,
                p.orgao_docto,
                p.emissao_docto,

                p.titulo_eleitoral,
                p.zona,
                p.secao,

                p.mae,
                p.pai,

                p.telefone,
                p.recado,
                p.celular,
                p.fax,

                p.e_mail,
                p.pagina_web,
                p.profissao,

                p.cidade_nascimento,
                p.distrito_nascimento,
                p.uf_nascimento,

                p.rg,
                p.cpf_pai,
                p.cpf_mae,
                p.cartao_sus,
                p.aluno_inep,

                case
                    when %s then 'JA_EXISTE_CAD_UNICO'
                    else 'UNICO_ESCOLA'
                end as status_cadastro

              from dbo_ccm_pessoas.esco_pessoas p
             where p.pessoa in (:ids)
             order by p.nome, p.cgc_cpf, p.pessoa
        """.formatted(EXISTE_CAD_UNICO);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = manager.createNativeQuery(sqlDados)
                .setParameter("ids", ids)
                .getResultList();

        List<EscPessoaDTO> pessoas = rows.stream()
                .map(this::toDto)
                .toList();

        return new PageImpl<>(pessoas, pageable, total);
    }

    private void aplicarParametros(EscPessoaFilter filter, Query query) {
        if (filter.getPessoa() != null) {
            query.setParameter("pessoa", filter.getPessoa());
        }

        if (StringUtils.hasText(filter.getNome())) {
            query.setParameter("nome", "%" + filter.getNome().trim().toUpperCase() + "%");
        }

        if (filter.getCpf() != null) {
            query.setParameter("cpf", filter.getCpf());
        }

        if (filter.getDataNascimento() != null) {
            LocalDateTime ini = filter.getDataNascimento().atStartOfDay();
            LocalDateTime fim = filter.getDataNascimento().plusDays(1).atStartOfDay();

            query.setParameter("dataNascimentoIni", Timestamp.valueOf(ini));
            query.setParameter("dataNascimentoFim", Timestamp.valueOf(fim));
        }
    }

    private EscPessoaDTO toDto(Object[] r) {
        return new EscPessoaDTO(
                num(r[0]),
                num(r[1]),
                str(r[2]),
                str(r[3]),
                str(r[4]),
                ldt(r[5]),
                num(r[6]),
                num(r[7]),

                num(r[8]),
                num(r[9]),
                num(r[10]),
                num(r[11]),
                num(r[12]),
                str(r[13]),
                num(r[14]),

                ldt(r[15]),
                str(r[16]),
                str(r[17]),
                num(r[18]),

                num(r[19]),
                str(r[20]),
                str(r[21]),
                ldt(r[22]),

                num(r[23]),
                num(r[24]),
                num(r[25]),

                str(r[26]),
                str(r[27]),

                num(r[28]),
                num(r[29]),
                num(r[30]),
                num(r[31]),

                str(r[32]),
                str(r[33]),
                num(r[34]),

                num(r[35]),
                num(r[36]),
                str(r[37]),

                str(r[38]),
                num(r[39]),
                num(r[40]),
                num(r[41]),
                str(r[42]),

                str(r[43])
        );
    }

    private Long num(Object o) {
        if (o == null) {
            return null;
        }

        if (o instanceof Number n) {
            return n.longValue();
        }

        String s = String.valueOf(o).trim();

        if (s.isEmpty()) {
            return null;
        }

        return Long.valueOf(s);
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private LocalDateTime ldt(Object o) {
        if (o == null) {
            return null;
        }

        if (o instanceof Timestamp ts) {
            return ts.toLocalDateTime();
        }

        if (o instanceof java.sql.Date d) {
            return d.toLocalDate().atStartOfDay();
        }

        return null;
    }
}
