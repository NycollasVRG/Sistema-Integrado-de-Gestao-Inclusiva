package com.br.CLAI.service;

import com.br.CLAI.dto.response.IndicadorRespostaDTO;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IndicadorReutilizavelService {

    private final IndicadorReutilizavelRepository repository;

    public IndicadorReutilizavelService(IndicadorReutilizavelRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<IndicadorRespostaDTO> listar() {
        // O SoftDeleteMongoRepository oculta automaticamente documentos com deleted=true.
        return repository.findAll(Sort.by(Sort.Direction.ASC, "nome"))
                .stream()
                .map(indicador -> new IndicadorRespostaDTO(
                        indicador.getId(), indicador.getNome(), indicador.getDescricao()))
                .toList();
    }
}
