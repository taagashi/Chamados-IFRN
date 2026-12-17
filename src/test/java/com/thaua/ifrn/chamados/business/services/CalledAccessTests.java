package com.thaua.ifrn.chamados.business.services;

import com.thaua.ifrn.chamados.domain.enums.Role;
import com.thaua.ifrn.chamados.http.dto.request.interactions.CreateInteractionRequest;
import com.thaua.ifrn.chamados.http.exceptions.CalledNotFoundException;
import com.thaua.ifrn.chamados.http.exceptions.CalledAccessDeniedException;
import com.thaua.ifrn.chamados.http.controllers.CalledController;
import com.thaua.ifrn.chamados.persistence.entities.*;
import com.thaua.ifrn.chamados.persistence.mappers.CalledMapper;
import com.thaua.ifrn.chamados.persistence.repositories.*;
import jakarta.persistence.criteria.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CalledAccessTests {
    CalledRepository repository;
    TechnicalRepository technicals;
    CalledService service;
    CalledMapper mapper;

    @BeforeEach void setup() {
        repository = mock(CalledRepository.class);
        technicals = mock(TechnicalRepository.class);
        mapper = mock(CalledMapper.class);
        service = new CalledService(repository, mock(CategoryRepository.class), mapper, technicals);
    }

    @Test void requesterCannotListAnotherUsersCalls() {
        UserEntity requester = user(Role.REQUESTER);
        assertThrows(AccessDeniedException.class, () -> service.listByUser(requester, UUID.randomUUID(), Pageable.unpaged()));
        verifyNoInteractions(repository);
    }

    @Test void cannotInteractWithUnrelatedCall() {
        UserEntity requester = user(Role.REQUESTER);
        UUID calledId = UUID.randomUUID();
        when(repository.findByIdAndUserId(calledId, requester.getId())).thenReturn(Optional.empty());
        assertThrows(CalledNotFoundException.class, () -> service.interact(requester, calledId, new CreateInteractionRequest("text")));
        verify(repository, never()).save(any());
    }

    @Test void requesterCanReadOwnCall() {
        UserEntity requester = user(Role.REQUESTER);
        CalledEntity called = call(requester, UUID.randomUUID());
        service.fetch(requester, called.getId());
        verify(mapper).mapWithInteractions(called);
    }

    @Test void requesterCannotReadAnotherRequestersCall() {
        CalledEntity called = call(user(Role.REQUESTER), UUID.randomUUID());
        assertThrows(CalledAccessDeniedException.class, () -> service.fetch(user(Role.REQUESTER), called.getId()));
        verifyNoInteractions(mapper);
    }

    @Test void technicalCanReadCallFromOwnSector() {
        TechnicalEntity technical = technical();
        CalledEntity called = call(user(Role.REQUESTER), technical.getSector().getId());
        service.fetch(technical, called.getId());
        verify(mapper).mapWithInteractions(called);
    }

    @Test void technicalCannotReadCallFromAnotherSector() {
        TechnicalEntity technical = technical();
        CalledEntity called = call(user(Role.REQUESTER), UUID.randomUUID());
        assertThrows(CalledAccessDeniedException.class, () -> service.fetch(technical, called.getId()));
        verifyNoInteractions(mapper);
    }

    @Test void adminCanReadAnyCall() {
        CalledEntity called = call(user(Role.REQUESTER), UUID.randomUUID());
        service.fetch(user(Role.ADMIN), called.getId());
        verify(mapper).mapWithInteractions(called);
        verifyNoInteractions(technicals);
    }

    @Test void nonexistentCallStillReturnsNotFound() {
        UUID calledId = UUID.randomUUID();
        when(repository.findByIdWithInteractions(calledId)).thenReturn(Optional.empty());
        assertThrows(CalledNotFoundException.class, () -> service.fetch(user(Role.REQUESTER), calledId));
        verifyNoInteractions(mapper);
    }

    @Test void accessDeniedExceptionIsHandledAsForbidden() throws Exception {
        CalledService mockService = mock(CalledService.class);
        UUID calledId = UUID.randomUUID();
        when(mockService.fetch(any(), eq(calledId))).thenThrow(new CalledAccessDeniedException());
        standaloneSetup(new CalledController(mockService)).build()
                .perform(get("/calleds/" + calledId))
                .andExpect(status().isForbidden())
                .andExpect(status()
                        .reason("Você não tem permissão para consultar este chamado"));
    }

    @Test void listingIncludesOwnerConstraint() {
        UserEntity requester = user(Role.REQUESTER);
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
        service.list(requester, Pageable.unpaged(), null, null, null, null, null, null, null, null, null);
        ArgumentCaptor<Specification<CalledEntity>> captor = ArgumentCaptor.forClass(Specification.class);
        verify(repository).findAll(captor.capture(), any(Pageable.class));
        Root<CalledEntity> root = mock(Root.class, RETURNS_DEEP_STUBS);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        captor.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);
        verify(cb).equal(root.get("requester").get("id"), requester.getId());
    }

    private CalledEntity call(UserEntity requester, UUID sectorId) {
        CategoryEntity category = new CategoryEntity();
        category.setSector(SectorEntity.builder().id(sectorId).build());
        CalledEntity called = CalledEntity.builder().id(UUID.randomUUID()).requester(requester).category(category).build();
        when(repository.findByIdWithInteractions(called.getId())).thenReturn(Optional.of(called));
        return called;
    }

    private TechnicalEntity technical() {
        TechnicalEntity technical = TechnicalEntity.builder().id(UUID.randomUUID()).role(Role.TECHNICAL)
                .sector(SectorEntity.builder().id(UUID.randomUUID()).build()).build();
        when(technicals.findById(technical.getId())).thenReturn(Optional.of(technical));
        return technical;
    }

    private UserEntity user(Role role) { return UserEntity.builder().id(UUID.randomUUID()).role(role).build(); }
}
