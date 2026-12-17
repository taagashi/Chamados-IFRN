package com.thaua.ifrn.chamados.business.services;

import com.thaua.ifrn.chamados.domain.enums.CalledStatus;
import com.thaua.ifrn.chamados.domain.enums.Role;
import com.thaua.ifrn.chamados.http.dto.request.CalledSolutionRequest;
import com.thaua.ifrn.chamados.http.dto.request.technicals.UpdateTechnicalRequest;
import com.thaua.ifrn.chamados.http.exceptions.CalledNotFoundException;
import com.thaua.ifrn.chamados.http.exceptions.InvalidCalledOperation;
import com.thaua.ifrn.chamados.persistence.entities.*;
import com.thaua.ifrn.chamados.persistence.mappers.CalledMapper;
import com.thaua.ifrn.chamados.persistence.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TechnicalOperationsTests {
    CalledRepository calleds;
    TechnicalRepository technicals;
    SectorRepository sectors;
    TechnicalService service;
    TechnicalEntity technical;

    @BeforeEach void setup() {
        calleds = mock(CalledRepository.class);
        technicals = mock(TechnicalRepository.class);
        sectors = mock(SectorRepository.class);
        service = new TechnicalService(calleds, technicals, mock(CalledMapper.class), sectors);
        technical = TechnicalEntity.builder().id(UUID.randomUUID()).role(Role.TECHNICAL)
                .sector(SectorEntity.builder().id(UUID.randomUUID()).build()).build();
    }

    @Test void assignsOpenCallWithoutPreviousTechnical() {
        UUID calledId = UUID.randomUUID();
        CalledEntity called = CalledEntity.builder().id(calledId).build();
        when(technicals.findById(technical.getId())).thenReturn(Optional.of(technical));
        when(calleds.findBySectorIdAndStatus(calledId, technical.getSector().getId(), CalledStatus.OPENED)).thenReturn(Optional.of(called));
        service.assign(technical, calledId);
        assertSame(technical, called.getTechnical());
        assertEquals(CalledStatus.SOLVING, called.getStatus());
        verify(calleds).save(called);
    }

    @Test void rejectsUnavailableCallWhenAssigning() {
        UUID calledId = UUID.randomUUID();
        when(technicals.findById(technical.getId())).thenReturn(Optional.of(technical));
        when(calleds.findBySectorIdAndStatus(calledId, technical.getSector().getId(), CalledStatus.OPENED)).thenReturn(Optional.empty());
        assertThrows(CalledNotFoundException.class, () -> service.assign(technical, calledId));
        verify(calleds, never()).save(any());
    }

    @Test void solutionIsRequired() {
        CalledEntity called = solvingCall();
        assertThrows(ResponseStatusException.class, () -> service.solve(technical, called.getId(), new CalledSolutionRequest(" ")));
        assertEquals(CalledStatus.SOLVING, called.getStatus());
        verify(calleds, never()).save(any());
    }

    @Test void resolvesAssignedCallWithSolution() {
        CalledEntity called = solvingCall();
        service.solve(technical, called.getId(), new CalledSolutionRequest("Resolvido"));
        assertEquals(CalledStatus.SOLVED, called.getStatus());
        assertEquals("Resolvido", called.getSolution());
        assertNotNull(called.getClosedDate());
    }

    @Test void cannotResolveOpenCall() {
        CalledEntity called = solvingCall();
        called.setStatus(CalledStatus.OPENED);
        assertThrows(InvalidCalledOperation.class, () -> service.solve(technical, called.getId(), new CalledSolutionRequest("Solução")));
        verify(calleds, never()).save(any());
    }

    @Test void cannotResolveAnotherTechnicalsCall() {
        UUID calledId = UUID.randomUUID();
        when(calleds.findByIdAndTechnicalId(calledId, technical.getId())).thenReturn(Optional.empty());
        assertThrows(CalledNotFoundException.class, () -> service.solve(technical, calledId, new CalledSolutionRequest("Solução")));
        verify(calleds, never()).save(any());
    }

    @Test void deactivationDisablesAccount() {
        when(technicals.findById(technical.getId())).thenReturn(Optional.of(technical));
        service.deactivate(technical.getId());
        assertFalse(technical.isActive());
        assertFalse(technical.isEnabled());
        verify(technicals).save(technical);
    }

    @Test void updatesTechnicalAndSectorWithoutChangingRole() {
        SectorEntity sector = SectorEntity.builder().id(UUID.randomUUID()).build();
        when(technicals.findById(technical.getId())).thenReturn(Optional.of(technical));
        when(sectors.findById(sector.getId())).thenReturn(Optional.of(sector));
        var response = service.update(technical.getId(), new UpdateTechnicalRequest("Nome", "test@example.com", sector.getId()));
        assertEquals("Nome", response.name());
        assertEquals(sector.getId(), response.sector().id());
        assertEquals(Role.TECHNICAL, response.role());
    }

    private CalledEntity solvingCall() {
        CalledEntity called = CalledEntity.builder().id(UUID.randomUUID()).status(CalledStatus.SOLVING).technical(technical).build();
        when(calleds.findByIdAndTechnicalId(called.getId(), technical.getId())).thenReturn(Optional.of(called));
        return called;
    }
}
