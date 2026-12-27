package com.example.HelpDeskManagementSystem.category.controller;


import com.example.HelpDeskManagementSystem.category.dto.CategoryResponse;
import com.example.HelpDeskManagementSystem.category.dto.CreateCategoryRequest;
import com.example.HelpDeskManagementSystem.category.dto.UpdateCategoryRequest;
import com.example.HelpDeskManagementSystem.category.service.CategoryService;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService service;

    // Create
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest request) {

        CategoryResponse response = service.createCategory(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);

    }

    // Find All
    @GetMapping
    @PreAuthorize("hasAnyRole('REQUESTER', 'AGENT', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<List<CategoryResponse>> findAll() {

        return ResponseEntity.ok(service.findAll());

    }

    // Find By Id
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('REQUESTER', 'AGENT', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<CategoryResponse> findById(@PathVariable Long id) {

        return ResponseEntity.ok(service.findCategoryById(id));

    }

    // Find Categories by Support Team
    @GetMapping("/support-team/{teamId}")
    @PreAuthorize("hasAnyRole('REQUESTER', 'AGENT', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<List<CategoryResponse>> findBySupportTeamId(@PathVariable Long teamId) {

        return ResponseEntity.ok(service.findBySupportTeamId(teamId));
    }

    // Find Active Categories by Support Team
    @GetMapping("/support-team/{teamId}/active")
    @PreAuthorize("hasAnyRole('REQUESTER', 'AGENT', 'SUPERVISOR', 'ADMIN')")
    public ResponseEntity<List<CategoryResponse>> findActiveBySupportTeamId(@PathVariable Long teamId) {

        return ResponseEntity.ok(service.findActiveBySupportTeamId(teamId));
    }

    // Update
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryResponse> update(@PathVariable Long id,
            @Valid @RequestBody UpdateCategoryRequest request) {

        return ResponseEntity.ok(service.updateCategory(id, request));

    }

    // Delete
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        service.deleteCategory(id);

        return ResponseEntity.noContent().build();

    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> activate(@PathVariable Long id) {
        service.activate(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }

}
