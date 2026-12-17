package com.thaua.ifrn.chamados.business.services;

import com.thaua.ifrn.chamados.domain.enums.CalledStatus;
import com.thaua.ifrn.chamados.domain.enums.Priority;
import com.thaua.ifrn.chamados.domain.enums.Role;
import com.thaua.ifrn.chamados.http.dto.request.calleds.CalledRequest;
import com.thaua.ifrn.chamados.http.dto.request.interactions.CreateInteractionRequest;
import com.thaua.ifrn.chamados.http.dto.response.calleds.CalledResponse;
import com.thaua.ifrn.chamados.http.dto.response.calleds.CalledWithInteractionsResponse;
import com.thaua.ifrn.chamados.http.exceptions.CalledNotFoundException;
import com.thaua.ifrn.chamados.http.exceptions.CalledAccessDeniedException;
import com.thaua.ifrn.chamados.http.exceptions.CategoryNotFoundException;
import com.thaua.ifrn.chamados.http.exceptions.InvalidCalledOperation;
import com.thaua.ifrn.chamados.persistence.entities.*;
import com.thaua.ifrn.chamados.persistence.mappers.CalledMapper;
import com.thaua.ifrn.chamados.persistence.repositories.CalledRepository;
import com.thaua.ifrn.chamados.persistence.repositories.CategoryRepository;
import com.thaua.ifrn.chamados.persistence.repositories.TechnicalRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CalledService {
    private final CalledRepository calledRepository;
    private final CategoryRepository categoryRepository;
    private final CalledMapper calledMapper;
    private final TechnicalRepository technicalRepository;

    public CalledResponse openCalled(UserEntity currentUser, CalledRequest request) {
        CategoryEntity categoryFound = this.categoryRepository.findById(request.categoryId())
                .orElseThrow(CategoryNotFoundException::new);

        CalledEntity preSaved = this.calledMapper.map(request);
        preSaved.setRequester(currentUser);
        preSaved.setCategory(categoryFound);

        return this.calledMapper.map(this.calledRepository.save(preSaved));
    }

    @Transactional(readOnly = true)
    public CalledWithInteractionsResponse fetch(UserEntity currentUser, UUID calledId) {
        CalledEntity calledFound = this.calledRepository.findByIdWithInteractions(calledId)
                .orElseThrow(CalledNotFoundException::new);

        if (currentUser.getRole() == Role.REQUESTER
                && !calledFound.getRequester().getId().equals(currentUser.getId())) {
            throw new CalledAccessDeniedException();
        }
        if (currentUser.getRole() == Role.TECHNICAL) {
            TechnicalEntity technical = this.technicalRepository.findById(currentUser.getId())
                    .orElseThrow(CalledAccessDeniedException::new);
            if (!calledFound.getCategory().getSector().getId().equals(technical.getSector().getId())) {
                throw new CalledAccessDeniedException();
            }
        }

        return this.calledMapper.mapWithInteractions(calledFound);
    }

    public Page<CalledResponse> list(UserEntity currentUser, Pageable pageable, String title, String description, String place, Priority priority, CalledStatus status, String solution, String requesterName, String technicalName, String categoryName) {
        Specification<CalledEntity> byTitle = ((root, query, criteriaBuilder) ->
                (title == null || title.isBlank())
                ? criteriaBuilder.conjunction()
                : criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("title")),
                        "%" + title + "%"
                )
        );

        Specification<CalledEntity> byDescription = ((root, query, criteriaBuilder) ->
                (description == null || description.isBlank())
                        ? criteriaBuilder.conjunction()
                        : criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("description")),
                        "%" + description + "%"
                )
        );

        Specification<CalledEntity> byPlace = ((root, query, criteriaBuilder) ->
                (place == null || place.isBlank())
                        ? criteriaBuilder.conjunction()
                        : criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("place")),
                        "%" + place + "%"
                )
        );

        Specification<CalledEntity> byPriority = ((root, query, criteriaBuilder) ->
                (priority == null)
                        ? criteriaBuilder.conjunction()
                        : criteriaBuilder.equal(root.get("priority"), priority)
        );

        Specification<CalledEntity> byStatus = ((root, query, criteriaBuilder) ->
                (status == null)
                        ? criteriaBuilder.conjunction()
                        : criteriaBuilder.equal(root.get("status"), status)
        );

        Specification<CalledEntity> bySolution  = ((root, query, criteriaBuilder) ->
                (solution == null || solution.isBlank())
                        ? criteriaBuilder.conjunction()
                        : criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("solution")),
                        "%" + solution + "%"
                )
        );

        Specification<CalledEntity> byRequester = (root, query, criteriaBuilder) -> {
            if (requesterName == null || requesterName.isBlank()) return criteriaBuilder.conjunction();

            Join<CalledEntity, UserEntity> user = root.join("requester");

            return criteriaBuilder.like(
                    criteriaBuilder.lower(user.get("name")),
                    "%" + requesterName + "%"
            );
        };

        Specification<CalledEntity> byTechnical = (root, query, criteriaBuilder) -> {
            if (technicalName == null || technicalName.isBlank()) return criteriaBuilder.conjunction();

            Join<CalledEntity, TechnicalEntity> technical = root.join("technical");

            return criteriaBuilder.like(
                    criteriaBuilder.lower(technical.get("name")),
                    "%" + technicalName + "%"
            );
        };

        Specification<CalledEntity> byCategory = (root, query, criteriaBuilder) -> {
            if (categoryName == null || categoryName.isBlank()) return criteriaBuilder.conjunction();

            Join<CalledEntity, CategoryEntity> category = root.join("category");

            return criteriaBuilder.like(
                    criteriaBuilder.lower(category.get("name")),
                    "%" + categoryName + "%"
            );
        };

        Specification<CalledEntity> specification = visibleTo(currentUser).and(byTitle).and(byDescription)
                .and(byPlace)
                .and(byPriority)
                .and(byStatus)
                .and(bySolution)
                .and(byRequester)
                .and(byTechnical)
                .and(byCategory);
        
        return this.calledRepository.findAll(specification, pageable)
                .map(this.calledMapper::map);
    }

    public Page<CalledResponse> listByUser(UserEntity currentUser, UUID userId, Pageable pageable) {
        if (currentUser.getRole() == Role.REQUESTER && !currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("Você só pode consultar seus próprios chamados");
        }
        Specification<CalledEntity> byUser = (root, query, cb) -> cb.or(
                cb.equal(root.get("requester").get("id"), userId),
                cb.equal(root.join("technical", JoinType.LEFT).get("id"), userId));
        return this.calledRepository.findAll(visibleTo(currentUser).and(byUser), pageable)
                .map(this.calledMapper::map);
    }

    private Specification<CalledEntity> visibleTo(UserEntity currentUser) {
        return switch (currentUser.getRole()) {
            case ADMIN -> (root, query, cb) -> cb.conjunction();
            case REQUESTER -> (root, query, cb) -> cb.equal(root.get("requester").get("id"), currentUser.getId());
            case TECHNICAL -> {
                TechnicalEntity technical = technicalRepository.findById(currentUser.getId())
                        .orElseThrow(() -> new AccessDeniedException("Técnico não encontrado"));
                UUID sectorId = technical.getSector().getId();
                yield (root, query, cb) -> cb.equal(root.get("category").get("sector").get("id"), sectorId);
            }
        };
    }

    public CalledResponse cancel(UserEntity currentUser, UUID calledId) {
        CalledEntity calledFound = this.calledRepository.findByIdAndRequesterId(calledId, currentUser.getId())
                .orElseThrow(CalledNotFoundException::new);

        if (calledFound.isNotOpen()) throw new InvalidCalledOperation("Não é possível cancelar um chamado que não está aberto");

        calledFound.moveToCancelled();

        return this.calledMapper.map(this.calledRepository.save(calledFound));
    }

    @Transactional
    public CalledWithInteractionsResponse interact(UserEntity userEntity, UUID calledId, CreateInteractionRequest request) {
        CalledEntity calledFound = this.calledRepository.findByIdAndUserId(calledId, userEntity.getId())
                .orElseThrow(CalledNotFoundException::new);

        InteractionEntity newInteraction = InteractionEntity.builder()
                .text(request.text())
                .author(userEntity)
                .called(calledFound)
                .build();

        if (calledFound.getInteractions() == null || calledFound.getInteractions().isEmpty()) {
            calledFound.setInteractions(new ArrayList<>());
        }

        calledFound.getInteractions().add(newInteraction);

        return this.calledMapper.mapWithInteractions(this.calledRepository.save(calledFound));
    }
}
