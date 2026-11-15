package com.finance.api.dto;

import java.util.List;

/**
 * Demande de rangement manuel
 */
public record RangerRequest(List<Affectation> affectations) {
}