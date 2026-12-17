package com.thaua.ifrn.chamados.http.dto.request.technicals;

import java.util.UUID;

public record UpdateTechnicalRequest(String name, String email, UUID sectorId) {
}
