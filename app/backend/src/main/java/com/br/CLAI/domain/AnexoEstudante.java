package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.domain.enums.TipoClassificacaoAnexo;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.LinkedHashSet;
import java.util.Set;

@Document(collection = "anexo_estudante")
public class AnexoEstudante extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @Field("nome_original")
    private String nomeOriginal;

    @Field("content_type")
    private String contentType;

    @Field("tamanho_bytes")
    private Long tamanhoBytes;

    @Field("classificacao")
    private TipoClassificacaoAnexo classificacao;

    @Field("criptografado")
    private Boolean criptografado = false;

    @Field("caminho_armazenamento")
    private String caminhoArmazenamento;

    @Field("iv")
    private String iv;

    /**
     * Cargos (Roles) explicitamente liberados pela Coordenação da CLAI para visualizar/baixar
     * este anexo quando classificado como LAUDO_MEDICO. Embutido diretamente no documento.
     */
    @Field("roles_permitidas")
    private Set<Role> rolesPermitidas = new LinkedHashSet<>();

    public AnexoEstudante() {
    }

    public AnexoEstudante(
            Aluno aluno,
            String nomeOriginal,
            String contentType,
            Long tamanhoBytes,
            TipoClassificacaoAnexo classificacao,
            Boolean criptografado,
            String caminhoArmazenamento,
            String iv
    ) {
        this.aluno = aluno;
        this.nomeOriginal = nomeOriginal;
        this.contentType = contentType;
        this.tamanhoBytes = tamanhoBytes;
        this.classificacao = classificacao;
        this.criptografado = criptografado != null ? criptografado : false;
        this.caminhoArmazenamento = caminhoArmazenamento;
        this.iv = iv;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public String getNomeOriginal() {
        return nomeOriginal;
    }

    public void setNomeOriginal(String nomeOriginal) {
        this.nomeOriginal = nomeOriginal;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getTamanhoBytes() {
        return tamanhoBytes;
    }

    public void setTamanhoBytes(Long tamanhoBytes) {
        this.tamanhoBytes = tamanhoBytes;
    }

    public TipoClassificacaoAnexo getClassificacao() {
        return classificacao;
    }

    public void setClassificacao(TipoClassificacaoAnexo classificacao) {
        this.classificacao = classificacao;
    }

    public Boolean getCriptografado() {
        return criptografado;
    }

    public void setCriptografado(Boolean criptografado) {
        this.criptografado = criptografado;
    }

    public boolean isCriptografado() {
        return Boolean.TRUE.equals(this.criptografado);
    }

    public String getCaminhoArmazenamento() {
        return caminhoArmazenamento;
    }

    public void setCaminhoArmazenamento(String caminhoArmazenamento) {
        this.caminhoArmazenamento = caminhoArmazenamento;
    }

    public String getIv() {
        return iv;
    }

    public void setIv(String iv) {
        this.iv = iv;
    }

    public Set<Role> getRolesPermitidas() {
        return rolesPermitidas;
    }

    public void setRolesPermitidas(Set<Role> rolesPermitidas) {
        this.rolesPermitidas = rolesPermitidas != null ? new LinkedHashSet<>(rolesPermitidas) : new LinkedHashSet<>();
    }

    public boolean isRolePermitidaParaLaudo(Role role) {
        if (role == null) {
            return false;
        }
        if (role == Role.COORDENADOR) {
            return true;
        }
        return rolesPermitidas != null && rolesPermitidas.contains(role);
    }
}
