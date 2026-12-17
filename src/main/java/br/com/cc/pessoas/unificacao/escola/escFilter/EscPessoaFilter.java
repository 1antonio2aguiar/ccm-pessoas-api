package br.com.cc.pessoas.unificacao.escola.escFilter;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class EscPessoaFilter {

    private Long pessoa;
    private String nome;
    private Long cpf;
    private LocalDate dataNascimento;

    /*
     * UNICO_ESCOLA ou JA_EXISTE_CAD_UNICO.
     */
    private String statusCadastro;
}
