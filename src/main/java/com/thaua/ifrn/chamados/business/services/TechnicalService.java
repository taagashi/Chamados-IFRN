package com.thaua.ifrn.chamados.business.services;

import com.thaua.ifrn.chamados.domain.enums.CalledStatus;
import com.thaua.ifrn.chamados.http.dto.request.CalledSolutionRequest;
import com.thaua.ifrn.chamados.http.dto.request.technicals.UpdateTechnicalRequest;
import com.thaua.ifrn.chamados.http.dto.response.calleds.CalledResponse;
import com.thaua.ifrn.chamados.http.dto.response.technicals.TechnicalResponse;
import com.thaua.ifrn.chamados.http.dto.response.technicals.TechnicalSectorResponse;
import com.thaua.ifrn.chamados.http.exceptions.CalledNotFoundException;
import com.thaua.ifrn.chamados.http.exceptions.InvalidCalledOperation;
import com.thaua.ifrn.chamados.http.exceptions.SectorNotFoundException;
import com.thaua.ifrn.chamados.http.exceptions.TechnicalNotFoundException;
import com.thaua.ifrn.chamados.persistence.entities.CalledEntity;
import com.thaua.ifrn.chamados.persistence.entities.TechnicalEntity;
import com.thaua.ifrn.chamados.persistence.entities.UserEntity;
import com.thaua.ifrn.chamados.persistence.mappers.CalledMapper;
import com.thaua.ifrn.chamados.persistence.repositories.CalledRepository;
import com.thaua.ifrn.chamados.persistence.repositories.SectorRepository;
import com.thaua.ifrn.chamados.persistence.repositories.TechnicalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TechnicalService {
    private final CalledRepository calledRepository;
    private final TechnicalRepository technicalRepository;
    private final CalledMapper calledMapper;
    private final SectorRepository sectorRepository;

    @Transactional
    public CalledResponse assign(UserEntity currentUser, UUID calledId) {
        TechnicalEntity technicalFound = this.technicalRepository.findById(currentUser.getId())
                .orElseThrow(TechnicalNotFoundException::new);

        CalledEntity calledFound = this.calledRepository.findBySectorIdAndStatus(calledId, technicalFound.getSector().getId(), CalledStatus.OPENED)
                .orElseThrow(CalledNotFoundException::new);

        calledFound.moveToSolving();
        calledFound.setTechnical(technicalFound);

        return this.calledMapper.map(this.calledRepository.save(calledFound));
    }

    @Transactional
    public CalledResponse solve(UserEntity userEntity, UUID calledId, CalledSolutionRequest request) {
        CalledEntity calledFound = this.calledRepository.findByIdAndTechnicalId(calledId, userEntity.getId())
                .orElseThrow(CalledNotFoundException::new);

        if (calledFound.isNotSolving()) throw new InvalidCalledOperation("Não é possível resolver um chamado que não está em atendimento");

        if (request.solution() == null || request.solution().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a solução do chamado");
        }
        calledFound.setSolution(request.solution());
        calledFound.moveToSolved();
        calledFound.setClosedDate(LocalDateTime.now());

        return this.calledMapper.map(this.calledRepository.save(calledFound));
    }

    @Transactional
    public TechnicalResponse update(UUID technicalId, UpdateTechnicalRequest request) {
        TechnicalEntity technical = technicalRepository.findById(technicalId)
                .orElseThrow(TechnicalNotFoundException::new);
        if (request.name() == null || request.name().isBlank() || request.email() == null || request.email().isBlank() || request.sectorId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe nome, email e setor do técnico");
        }
        technical.setSector(sectorRepository.findById(request.sectorId()).orElseThrow(SectorNotFoundException::new));
        technical.setName(request.name());
        technical.setEmail(request.email());
        technicalRepository.save(technical);
        return new TechnicalResponse(technical.getId(), technical.getName(), technical.getEmail(),
                technical.getRegistration(), technical.isActive(),
                new TechnicalSectorResponse(technical.getSector().getId(), technical.getSector().getName(), technical.getSector().getAcronym()), technical.getRole());
    }

    @Transactional
    public void deactivate(UUID technicalId) {
        TechnicalEntity technical = technicalRepository.findById(technicalId)
                .orElseThrow(TechnicalNotFoundException::new);
        technical.setActive(false);
        technicalRepository.save(technical);
    }
}
