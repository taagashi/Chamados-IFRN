package com.thaua.ifrn.chamados.business.services;

import com.thaua.ifrn.chamados.persistence.entities.*;
import com.thaua.ifrn.chamados.persistence.repositories.*;
import com.thaua.ifrn.chamados.persistence.mappers.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.Optional;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class ResourceDeletionTests {
    CategoryRepository categories;
    SectorRepository sectors;
    TechnicalRepository technicals;
    CalledRepository calleds;
    CategoryService categoryService;
    SectorService sectorService;

    @BeforeEach void setup() {
        categories = mock(CategoryRepository.class);
        sectors = mock(SectorRepository.class);
        technicals = mock(TechnicalRepository.class);
        calleds = mock(CalledRepository.class);
        categoryService = new CategoryService(categories, sectors, mock(CategoryMapper.class), calleds);
        sectorService = new SectorService(sectors, mock(SectorMapper.class), categories, technicals);
    }

    @Test void refusesCategoryWithCalls() {
        CategoryEntity category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        when(categories.findById(category.getId())).thenReturn(Optional.of(category));
        when(calleds.existsByCategoryId(category.getId())).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class, () -> categoryService.delete(category.getId())).getStatusCode());
        verify(categories, never()).delete(category);
    }

    @Test void deletesUnusedCategory() {
        CategoryEntity category = new CategoryEntity();
        category.setId(UUID.randomUUID());
        when(categories.findById(category.getId())).thenReturn(Optional.of(category));
        categoryService.delete(category.getId());
        verify(categories).delete(category);
    }

    @Test void refusesSectorWithTechnicals() {
        SectorEntity sector = SectorEntity.builder().id(UUID.randomUUID()).build();
        when(sectors.findById(sector.getId())).thenReturn(Optional.of(sector));
        when(technicals.existsBySectorId(sector.getId())).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class, () -> sectorService.delete(sector.getId())).getStatusCode());
        verify(sectors, never()).delete(sector);
    }

    @Test void refusesSectorWithCategories() {
        SectorEntity sector = SectorEntity.builder().id(UUID.randomUUID()).build();
        when(sectors.findById(sector.getId())).thenReturn(Optional.of(sector));
        when(categories.existsBySectorId(sector.getId())).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> sectorService.delete(sector.getId()));
        verify(sectors, never()).delete(sector);
    }

    @Test void deletesUnusedSector() {
        SectorEntity sector = SectorEntity.builder().id(UUID.randomUUID()).build();
        when(sectors.findById(sector.getId())).thenReturn(Optional.of(sector));
        sectorService.delete(sector.getId());
        verify(sectors).delete(sector);
    }
}
