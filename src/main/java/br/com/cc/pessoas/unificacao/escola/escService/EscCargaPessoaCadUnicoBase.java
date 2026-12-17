package br.com.cc.pessoas.unificacao.escola.escService;

import jakarta.persistence.EntityManager;

import static br.com.cc.pessoas.unificacao.escola.escService.EscCargaPessoaHelperService.*;

/*
 * Grava em CAD_UNICO_PESSOA o registro de origem da Escola,
 * ligado à pessoa do cadastro unificado (PESSOAS_CD_UNICO).
 */
final class EscCargaPessoaCadUnicoBase {

    private EscCargaPessoaCadUnicoBase() {
    }

    static void inserirCadUnicoPessoa(
            EntityManager manager,
            EscCargaPessoaHelperService helper,
            Long pessoasCdUnico,
            Object[] esc,
            String cpf,
            Long cidadeNascimentoCcm
    ) {
        Long id = helper.getNextVal("DBO_CCM_PESSOAS.SEQ_CAD_UNICO_PESSOA");

        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.cad_unico_pessoa
            (
                id,
                cd_origem,
                tipo_pessoa,
                nome,
                fisica_juridica,
                data_cadastro,
                cpf_cnpj,
                data_nascimento,
                estado_civil,
                sexo,
                cidade_nascimento,
                email,
                banco,
                pessoas_cd_unico,
                observacao
            )
            values
            (
                :id,
                :cdOrigem,
                :tipoPessoa,
                :nome,
                'F',
                :dataCadastro,
                :cpfCnpj,
                :dataNascimento,
                :estadoCivil,
                :sexo,
                :cidadeNascimento,
                :email,
                'ESCOLA',
                :pessoasCdUnico,
                null
            )
        """)
                .setParameter("id", id)
                .setParameter("cdOrigem", helper.num(esc[PESSOA]))
                .setParameter("tipoPessoa", TIPO_PESSOA_FISICA)
                .setParameter("nome", helper.upper(helper.str(esc[NOME])))
                .setParameter("dataCadastro", esc[DATA_CADASTRO])
                .setParameter("cpfCnpj", Long.valueOf(cpf))
                .setParameter("dataNascimento", esc[DATA_NASCIMENTO])
                .setParameter("estadoCivil", helper.str(esc[ESTADO_CIVIL]))
                .setParameter("sexo", helper.str(esc[SEXO]))
                .setParameter("cidadeNascimento", cidadeNascimentoCcm)
                .setParameter("email", helper.str(esc[E_MAIL]))
                .setParameter("pessoasCdUnico", pessoasCdUnico)
                .executeUpdate();
    }
}
