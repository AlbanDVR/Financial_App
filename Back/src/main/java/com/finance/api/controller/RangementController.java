package com.finance.api.controller;

import com.finance.api.dto.GroupeNonRange;
import com.finance.api.dto.RangementAuto;
import com.finance.api.dto.RangerRequest;
import com.finance.api.service.RangementService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST du rangement des transactions
 * {@code /api/rangement}
 */
@RestController
@RequestMapping("/api/rangement")
@RequiredArgsConstructor
public class RangementController {

    private final RangementService rangementService;

    /**
     * Range automatiquement les transactions dont la catégorie est quasi certaine
     * {@code POST /api/rangement/auto}
     * @return List<RangementAuto> les transactions rangées, pour vérification
     */
    @PostMapping("/auto")
    public List<RangementAuto> rangerAutomatiquement() {
        return rangementService.rangerAutomatiquement();
    }

    /**
     * Liste les transactions non rangées, groupées, avec suggestions
     * {@code GET /api/rangement/nonRangees}
     * @return List<GroupeNonRange>
     */
    @GetMapping("/nonRangees")
    public List<GroupeNonRange> getNonRangees() {
        return rangementService.getNonRangees();
    }

    /**
     * Range (ou dérange) des transactions à la main
     * {@code POST /api/rangement/ranger}
     * @param request RangerRequest
     */
    @PostMapping("/ranger")
    public void ranger(@RequestBody RangerRequest request) {
        rangementService.ranger(request.affectations());
    }
}