package br.com.cc.pessoas.unificacao.escola.escService;

import br.com.cc.pessoas.entity.enuns.Cor;
import br.com.cc.pessoas.entity.enuns.TipoDocumento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;

import java.util.List;

/*
 * Regras e conversões da migração das pessoas da Escola
 * para o Cadastro Único (DBO_CCM_PESSOAS). Mesmo desenho do
 * SaneCargaPessoaHelperService, com as regras próprias da Escola.
 */
@Service
public class EscCargaPessoaHelperService {

    public static final String BANCO = "ESCOLA";

    /*
     * Toda pessoa da Escola entra como 1 - PESSOA FÍSICA.
     */
    public static final Long TIPO_PESSOA_FISICA = 1L;

    /*
     * Posições das colunas devolvidas por buscarPessoaEscola.
     */
    public static final int PESSOA = 0;
    public static final int NOME = 1;
    public static final int FISICA_JURIDICA = 2;
    public static final int CGC_CPF = 3;
    public static final int DATA_CADASTRO = 4;
    public static final int DATA_NASCIMENTO = 5;
    public static final int ESTADO_CIVIL = 6;
    public static final int SEXO = 7;
    public static final int CIDADE_NASCIMENTO = 8;
    public static final int DISTRITO_NASCIMENTO = 9;
    public static final int MAE = 10;
    public static final int PAI = 11;
    public static final int E_MAIL = 12;
    public static final int COR = 13;
    public static final int TIPO_DOCUMENTO = 14;
    public static final int NUMERO_DOCTO = 15;
    public static final int ORGAO_DOCTO = 16;
    public static final int EMISSAO_DOCTO = 17;
    public static final int TITULO_ELEITORAL = 18;
    public static final int ZONA = 19;
    public static final int SECAO = 20;
    public static final int TELEFONE = 21;
    public static final int RECADO = 22;
    public static final int CELULAR = 23;
    public static final int PAGINA_WEB = 24;
    public static final int CIDADE = 25;
    public static final int DISTRITO = 26;
    public static final int BAIRRO = 27;
    public static final int LOGRADOURO = 28;
    public static final int NUMERO = 29;
    public static final int COMPLEMENTO = 30;
    public static final int CEP = 31;
    public static final int RG = 32;

    @PersistenceContext
    private EntityManager manager;

    public Object[] buscarPessoaEscola(Long pessoaId) {
        try {
            return (Object[]) manager.createNativeQuery("""
                select
                    p.pessoa,
                    p.nome,
                    p.fisica_juridica,
                    p.cgc_cpf,
                    p.data_cadastro,
                    p.data_nascimento,
                    p.estado_civil,
                    p.sexo,
                    p.cidade_nascimento,
                    p.distrito_nascimento,
                    p.mae,
                    p.pai,
                    p.e_mail,
                    p.cor,
                    p.tipo_documento,
                    p.numero_docto,
                    p.orgao_docto,
                    p.emissao_docto,
                    p.titulo_eleitoral,
                    p.zona,
                    p.secao,
                    p.telefone,
                    p.recado,
                    p.celular,
                    p.pagina_web,
                    p.cidade,
                    p.distrito,
                    p.bairro,
                    p.logradouro,
                    p.numero,
                    p.complemento,
                    p.cep,
                    p.rg
                  from dbo_ccm_pessoas.esco_pessoas p
                 where p.pessoa = :pessoaId
            """)
                    .setParameter("pessoaId", pessoaId)
                    .getSingleResult();
        } catch (NoResultException e) {
            throw new IllegalArgumentException("Pessoa da Escola não encontrada: " + pessoaId);
        }
    }

    public boolean jaVinculada(Long pessoaId) {
        return count("""
            select count(1)
              from dbo_ccm_pessoas.cad_unico_pessoa cup
             where cup.cd_origem = :pessoaId
               and cup.banco = 'ESCOLA'
        """, "pessoaId", pessoaId) > 0;
    }

    /*
     * Pessoa do cadastro unificado com o mesmo CPF (a de menor ID).
     */
    public Long buscarPessoaCadUnicoPorCpf(String cpf) {
        if (cpf == null) {
            return null;
        }

        List<?> ids = manager.createNativeQuery("""
            select id
              from (
                    select dpf.id
                      from dbo_ccm_pessoas.dados_pf dpf
                     where dpf.cpf = :cpf
                     order by dpf.id
                   )
             where rownum = 1
        """)
                .setParameter("cpf", cpf)
                .getResultList();

        return ids.isEmpty() ? null : ((Number) ids.get(0)).longValue();
    }

