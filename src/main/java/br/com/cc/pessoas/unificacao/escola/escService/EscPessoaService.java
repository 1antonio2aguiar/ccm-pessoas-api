package br.com.cc.pessoas.unificacao.escola.escService;

import br.com.cc.pessoas.unificacao.escola.escDto.EscPessoaDTO;
import br.com.cc.pessoas.unificacao.escola.escFilter.EscPessoaFilter;
import br.com.cc.pessoas.unificacao.escola.escRepository.EscPessoaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EscPessoaService {

    private final EscPessoaRepository repository;

    public Page<EscPessoaDTO> filtrarListaEscola(EscPessoaFilter filter, Pageable pageable) {
        return repository.filtrarListaEscola(filter, pageable);
    }
}
