package com.example.HelpDeskManagementSystem.category;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest request) {

        CategoryResponse response = service.createCategory(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);

    }

    // Find All
    @GetMapping
    public ResponseEntity<List<CategoryResponse>> findAll() {

        return ResponseEntity.ok(service.findAll());

    }

    // Find By Id
    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> findById(@PathVariable Long id) {

        return ResponseEntity.ok(service.findCategoryById(id));

    }

    // Find Categories by Support Team
    @GetMapping("/support-team/{teamId}")
    public ResponseEntity<List<CategoryResponse>> findBySupportTeamId(@PathVariable Long teamId) {

        return ResponseEntity.ok(service.findBySupportTeamId(teamId));
    }

    // Find Active Categories by Support Team
    @GetMapping("/support-team/{teamId}/active")
    public ResponseEntity<List<CategoryResponse>> findActiveBySupportTeamId(@PathVariable Long teamId) {

        return ResponseEntity.ok(service.findActiveBySupportTeamId(teamId));
    }

    // Update
    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> update(@PathVariable Long id,
            @Valid @RequestBody UpdateCategoryRequest request) {

        return ResponseEntity.ok(service.updateCategory(id, request));

    }

    // Delete
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {

        service.deleteCategory(id);

        return ResponseEntity.noContent().build();

    }

}