    public Long getNextVal(String sequence) {
        Object result = manager
                .createNativeQuery("select " + sequence + ".nextval from dual")
                .getSingleResult();
        return ((Number) result).longValue();
    }

    public Long count(String sql, String paramName, Object paramValue) {
        Object result = manager.createNativeQuery(sql)
                .setParameter(paramName, paramValue)
                .getSingleResult();
        return ((Number) result).longValue();
    }

    /*-------------------- conversões --------------------*/

    public String normalizarCpf(Long cgcCpf) {
        if (cgcCpf == null || cgcCpf == 0L) {
            return null;
        }

        String cpf = String.valueOf(cgcCpf).trim();

        if (cpf.length() < 11) {
            return "0".repeat(11 - cpf.length()) + cpf;
        }

        if (cpf.length() > 11) {
            return cpf.substring(0, 11);
        }

        return cpf;
    }

    /*
     * Estado civil: 'S' -> 3, vazio -> vazio, qualquer outro -> 6.
     */
    public Integer mapearEstadoCivil(String estadoCivil) {
        if (estadoCivil == null || estadoCivil.isBlank()) {
            return null;
        }

        return "S".equalsIgnoreCase(estadoCivil.trim()) ? 3 : 6;
    }

    /*
     * Cor: a Escola já grava o código do enum Cor (0 a 5).
     * Valor fora do enum fica vazio.
     */
    public String mapearCor(Object cor) {
        String valor = str(cor);

        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            return String.valueOf(Cor.toCorEnum(Integer.valueOf(valor.trim())).getCodigo());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /*
     * Tipo de documento: 1 -> 5 (RG), 6 -> 11 (certidão de nascimento),
     * vazio com número preenchido -> 11. Outros códigos não são gravados.
     */
    public Integer mapearTipoDocumento(Integer tipoDocumento, String numeroDocumento) {
        if (numeroDocumento == null || numeroDocumento.isBlank()) {
            return null;
        }

        if (tipoDocumento == null) {
            return TipoDocumento.CERTIDAO_NASCIMENTO.getCodigo();
        }

        return switch (tipoDocumento) {
            case 1 -> TipoDocumento.RG.getCodigo();
            case 6 -> TipoDocumento.CERTIDAO_NASCIMENTO.getCodigo();
            default -> null;
        };
    }

    /*
     * A coluna RG vira um documento tipo 5 quando o tipo do documento
     * principal é vazio ou 6 (certidão).
     */
    public boolean gravarRgSeparado(Integer tipoDocumento, String rg) {
        return rg != null
                && !rg.isBlank()
                && (tipoDocumento == null || tipoDocumento == 6);
    }

    /*
     * Cidade de nascimento: DISTRITOS_UNIFICADO pela cidade e distrito
     * de nascimento da Escola, depois o código da cidade nos Correios.
     */
    public Long buscarCidadeNascimentoCcm(Long cidadeNascimento, Long distritoNascimento) {
        if (cidadeNascimento == null || distritoNascimento == null) {
            return null;
        }

        List<?> result = manager.createNativeQuery("""
            select cidade
              from (
                    select d.cidade
                      from dbo_uni_pessoas.distritos_unificado du
                      join dbo_uni_pessoas.distritos d
                        on d.cidade   = du.cidade_correios
                       and d.distrito = du.distrito_correios
                     where du.cidade_escola   = :cidade
                       and du.distrito_escola = :distrito
                     order by d.cidade
                   )
             where rownum = 1
        """)
                .setParameter("cidade", cidadeNascimento)
                .setParameter("distrito", distritoNascimento)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    /*-------------------- documentos e contatos --------------------*/

    public void inserirDocumento(
            Long pessoaId,
            Integer tipoDocumento,
            String numeroDocumento,
            String orgaoExpedidor,
            Object dataExpedicao,
            boolean somenteSeNaoExistir
    ) {
        if (tipoDocumento == null || numeroDocumento == null || numeroDocumento.isBlank()) {
            return;
        }

        if (somenteSeNaoExistir && countDocumento(pessoaId, tipoDocumento, numeroDocumento) > 0) {
            return;
        }

        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.documentos
            (
                id,
                pessoa_id,
                tipo_documento,
                numero_documento,
                orgao_expedidor,
                data_expedicao
            )
            values
            (
                seq_documentos.nextval,
                :pessoaId,
                :tipoDocumento,
                :numeroDocumento,
                :orgaoExpedidor,
                :dataExpedicao
            )
        """)
                .setParameter("pessoaId", pessoaId)
                .setParameter("tipoDocumento", tipoDocumento)
                .setParameter("numeroDocumento", numeroDocumento.trim())
                .setParameter("orgaoExpedidor", orgaoExpedidor)
                .setParameter("dataExpedicao", dataExpedicao)
                .executeUpdate();
    }

    public void inserirTituloEleitoral(Long pessoaId, Object[] esc, boolean somenteSeNaoExistir) {
        Long titulo = num(esc[TITULO_ELEITORAL]);

        if (titulo == null || titulo == 0L) {
            return;
        }

        int tipo = TipoDocumento.TÍTULOD_DE_ELEITOR.getCodigo();

        if (somenteSeNaoExistir && countDocumento(pessoaId, tipo, String.valueOf(titulo)) > 0) {
            return;
        }

        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.documentos
            (
                id,
                pessoa_id,
                tipo_documento,
                numero_documento,
                zona,
                secao
            )
            values
            (
                seq_documentos.nextval,
                :pessoaId,
                :tipoDocumento,
                :numeroDocumento,
                :zona,
                :secao
            )
        """)
                .setParameter("pessoaId", pessoaId)
                .setParameter("tipoDocumento", tipo)
                .setParameter("numeroDocumento", String.valueOf(titulo))
                .setParameter("zona", num(esc[ZONA]))
                .setParameter("secao", num(esc[SECAO]))
                .executeUpdate();
    }

    /*
     * Documento principal, RG separado e título de eleitor.
     */
    public void inserirDocumentos(Long pessoaId, Object[] esc, boolean somenteSeNaoExistir) {
        Integer tipoOrigem = integer(esc[TIPO_DOCUMENTO]);
        String numeroDocto = str(esc[NUMERO_DOCTO]);

        inserirDocumento(
                pessoaId,
                mapearTipoDocumento(tipoOrigem, numeroDocto),
                numeroDocto,
                str(esc[ORGAO_DOCTO]),
                esc[EMISSAO_DOCTO],
                somenteSeNaoExistir
        );

        String rg = str(esc[RG]);

        if (gravarRgSeparado(tipoOrigem, rg)) {
            inserirDocumento(
                    pessoaId,
                    TipoDocumento.RG.getCodigo(),
                    rg,
                    null,
                    null,
                    true
            );
        }

        inserirTituloEleitoral(pessoaId, esc, somenteSeNaoExistir);
    }

    /*
     * Telefone e celular da Escola são classificados pelo número:
     * fixo (0) ou celular (1), não pela coluna de onde vieram.
     * Recado continua recado (5). E-mail (3), página web (4). Fax não é gravado.
     */
    public void inserirContatos(Long pessoaId, Object[] esc, boolean somenteSeNaoExistir) {
        inserirTelefone(pessoaId, esc[TELEFONE], 0L);
        inserirTelefone(pessoaId, esc[CELULAR], 1L);
        inserirTelefone(pessoaId, esc[RECADO], 5L);
        inserirContato(pessoaId, 3L, normalizarTexto(esc[E_MAIL]), somenteSeNaoExistir);
        inserirContato(pessoaId, 4L, normalizarTexto(esc[PAGINA_WEB]), somenteSeNaoExistir);
    }

    /*
     * Telefones sempre conferem se já existem, porque a mesma
     * pessoa pode ter o mesmo número em duas colunas.
     */
    private void inserirTelefone(Long pessoaId, Object valor, Long tipoColuna) {
        String digitos = valor == null ? "" : String.valueOf(valor).replaceAll("\\D", "");

        if (digitos.isBlank() || digitos.matches("0+")) {
            return;
        }

        TelefoneClassificado tel = classificarTelefone(digitos);
        Long tipo = tipoColuna == 5L ? 5L : (tel.tipo() == null ? tipoColuna : tel.tipo());

        inserirContato(pessoaId, tipo, tel.numero(), true);
    }

    public record TelefoneClassificado(Long tipo, String numero) {
    }

    /*
     * Regra, pelo número depois do DDD (com DDD: 10 ou 11 dígitos;
     * sem DDD: 8 ou 9 dígitos):
     * - 9 dígitos começando com 9: celular (1);
     * - 8 dígitos começando com 6, 7, 8 ou 9: celular (1), acrescenta o 9;
     * - 8 dígitos começando com 2, 3, 4 ou 5: fixo (0).
     * Outros tamanhos: grava como veio, no tipo da coluna (tipo null).
     */
    public TelefoneClassificado classificarTelefone(String digitos) {
        String ddd = "";
        String numero = digitos;

        if (digitos.length() == 10 || digitos.length() == 11) {
            ddd = digitos.substring(0, 2);
            numero = digitos.substring(2);
        } else if (digitos.length() != 8 && digitos.length() != 9) {
            return new TelefoneClassificado(null, digitos);
        }

        char primeiro = numero.charAt(0);

        if (numero.length() == 9) {
            return primeiro == '9'
                    ? new TelefoneClassificado(1L, ddd + numero)
                    : new TelefoneClassificado(null, digitos);
        }

        if (primeiro >= '6' && primeiro <= '9') {
            return new TelefoneClassificado(1L, ddd + "9" + numero);
        }

        if (primeiro >= '2' && primeiro <= '5') {
            return new TelefoneClassificado(0L, ddd + numero);
        }

        return new TelefoneClassificado(null, digitos);
    }

    private void inserirContato(Long pessoaId, Long tipoContato, String contato, boolean somenteSeNaoExistir) {
        if (contato == null || contato.isBlank()) {
            return;
        }

        if (somenteSeNaoExistir && countContato(pessoaId, tipoContato, contato) > 0) {
            return;
        }

        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.contatos
            (
                id,
                pessoa_id,
                tipo_contato,
                contato
            )
            values
            (
                seq_contatos.nextval,
                :pessoaId,
                :tipoContato,
                :contato
            )
        """)
                .setParameter("pessoaId", pessoaId)
                .setParameter("tipoContato", tipoContato)
                .setParameter("contato", contato)
                .executeUpdate();
    }

    private String normalizarTexto(Object valor) {
        String s = str(valor);
        return s == null ? null : s.toLowerCase();
    }

    private long countDocumento(Long pessoaId, Integer tipoDocumento, String numeroDocumento) {
        return ((Number) manager.createNativeQuery("""
            select count(1)
              from dbo_ccm_pessoas.documentos d
             where d.pessoa_id = :pessoaId
               and d.tipo_documento = :tipoDocumento
               and trim(d.numero_documento) = trim(:numeroDocumento)
        """)
                .setParameter("pessoaId", pessoaId)
                .setParameter("tipoDocumento", tipoDocumento)
                .setParameter("numeroDocumento", numeroDocumento)
                .getSingleResult()).longValue();
    }

    private long countContato(Long pessoaId, Long tipoContato, String contato) {
        return ((Number) manager.createNativeQuery("""
            select count(1)
              from dbo_ccm_pessoas.contatos c
             where c.pessoa_id = :pessoaId
               and c.tipo_contato = :tipoContato
               and upper(trim(c.contato)) = upper(trim(:contato))
        """)
                .setParameter("pessoaId", pessoaId)
                .setParameter("tipoContato", tipoContato)
                .setParameter("contato", contato)
                .getSingleResult()).longValue();
    }

    /*-------------------- endereço --------------------*/

    /*
     * Endereço da Escola pelas colunas *_ESCOLA dos unificados.
     *
     * A pessoa não pode ficar sem endereço no cadastro único. Se o endereço
     * da Escola não for encontrado nos unificados, lança IllegalArgumentException com
     * o motivo (bairro ou logradouro não vinculado, ou sem CODIGO_CCM) e a
     * transação inteira é desfeita: a pessoa continua pendente.
     *
     * Exceção: pessoa que já existe no cadastro único e já tem endereço lá;
     * nesse caso o endereço da Escola é só um complemento e a falta dele
     * não impede o vínculo.
     */
    public void inserirEndereco(Long pessoaId, Object[] esc, boolean pessoaNova) {
        Long cidade = num(esc[CIDADE]);
        Long distrito = num(esc[DISTRITO]);
        Long bairro = num(esc[BAIRRO]);
        Long logradouro = num(esc[LOGRADOURO]);
        Long numero = num(esc[NUMERO]);

        // Bairro 0 ("ACERTO FK") na Escola não é bairro: trata como vazio.
        if (bairro != null && bairro == 0L) {
            bairro = null;
        }

        boolean enderecoObrigatorio = pessoaNova || !possuiEndereco(pessoaId);

        if (cidade == null || distrito == null || logradouro == null) {
            if (enderecoObrigatorio) {
                throw new IllegalArgumentException(
                        "Pessoa sem endereço no cadastro da Escola (cidade, distrito ou rua em branco).\n"
                                + "Corrija o endereço na Escola e processe de novo.");
            }
            return;
        }

        Long logradouroId = buscarLogradouroCcm(cidade, distrito, logradouro);

        Long bairroId = buscarBairroCcm(cidade, distrito, bairro);

        /*
         * Bairro não achado: pode ser um código duplicado. Procura em
         * DBO_UNI_PESSOAS.BAIRROS_DUPLICADOS (CD_2..CD_6) e, se achar,
         * busca de novo usando o CD_1 da linha (o bairro principal).
         */
        Long bairroPrincipal = null;
        if (bairroId == null && bairro != null) {
            bairroPrincipal = buscarBairroPrincipalDuplicado(cidade, distrito, bairro);
            if (bairroPrincipal != null) {
                bairroId = buscarBairroCcm(cidade, distrito, bairroPrincipal);
            }
        }

        /*
         * Bairro vazio (ou 0) na Escola: usa o bairro do CEP da rua no cadastro
         * único (DBO_CCM_PESSOAS.CEPS), preferindo o CEP informado e a faixa do número.
         */
        if (bairroId == null && bairro == null && logradouroId != null) {
            bairroId = buscarBairroPeloCepDaRua(logradouroId, num(esc[CEP]), numero);
        }

        if (bairroId == null || logradouroId == null) {
            if (enderecoObrigatorio) {
                throw new IllegalArgumentException(
                        "Endereço não encontrado no cadastro unificado.\n"
                                + diagnosticarEndereco(cidade, distrito, bairro, bairroPrincipal,
                                logradouro, bairroId, logradouroId));
            }
            return;
        }

        if (!pessoaNova) {
            long existe = ((Number) manager.createNativeQuery("""
                select count(1)
                  from dbo_ccm_pessoas.enderecos e
                 where e.pessoa_id = :pessoaId
                   and e.bairro_id = :bairroId
                   and e.logradouro_id = :logradouroId
                   and nvl(e.numero, 0) = nvl(:numero, 0)
            """)
                    .setParameter("pessoaId", pessoaId)
                    .setParameter("bairroId", bairroId)
                    .setParameter("logradouroId", logradouroId)
                    .setParameter("numero", numero)
                    .getSingleResult()).longValue();

            if (existe > 0) {
                return;
            }
        }

        Long cepId = buscarCepIdCompativel(num(esc[CEP]), bairroId, logradouroId, numero);

        if (cepId == null) {
            cepId = buscarCepIdDaCidade(cidade, bairroId, logradouroId);
        }

        manager.createNativeQuery("""
            insert into dbo_ccm_pessoas.enderecos
            (
                id,
                pessoa_id,
                tipo_endereco,
                cep_id,
                bairro_id,
                logradouro_id,
                numero,
                complemento,
                principal
            )
            values
            (
                seq_enderecos.nextval,
                :pessoaId,
                0,
                :cepId,
                :bairroId,
                :logradouroId,
                :numero,
                :complemento,
                :principal
            )
        """)
                .setParameter("pessoaId", pessoaId)
                .setParameter("cepId", cepId)
                .setParameter("bairroId", bairroId)
                .setParameter("logradouroId", logradouroId)
                .setParameter("numero", numero)
                .setParameter("complemento", str(esc[COMPLEMENTO]))
                .setParameter("principal", pessoaNova ? "S" : "N")
                .executeUpdate();
    }

    private boolean possuiEndereco(Long pessoaId) {
        Number qtd = (Number) manager.createNativeQuery(
                        "select count(1) from dbo_ccm_pessoas.enderecos e where e.pessoa_id = :pessoaId")
                .setParameter("pessoaId", pessoaId)
                .getSingleResult();

        return qtd != null && qtd.longValue() > 0;
    }

    /*
     * Explica por que bairro ou logradouro da Escola não foram encontrados:
     * 1. não vinculado na unificação (BAIRROS_/LOGRADOUROS_UNIFICADO.*_ESCOLA);
     * 2. vinculado, mas sem CODIGO_CCM na consolidada (falta consolidação/carga final).
     */
    private String diagnosticarEndereco(
            Long cidade, Long distrito, Long bairro, Long bairroPrincipal, Long logradouro,
            Long bairroId, Long logradouroId) {

        StringBuilder motivo = new StringBuilder();

        if (logradouroId == null) {
            String nome = nomeOrigem("esco_logradouros", "logradouro", cidade, distrito, logradouro);
            String situacao = situacaoVinculoEscola("logradouros_unificado", "logradouro", cidade, distrito, logradouro);

            motivo.append("• Rua ").append(descricao(nome, logradouro)).append(": ")
                    .append(textoSituacao(situacao, "vinculada", "Logradouros"));
        }

        if (bairroId == null) {
            if (motivo.length() > 0) {
                motivo.append('\n');
            }

            if (bairro == null) {
                motivo.append(logradouroId == null
                        ? "• Bairro em branco na Escola. Ele é tirado do CEP da rua, mas a rua não foi encontrada."
                        : "• Bairro em branco na Escola e a rua não tem CEP com bairro no cadastro único."
                        + " Corrija o bairro na Escola ou cadastre o CEP da rua.");
            } else {
                // Se veio de BAIRROS_DUPLICADOS, o que falta é o vínculo do principal (CD_1).
                Long codigo = bairroPrincipal != null ? bairroPrincipal : bairro;
                String nome = nomeOrigem("esco_bairros", "bairro", cidade, distrito, codigo);
                String situacao = situacaoVinculoEscola("bairros_unificado", "bairro", cidade, distrito, codigo);

                motivo.append("• Bairro ").append(descricao(nome, codigo));
                if (bairroPrincipal != null) {
                    motivo.append(", principal do duplicado ").append(bairro);
                }
                motivo.append(": ")
                        .append(textoSituacao(situacao, "vinculado", "Bairros"));
            }
        }

        return motivo.toString();
    }

    private String descricao(String nome, Long codigoEscola) {
        return nome == null
                ? "cód. Escola " + codigoEscola
                : nome + " (cód. Escola " + codigoEscola + ")";
    }

    /*
     * Situação do código da Escola na unificação:
     *   VINCULADO - gravado na coluna *_ESCOLA do unificado;
     *   DUPLICADO - registrado no *_UNIFICADO_CTRL com STATUS = 'D';
     *   NAO_VINCULAR - registrado no *_UNIFICADO_CTRL com STATUS = 'N';
     *   PENDENTE - nenhum dos anteriores.
     */
    private String situacaoVinculoEscola(String tabela, String coluna, Long cidade, Long distrito, Long codigo) {
        Number qtd = (Number) manager.createNativeQuery(
                        "select count(1) from dbo_uni_pessoas." + tabela + " u"
                                + " where u.cidade_escola = :cidade"
                                + "   and u.distrito_escola = :distrito"
                                + "   and u." + coluna + "_escola = :codigo")
                .setParameter("cidade", cidade)
                .setParameter("distrito", distrito)
                .setParameter("codigo", codigo)
                .getSingleResult();

        if (qtd != null && qtd.longValue() > 0) {
            return "VINCULADO";
        }

        List<?> status = manager.createNativeQuery(
                        "select max(k.status) from dbo_uni_pessoas." + tabela + "_ctrl k"
                                + " where k.origem = 'ESCO'"
                                + "   and k.cidade_origem = :cidade"
                                + "   and k.distrito_origem = :distrito"
                                + "   and k." + coluna + "_origem = :codigo")
                .setParameter("cidade", cidade)
                .setParameter("distrito", distrito)
                .setParameter("codigo", codigo)
                .getResultList();

        Object st = status.isEmpty() ? null : status.get(0);
        String valor = st == null ? "" : st.toString().trim();

        if ("D".equals(valor)) return "DUPLICADO";
        if ("N".equals(valor)) return "NAO_VINCULAR";
        return "PENDENTE";
    }

    private String textoSituacao(String situacao, String vinculado, String tela) {
        return switch (situacao) {
            case "VINCULADO", "DUPLICADO" ->
                    vinculado + ", mas sem código CCM. Rode a Consolidação e a Carga final.";
            case "NAO_VINCULAR" ->
                    "marcado como \"Não vincular\" na unificação. Desfaça em Unifica Endereços › "
                            + tela + " (origem Escola) e vincule.";
            default ->
                    "não " + vinculado + ". Vincule em Unifica Endereços › " + tela + " (origem Escola).";
        };
    }

    private String nomeOrigem(String tabela, String coluna, Long cidade, Long distrito, Long codigo) {
        try {
            List<?> result = manager.createNativeQuery(
                            "select max(o.nome) from dbo_uni_pessoas." + tabela + " o"
                                    + " where o.cidade = :cidade"
                                    + "   and o.distrito = :distrito"
                                    + "   and o." + coluna + " = :codigo")
                    .setParameter("cidade", cidade)
                    .setParameter("distrito", distrito)
                    .setParameter("codigo", codigo)
                    .getResultList();

            return result.isEmpty() || result.get(0) == null ? null : result.get(0).toString().trim();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /*
     * Vínculo direto (coluna *_ESCOLA) ou duplicado (*_CTRL, STATUS = 'D').
     * Duas buscas em UNION ALL, cada uma pelo seu índice; um OR com subconsulta
     * faria o Oracle varrer a tabela unificada inteira a cada pessoa.
     */
    private Long buscarBairroCcm(Long cidade, Long distrito, Long bairro) {
        if (bairro == null) return null;

        List<?> result = manager.createNativeQuery("""
            select codigo_ccm
              from (
                    select b.codigo_ccm
                      from dbo_uni_pessoas.bairros_unificado bu
                      join dbo_uni_pessoas.bairros b
                        on b.cidade   = bu.cidade_correios
                       and b.distrito = bu.distrito_correios
                       and b.bairro = bu.bairro_correios
                     where bu.cidade_escola   = :cidade
                       and bu.distrito_escola = :distrito
                       and bu.bairro_escola   = :bairro
                       and b.codigo_ccm is not null
                    union all
                    select b.codigo_ccm
                      from dbo_uni_pessoas.bairros_unificado_ctrl k
                      join dbo_uni_pessoas.bairros_unificado bu
                        on bu.id = k.id_unificado
                      join dbo_uni_pessoas.bairros b
                        on b.cidade   = bu.cidade_correios
                       and b.distrito = bu.distrito_correios
                       and b.bairro = bu.bairro_correios
                     where k.origem          = 'ESCO'
                       and k.status          = 'D'
                       and k.cidade_origem   = :cidade
                       and k.distrito_origem = :distrito
                       and k.bairro_origem   = :bairro
                       and b.codigo_ccm is not null
                     order by 1
                   )
             where rownum = 1
        """)
                .setParameter("cidade", cidade)
                .setParameter("distrito", distrito)
                .setParameter("bairro", bairro)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    /*
     * Código do bairro principal (CD_1) quando o bairro da Escola aparece como
     * duplicado (CD_2..CD_6) em DBO_UNI_PESSOAS.BAIRROS_DUPLICADOS.
     */
    private Long buscarBairroPrincipalDuplicado(Long cidade, Long distrito, Long bairro) {
        List<?> result = manager.createNativeQuery("""
            select cd_1
              from (
                    select d.cd_1
                      from dbo_uni_pessoas.bairros_duplicados d
                     where d.banco = 'DBO_ESCOLA'
                       and d.cidade   = :cidade
                       and d.distrito = :distrito
                       and :bairro in (d.cd_2, d.cd_3, d.cd_4, d.cd_5, d.cd_6)
                       and d.cd_1 is not null
                       and d.cd_1 <> :bairro
                     order by d.id
                   )
             where rownum = 1
        """)
                .setParameter("cidade", cidade)
                .setParameter("distrito", distrito)
                .setParameter("bairro", bairro)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    /*
     * Bairro do CEP da rua (DBO_CCM_PESSOAS.CEPS), para pessoa da Escola sem bairro.
     * Ordem: CEP informado na Escola, faixa que contém o número, menor ID.
     */
    private Long buscarBairroPeloCepDaRua(Long logradouroId, Long cepInformado, Long numero) {
        List<?> result = manager.createNativeQuery("""
            select bairro_id
              from (
                    select c.bairro_id
                      from dbo_ccm_pessoas.ceps c
                     where c.logradouro_id = :logradouroId
                       and c.bairro_id is not null
                     order by
                       case when c.cep = :cepInformado then 0 else 1 end,
                       case
                         when :numero is not null
                          and c.numero_ini is not null
                          and c.numero_fim is not null
                          and :numero between c.numero_ini and c.numero_fim
                         then 0
                         else 1
                       end,
                       c.id
                   )
             where rownum = 1
        """)
                .setParameter("logradouroId", logradouroId)
                .setParameter("cepInformado", cepInformado)
                .setParameter("numero", numero)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    /*
     * Vínculo direto (coluna *_ESCOLA) ou duplicado (*_CTRL, STATUS = 'D').
     * Duas buscas em UNION ALL, cada uma pelo seu índice; um OR com subconsulta
     * faria o Oracle varrer a tabela unificada inteira a cada pessoa.
     */
    private Long buscarLogradouroCcm(Long cidade, Long distrito, Long logradouro) {
        if (logradouro == null) return null;

        List<?> result = manager.createNativeQuery("""
            select codigo_ccm
              from (
                    select l.codigo_ccm
                      from dbo_uni_pessoas.logradouros_unificado lu
                      join dbo_uni_pessoas.logradouros l
                        on l.cidade   = lu.cidade_correios
                       and l.distrito = lu.distrito_correios
                       and l.logradouro = lu.logradouro_correios
                     where lu.cidade_escola   = :cidade
                       and lu.distrito_escola = :distrito
                       and lu.logradouro_escola   = :logradouro
                       and l.codigo_ccm is not null
                    union all
                    select l.codigo_ccm
                      from dbo_uni_pessoas.logradouros_unificado_ctrl k
                      join dbo_uni_pessoas.logradouros_unificado lu
                        on lu.id = k.id_unificado
                      join dbo_uni_pessoas.logradouros l
                        on l.cidade   = lu.cidade_correios
                       and l.distrito = lu.distrito_correios
                       and l.logradouro = lu.logradouro_correios
                     where k.origem          = 'ESCO'
                       and k.status          = 'D'
                       and k.cidade_origem   = :cidade
                       and k.distrito_origem = :distrito
                       and k.logradouro_origem   = :logradouro
                       and l.codigo_ccm is not null
                     order by 1
                   )
             where rownum = 1
        """)
                .setParameter("cidade", cidade)
                .setParameter("distrito", distrito)
                .setParameter("logradouro", logradouro)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    /*
     * CEP com o mesmo bairro e logradouro (e o CEP informado), preferindo
     * a faixa do número; se não achar, pelo logradouro e número.
     */
    private Long buscarCepIdCompativel(Long cepInformado, Long bairroId, Long logradouroId, Long numero) {
        List<?> result = manager.createNativeQuery("""
            select id
              from (
                    select c.id
                      from dbo_ccm_pessoas.ceps c
                     where c.bairro_id = :bairroId
                       and c.logradouro_id = :logradouroId
                       and (:cepInformado is null or c.cep = :cepInformado)
                     order by
                       case
                         when :numero is not null
                          and c.numero_ini is not null
                          and c.numero_fim is not null
                          and :numero between c.numero_ini and c.numero_fim
                         then 0
                         else 1
                       end,
                       c.id
                   )
             where rownum = 1
        """)
                .setParameter("bairroId", bairroId)
                .setParameter("logradouroId", logradouroId)
                .setParameter("cepInformado", cepInformado)
                .setParameter("numero", numero)
                .getResultList();

        if (!result.isEmpty()) {
            return num(result.get(0));
        }

        if (numero == null) {
            return null;
        }

        result = manager.createNativeQuery("""
            select id
              from (
                    select c.id
                      from dbo_ccm_pessoas.ceps c
                     where c.logradouro_id = :logradouroId
                       and c.numero_ini is not null
                       and c.numero_fim is not null
                       and :numero between c.numero_ini and c.numero_fim
                     order by c.id
                   )
             where rownum = 1
        """)
                .setParameter("logradouroId", logradouroId)
                .setParameter("numero", numero)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    /*
     * Sem CEP compatível: usa o CEP da cidade da Escola, lido em
     * DBO_UNI_PESSOAS.CIDADES_UNIFICADO (CIDADE_ESCOLA) -> DBO_UNI_PESSOAS.CIDADES.CEP.
     * Com esse CEP procura a linha de DBO_CCM_PESSOAS.CEPS, preferindo o mesmo
     * logradouro, depois o mesmo bairro, depois qualquer uma.
     * Não cria linha em CEPS: se não houver, fica sem CEP.
     */
    private Long buscarCepIdDaCidade(Long cidadeEscola, Long bairroId, Long logradouroId) {
        String cepCidade = buscarCepCidadeEscola(cidadeEscola);
        if (cepCidade == null) return null;

        List<?> result = manager.createNativeQuery("""
            select id
              from (
                    select c.id
                      from dbo_ccm_pessoas.ceps c
                     where trim(c.cep) = :cep
                     order by
                       case
                         when c.logradouro_id = :logradouroId then 0
                         when c.bairro_id = :bairroId then 1
                         else 2
                       end,
                       c.id
                   )
             where rownum = 1
        """)
                .setParameter("cep", cepCidade)
                .setParameter("logradouroId", logradouroId)
                .setParameter("bairroId", bairroId)
                .getResultList();

        return result.isEmpty() ? null : num(result.get(0));
    }

    private String buscarCepCidadeEscola(Long cidadeEscola) {
        if (cidadeEscola == null) return null;

        List<?> result = manager.createNativeQuery("""
            select cep
              from (
                    select trim(to_char(c.cep)) cep
                      from dbo_uni_pessoas.cidades_unificado cu
                      join dbo_uni_pessoas.cidades c
                        on c.cidade = cu.cidade_correios
                     where cu.cidade_escola = :cidade
                       and c.cep is not null
                   )
             where rownum = 1
        """)
                .setParameter("cidade", cidadeEscola)
                .getResultList();

        return result.isEmpty() ? null : str(result.get(0));
    }

    /*-------------------- utilitários --------------------*/

    public Long num(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();

        String s = String.valueOf(o).trim();
        if (s.isEmpty()) return null;

        return Long.valueOf(s);
    }

    public Integer integer(Object o) {
        Long n = num(o);
        return n == null ? null : n.intValue();
    }

    public String str(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    public String upper(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }
}
