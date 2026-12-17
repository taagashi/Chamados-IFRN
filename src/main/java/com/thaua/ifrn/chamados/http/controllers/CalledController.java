package com.thaua.ifrn.chamados.http.controllers;

import com.thaua.ifrn.chamados.business.services.CalledService;
import com.thaua.ifrn.chamados.domain.enums.CalledStatus;
import com.thaua.ifrn.chamados.domain.enums.Priority;
import com.thaua.ifrn.chamados.http.dto.request.interactions.CreateInteractionRequest;
import com.thaua.ifrn.chamados.http.dto.response.calleds.CalledResponse;
import com.thaua.ifrn.chamados.http.dto.response.calleds.CalledWithInteractionsResponse;
import com.thaua.ifrn.chamados.persistence.entities.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/calleds")
@RequiredArgsConstructor
public class CalledController {
    private final CalledService calledService;

    @PostMapping("{calledId}/interactions")
    public ResponseEntity<CalledWithInteractionsResponse> interact(
            @AuthenticationPrincipal UserEntity userEntity,
            @PathVariable UUID calledId,
            @RequestBody CreateInteractionRequest request
    ) {
        return ResponseEntity.ok(this.calledService.interact(userEntity, calledId, request));
    }

    @GetMapping("/{calledId}")
    public ResponseEntity<CalledWithInteractionsResponse> fetch(@AuthenticationPrincipal UserEntity currentUser, @PathVariable UUID calledId) {
        return ResponseEntity.ok(this.calledService.fetch(currentUser, calledId));
    }

    @GetMapping
    public ResponseEntity<Page<CalledResponse>> list(
            @AuthenticationPrincipal UserEntity currentUser,
            @ParameterObject @PageableDefault Pageable pageable,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String place,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false)CalledStatus status,
            @RequestParam(required = false) String solution,
            @RequestParam(required = false) String requester,
            @RequestParam(required = false) String technical,
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(this.calledService.list(currentUser, pageable, title, description, place, priority, status, solution, requester, technical, category));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<Page<CalledResponse>> listByUser(
            @AuthenticationPrincipal UserEntity currentUser,
            @PathVariable UUID userId,
            @ParameterObject @PageableDefault Pageable pageable
    ) {
        return ResponseEntity.ok(this.calledService.listByUser(currentUser, userId, pageable));
    }
}
