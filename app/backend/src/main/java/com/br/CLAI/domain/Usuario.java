package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

@Document(collection = "usuario")
public class Usuario extends BaseEntity implements UserDetails {

    @Field("nome")
    private String nome;

    @Field("username")
    private String username;

    @Field("username_normalizado")
    private String usernameNormalizado;

    @Field("cpf")
    private String cpf;

    @Field("senha")
    private String senha;

    @Field("role")
    private Role role;

    @Field("nivel_restricao")
    private NivelRestricao nivelRestricao;

    @Field("autorizacao_saude")
    private Boolean autorizacaoSaude = false;

    @Field("acesso_ativo")
    private Boolean acessoAtivo = true;

    @Field("token_version")
    private Integer tokenVersion = 1;

    @Field("sistema")
    private Boolean sistema = Boolean.FALSE;

    public Usuario() {
    }

    public Usuario(String nome, String username, String senha, Role role, NivelRestricao nivelRestricao, Boolean autorizacaoSaude) {
        this.nome = nome;
        setUsername(username);
        this.senha = senha;
        this.role = role;
        this.nivelRestricao = nivelRestricao;
        this.autorizacaoSaude = autorizacaoSaude != null ? autorizacaoSaude : false;
        this.acessoAtivo = true;
        this.tokenVersion = 1;
        this.sistema = Boolean.FALSE;
    }

    public void sincronizarCamposNormalizados() {
        this.usernameNormalizado = this.username != null
                ? this.username.trim().toLowerCase(Locale.ROOT)
                : null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        if (this.role != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
        }
        if (this.nivelRestricao != null) {
            authorities.add(new SimpleGrantedAuthority("REST_" + this.nivelRestricao.name()));
        }
        if (Boolean.TRUE.equals(this.autorizacaoSaude)) {
            authorities.add(new SimpleGrantedAuthority("AUTH_SAUDE"));
        }
        return authorities;
    }

    @Override
    public String getPassword() {
        return this.senha;
    }

    @Override
    public String getUsername() {
        return this.username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return Boolean.TRUE.equals(this.acessoAtivo);
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(this.acessoAtivo);
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setUsername(String username) {
        this.username = username;
        sincronizarCamposNormalizados();
    }

    public String getUsernameNormalizado() {
        return usernameNormalizado;
    }

    public void setUsernameNormalizado(String usernameNormalizado) {
        this.usernameNormalizado = usernameNormalizado;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public NivelRestricao getNivelRestricao() {
        return nivelRestricao;
    }

    public void setNivelRestricao(NivelRestricao nivelRestricao) {
        this.nivelRestricao = nivelRestricao;
    }

    public Boolean getAutorizacaoSaude() {
        return autorizacaoSaude;
    }

    public void setAutorizacaoSaude(Boolean autorizacaoSaude) {
        this.autorizacaoSaude = autorizacaoSaude;
    }

    public Boolean getAcessoAtivo() {
        return acessoAtivo;
    }

    public void setAcessoAtivo(Boolean acessoAtivo) {
        this.acessoAtivo = acessoAtivo;
    }

    public Integer getTokenVersion() {
        return tokenVersion;
    }

    public void setTokenVersion(Integer tokenVersion) {
        this.tokenVersion = tokenVersion;
    }

    public Boolean getSistema() {
        return sistema;
    }

    public void setSistema(Boolean sistema) {
        this.sistema = sistema;
    }

    public void incrementarTokenVersion() {
        if (this.tokenVersion == null) {
            this.tokenVersion = 1;
        }
        this.tokenVersion++;
    }
}
