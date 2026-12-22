package br.com.cc.pessoas.unificacao.escola.escRepository;

import br.com.cc.pessoas.unificacao.escola.escEntity.EscPessoa;
import br.com.cc.pessoas.unificacao.escola.escRepository.escPessoa.EscPessoaRepositoryCustom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EscPessoaRepository extends JpaRepository<EscPessoa, Long>, EscPessoaRepositoryCustom {
}
