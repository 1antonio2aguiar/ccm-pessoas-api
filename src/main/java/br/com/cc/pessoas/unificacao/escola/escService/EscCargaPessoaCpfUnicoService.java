package br.com.cc.pessoas.unificacao.escola.escService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static br.com.cc.pessoas.unificacao.escola.escService.EscCargaPessoaHelperService.*;

/*
 * Pessoa da Escola com CPF que ainda não existe no cadastro unificado:
 * cria a pessoa nova em PESSOAS, DADOS_PF, CAD_UNICO_PESSOA,
 * DOCUMENTOS, CONTATOS e ENDERECOS, numa transação só.
 */
@Service
@RequiredArgsConstructor
public class EscCargaPessoaCpfUnicoService {

    @PersistenceContext
    private EntityManager manager;

    private final EscCargaPessoaHelperService helper;

    @Transactional
    public String processarPessoaUnica(Long pessoaId) {

        if (pessoaId == null) {
            throw new IllegalArgumentException("Código da pessoa da Escola não informado.");
        }

        if (helper.jaVinculada(pessoaId)) {
            return "Pessoa da Escola já vinculada ao Cadastro Único.";
        }

        Object[] esc = helper.buscarPessoaEscola(pessoaId);

        if (!"F".equalsIgnoreCase(helper.str(esc[FISICA_JURIDICA]))) {
            throw new IllegalArgumentException("Pessoa da Escola não é pessoa física.");
        }

        if (helper.str(esc[NOME]) == null) {
            throw new IllegalArgumentException("Pessoa da Escola sem nome.");
        }

        Long cpfNumerico = helper.num(esc[CGC_CPF]);
        String cpf = helper.normalizarCpf(cpfNumerico);

        if (cpf == null) {
            throw new IllegalArgumentException("Pessoa da Escola não possui CPF válido.");
        }

        Long qtdMesmoCpf = helper.count("""
            select count(1)
              from dbo_ccm_pessoas.esco_pessoas p
             where p.fisica_juridica = 'F'
               and p.cgc_cpf = :cpf
        """, "cpf", cpfNumerico);

        if (qtdMesmoCpf > 1) {
            throw new IllegalArgumentException("CPF não é único na Escola.");
        }

        if (helper.buscarPessoaCadUnicoPorCpf(cpf) != null) {
            return "Pessoa não processada porque o CPF já existe no Cadastro Único.";
        }

        Long novoPessoaId = helper.getNextVal("DBO_CCM_PESSOAS.SEQ_PESSOAS");

        Long cidadeNascimentoCcm = helper.buscarCidadeNascimentoCcm(
                helper.num(esc[CIDADE_NASCIMENTO]),
                helper.num(esc[DISTRITO_NASCIMENTO])
        );

        inserirPessoa(novoPessoaId, esc);
        inserirDadosPf(novoPessoaId, esc, cpf, cidadeNascimentoCcm);
        EscCargaPessoaCadUnicoBase.inserirCadUnicoPessoa(
                manager, helper, novoPessoaId, esc, cpf, cidadeNascimentoCcm);
        helper.inserirDocumentos(novoPessoaId, esc, false);
        helper.inserirContatos(novoPessoaId, esc, false);
        helper.inserirEndereco(novoPessoaId, esc, true);

        return "Pessoa da Escola migrada com sucesso. Novo ID: " + novoPessoaId + ".";
    }

    /*
     * A Escola não tem coluna OBSERVACAO: a observação fica vazia.
     */
    private void inserirPessoa(Long novoPessoaId, Object[] esc) {
        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.pessoas (
                id,
                tipo_pessoa_id,
                nome,
                fisica_juridica,
                data_cadastro,
                observacao,
                situacao_id
            ) values (
                :id,
                :tipoPessoaId,
                :nome,
                'F',
                sysdate,
                null,
                1
            )
        """)
                .setParameter("id", novoPessoaId)
                .setParameter("tipoPessoaId", TIPO_PESSOA_FISICA)
                .setParameter("nome", helper.upper(helper.str(esc[NOME])))
                .executeUpdate();
    }

    private void inserirDadosPf(Long novoPessoaId, Object[] esc, String cpf, Long cidadeNascimentoCcm) {
        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.dados_pf (
                id,
                cpf,
                sexo,
                estado_civil,
                cor,
                local_nascimento_id,
                mae,
                pai,
                data_nascimento
            ) values (
                :id,
                :cpf,
                :sexo,
                :estadoCivil,
                :cor,
                :localNascimentoId,
                :mae,
                :pai,
                :dataNascimento
            )
        """)
                .setParameter("id", novoPessoaId)
                .setParameter("cpf", cpf)
                .setParameter("sexo", helper.str(esc[SEXO]))
                .setParameter("estadoCivil", helper.mapearEstadoCivil(helper.str(esc[ESTADO_CIVIL])))
                .setParameter("cor", helper.mapearCor(esc[COR]))
                .setParameter("localNascimentoId", cidadeNascimentoCcm)
                .setParameter("mae", helper.upper(helper.str(esc[MAE])))
                .setParameter("pai", helper.upper(helper.str(esc[PAI])))
                .setParameter("dataNascimento", esc[DATA_NASCIMENTO])
                .executeUpdate();
    }
}
