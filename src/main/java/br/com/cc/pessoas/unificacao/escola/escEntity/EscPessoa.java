package br.com.cc.pessoas.unificacao.escola.escEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/*
 * Pessoas da Escola, lidas pelo sinônimo DBO_CCM_PESSOAS.ESCO_PESSOAS
 * (origem DBO_ESCOLA.PESSOAS). Somente leitura.
 */
@Entity
@Table(name = "ESCO_PESSOAS", schema = "DBO_CCM_PESSOAS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EscPessoa {

    @Id
    @Column(name = "PESSOA")
    private Long pessoa;

    @Column(name = "DIGITO")
    private Long digito;

    @Column(name = "NOME", nullable = false)
    private String nome;

    @Column(name = "NOME_REDUZIDO")
    private String nomeReduzido;

    @Column(name = "FISICA_JURIDICA", length = 1)
    private String fisicaJuridica;

    @Column(name = "DATA_CADASTRO")
    private LocalDateTime dataCadastro;

    @Column(name = "CGC_CPF")
    private Long cgcCpf;

    @Column(name = "TIPO_PESSOA")
    private Long tipoPessoa;

    @Column(name = "CIDADE")
    private Long cidade;

    @Column(name = "DISTRITO")
    private Long distrito;

    @Column(name = "BAIRRO")
    private Long bairro;

    @Column(name = "LOGRADOURO")
    private Long logradouro;

    @Column(name = "NUMERO")
    private Long numero;

    @Column(name = "COMPLEMENTO")
    private String complemento;

    @Column(name = "CEP")
    private Long cep;

    @Column(name = "DATA_NASCIMENTO")
    private LocalDateTime dataNascimento;

    @Column(name = "ESTADO_CIVIL")
    private String estadoCivil;

    @Column(name = "SEXO")
    private String sexo;

    @Column(name = "PAIS")
    private Long pais;

    @Column(name = "TIPO_DOCUMENTO")
    private Long tipoDocumento;

    @Column(name = "NUMERO_DOCTO")
    private String numeroDocto;

    @Column(name = "ORGAO_DOCTO")
    private String orgaoDocto;

    @Column(name = "EMISSAO_DOCTO")
    private LocalDateTime emissaoDocto;

    @Column(name = "TITULO_ELEITORAL")
    private Long tituloEleitoral;

    @Column(name = "ZONA")
    private Long zona;

    @Column(name = "SECAO")
    private Long secao;

    @Column(name = "MAE")
    private String mae;

    @Column(name = "PAI")
    private String pai;

    @Column(name = "TELEFONE")
    private Long telefone;

    @Column(name = "RECADO")
    private Long recado;

    @Column(name = "CELULAR")
    private Long celular;

    @Column(name = "FAX")
    private Long fax;

    @Column(name = "E_MAIL")
    private String email;

    @Column(name = "PAGINA_WEB")
    private String paginaWeb;

    @Column(name = "PROFISSAO")
    private Long profissao;

    @Column(name = "CIDADE_NASCIMENTO")
    private Long cidadeNascimento;

    @Column(name = "DISTRITO_NASCIMENTO")
    private Long distritoNascimento;

    @Column(name = "UF_NASCIMENTO")
    private String ufNascimento;

    @Column(name = "RG")
    private String rg;

    @Column(name = "CPF_PAI")
    private Long cpfPai;

    @Column(name = "CPF_MAE")
    private Long cpfMae;

    @Column(name = "CARTAO_SUS")
    private Long cartaoSus;

    @Column(name = "ALUNO_INEP")
    private String alunoInep;
}
