package br.com.cc.pessoas.unificacao.escola.escController;

import br.com.cc.pessoas.unificacao.escola.escDto.EscPessoaDTO;
import br.com.cc.pessoas.unificacao.escola.escFilter.EscPessoaFilter;
import br.com.cc.pessoas.unificacao.escola.escService.EscCargaPessoaCpfUnicoService;
import br.com.cc.pessoas.unificacao.escola.escService.EscCargaPessoaJaExisteCadUnicoService;
import br.com.cc.pessoas.unificacao.escola.escService.EscPessoaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/esc-pessoas")
@RequiredArgsConstructor
public class EscPessoaController {

    private final EscPessoaService service;
    private final EscCargaPessoaCpfUnicoService escCargaPessoaCpfUnicoService;
    private final EscCargaPessoaJaExisteCadUnicoService escCargaPessoaJaExisteCadUnicoService;

    /*
     * Lista as pessoas físicas da Escola com CPF único na Escola,
     * ainda não migradas e não marcadas como "não migrar".
     */
    @GetMapping
    public Page<EscPessoaDTO> filtrar(@ModelAttribute EscPessoaFilter filter, Pageable pageable) {
        return service.filtrarListaEscola(filter, pageable);
    }

    /*
     * CPF não existe no cadastro unificado: cria a pessoa nova.
     */
    @PostMapping("/processar-cpf-unico/{pessoaId}")
    public ResponseEntity<String> processarCpfUnico(@PathVariable Long pessoaId) {
        return ResponseEntity.ok(
                escCargaPessoaCpfUnicoService.processarPessoaUnica(pessoaId)
        );
    }

    /*
     * CPF já existe no cadastro unificado: vincula e completa.
     */
    @PostMapping("/processar-ja-existe-cad-unico/{pessoaId}")
    public ResponseEntity<String> processarJaExisteCadUnico(@PathVariable Long pessoaId) {
        return ResponseEntity.ok(
                escCargaPessoaJaExisteCadUnicoService.processarJaExisteCadUnico(pessoaId)
        );
    }
}
