package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuario", schema = "sigi")
@BatchSize(size = 50)
public class Usuario extends BaseEntity implements UserDetails {

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "cpf", length = 11)
    private String cpf;

    @Column(name = "senha", nullable = false)
    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_restricao", nullable = false, length = 50)
    private NivelRestricao nivelRestricao;

    @Column(name = "autorizacao_saude", nullable = false)
    private Boolean autorizacaoSaude = false;

    @Column(name = "acesso_ativo", nullable = false)
    private Boolean acessoAtivo = true;

    @Column(name = "token_version", nullable = false)
    private Integer tokenVersion = 1;

    @Column(name = "sistema", nullable = false)
    private Boolean sistema = Boolean.FALSE;

    public Usuario() {
    }

    public Usuario(String nome, String username, String senha, Role role, NivelRestricao nivelRestricao, Boolean autorizacaoSaude) {
        this.nome = nome;
        this.username = username;
        this.senha = senha;
        this.role = role;
        this.nivelRestricao = nivelRestricao;
        this.autorizacaoSaude = autorizacaoSaude != null ? autorizacaoSaude : false;
        this.acessoAtivo = true;
        this.tokenVersion = 1;
        this.sistema = Boolean.FALSE;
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
