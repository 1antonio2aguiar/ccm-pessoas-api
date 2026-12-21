package br.com.cc.pessoas.unificacao.escola.escService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static br.com.cc.pessoas.unificacao.escola.escService.EscCargaPessoaHelperService.*;

/*
 * Pessoa da Escola cujo CPF já existe no cadastro unificado:
 * não cria pessoa nova. Grava o vínculo em CAD_UNICO_PESSOA e
 * completa só o que está vazio (DADOS_PF) ou ainda não existe
 * (documentos, contatos e endereço). Nada é sobrescrito.
 */
@Service
@RequiredArgsConstructor
public class EscCargaPessoaJaExisteCadUnicoService {

    @PersistenceContext
    private EntityManager manager;

    private final EscCargaPessoaHelperService helper;

    @Transactional
    public String processarJaExisteCadUnico(Long pessoaId) {

        if (pessoaId == null) {
            throw new IllegalArgumentException("Código da pessoa da Escola não informado.");
        }

        if (helper.jaVinculada(pessoaId)) {
            return "Pessoa da Escola já vinculada ao Cadastro Único.";
        }

        Object[] esc = helper.buscarPessoaEscola(pessoaId);

        String cpf = helper.normalizarCpf(helper.num(esc[CGC_CPF]));
        Long pessoasCdUnico = helper.buscarPessoaCadUnicoPorCpf(cpf);

        if (pessoasCdUnico == null) {
            throw new IllegalArgumentException(
                    "Pessoa existente no Cadastro Único não localizada para a Escola: " + pessoaId);
        }

        Long cidadeNascimentoCcm = helper.buscarCidadeNascimentoCcm(
                helper.num(esc[CIDADE_NASCIMENTO]),
                helper.num(esc[DISTRITO_NASCIMENTO])
        );

        EscCargaPessoaCadUnicoBase.inserirCadUnicoPessoa(
                manager, helper, pessoasCdUnico, esc, cpf, cidadeNascimentoCcm);
        complementarDadosPf(pessoasCdUnico, esc, cidadeNascimentoCcm);
        helper.inserirDocumentos(pessoasCdUnico, esc, true);
        helper.inserirContatos(pessoasCdUnico, esc, true);
        helper.inserirEndereco(pessoasCdUnico, esc, false);

        return "Pessoa da Escola vinculada ao Cadastro Único existente. Código único: "
                + pessoasCdUnico + ".";
    }

    private void complementarDadosPf(Long pessoasCdUnico, Object[] esc, Long cidadeNascimentoCcm) {
        manager.createNativeQuery("""
            update dbo_ccm_pessoas.dados_pf dpf
               set dpf.sexo                = nvl(dpf.sexo, :sexo),
                   dpf.mae                 = case when trim(dpf.mae) is null then :mae else dpf.mae end,
                   dpf.pai                 = case when trim(dpf.pai) is null then :pai else dpf.pai end,
                   dpf.cor                 = nvl(dpf.cor, :cor),
                   dpf.estado_civil        = nvl(dpf.estado_civil, :estadoCivil),
                   dpf.local_nascimento_id = nvl(dpf.local_nascimento_id, :localNascimentoId),
                   dpf.data_nascimento     =
                        case
                            when dpf.data_nascimento is null
                              or trunc(dpf.data_nascimento) = date '1900-01-01'
                            then nvl(cast(:dataNascimento as date), dpf.data_nascimento)
                            else dpf.data_nascimento
                        end
             where dpf.id = :pessoaId
        """)
                .setParameter("sexo", helper.str(esc[SEXO]))
                .setParameter("mae", helper.upper(helper.str(esc[MAE])))
                .setParameter("pai", helper.upper(helper.str(esc[PAI])))
                .setParameter("cor", corNumerica(helper.mapearCor(esc[COR])))
                .setParameter("estadoCivil", helper.mapearEstadoCivil(helper.str(esc[ESTADO_CIVIL])))
                .setParameter("localNascimentoId", cidadeNascimentoCcm)
                .setParameter("dataNascimento", esc[DATA_NASCIMENTO])
                .setParameter("pessoaId", pessoasCdUnico)
                .executeUpdate();
    }

    /*
     * DADOS_PF.COR é NUMBER; a cor da Escola é VARCHAR2(1).
     * Só grava quando o valor é numérico; senão vai null e o nvl mantém o que existe.
     */
    private Integer corNumerica(Object cor) {

        if (cor == null) {
            return null;
        }

        if (cor instanceof Number numero) {
            return numero.intValue();
        }

        String texto = cor.toString().trim();

        return texto.matches("\\d+") ? Integer.valueOf(texto) : null;
    }
}
