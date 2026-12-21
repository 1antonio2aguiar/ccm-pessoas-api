package br.com.cc.pessoas.entity.enuns;

public enum Cor {
    NAO_DECLARADA(0,"NÃO DECLARADA"),
    BRANCA(1,"BRANCA"),
    PRETA(2,"PRETA"),
    PARDA(3,"PARDA"),
    AMARELA(4,"AMARELA"),
    INDIGENA(5,"INDÍGENA");
    private final Integer codigo;
    private final String descricao;

    private Cor(int codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    public int getCodigo() {
        return codigo;
    }
    public String getDescricao() { return descricao; }

    // static pode chamar se que o obj seja instanciado.
    public static Cor toCorEnum(Integer codigo) {
        if(codigo == null) return null;

        for (Cor tp : Cor.values()) {
            if(codigo.equals(tp.getCodigo())) {
                return tp;
            }
        }
        throw new IllegalArgumentException("Cor inválida " + codigo);
    }
}
