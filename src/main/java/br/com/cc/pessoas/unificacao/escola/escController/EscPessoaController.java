package br.com.cc.pessoas.unificacao.escola.escController;

import br.com.cc.pessoas.unificacao.escola.escDto.EscPessoaDTO;
import br.com.cc.pessoas.unificacao.escola.escFilter.EscPessoaFilter;
import br.com.cc.pessoas.unificacao.escola.escService.EscPessoaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/esc-pessoas")
@RequiredArgsConstructor
public class EscPessoaController {

    private final EscPessoaService service;

    /*
     * Lista as pessoas físicas da Escola com CPF único na Escola,
     * ainda não migradas e não marcadas como "não migrar".
     */
    @GetMapping
    public Page<EscPessoaDTO> filtrar(@ModelAttribute EscPessoaFilter filter, Pageable pageable) {
        return service.filtrarListaEscola(filter, pageable);
    }
}
