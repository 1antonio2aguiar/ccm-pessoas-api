package br.com.cc.pessoas.unificacao.escola.escRepository.escPessoa;

import br.com.cc.pessoas.unificacao.escola.escDto.EscPessoaDTO;
import br.com.cc.pessoas.unificacao.escola.escFilter.EscPessoaFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EscPessoaRepositoryCustom {

    Page<EscPessoaDTO> filtrarListaEscola(EscPessoaFilter filter, Pageable pageable);
}
