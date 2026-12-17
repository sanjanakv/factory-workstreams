package com.example.crm.web;

import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.dto.DealStageRequest;
import com.example.crm.model.Stage;
import com.example.crm.service.DealService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/deals")
@Tag(name = "Deals")
public class DealController {

    private final DealService dealService;

    public DealController(DealService dealService) {
        this.dealService = dealService;
    }

    @GetMapping
    public List<DealResponse> list(@RequestParam(required = false) Stage stage,
                                   @RequestParam(required = false) Long contactId) {
        return dealService.findAll(stage, contactId);
    }

    @GetMapping("/{id}")
    public DealResponse get(@PathVariable Long id) {
        return dealService.findById(id);
    }

    @PostMapping
    public ResponseEntity<DealResponse> create(@Valid @RequestBody DealRequest request) {
        DealResponse created = dealService.create(request);
        return ResponseEntity.created(Locations.of(created.id())).body(created);
    }

    @PutMapping("/{id}")
    public DealResponse update(@PathVariable Long id, @Valid @RequestBody DealRequest request) {
        return dealService.update(id, request);
    }

    @PatchMapping("/{id}/stage")
    public DealResponse updateStage(@PathVariable Long id, @Valid @RequestBody DealStageRequest request) {
        return dealService.updateStage(id, request.stage());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        dealService.delete(id);
    }
}
