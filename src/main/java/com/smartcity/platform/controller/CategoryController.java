package com.smartcity.platform.controller;

import com.smartcity.platform.model.Category;
import com.smartcity.platform.repository.CategoryRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/categories")
@CrossOrigin
public class CategoryController {

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // GET all categories
 // ❌ هیچ @PreAuthorize نییە - هەموو کەسێک دەتوانێت category زیاد بکات

// ✅ بکە
@PostMapping
@PreAuthorize("hasAnyRole('MANAGER', 'SUPER_ADMIN')")
public Category createCategory(@RequestBody Category category) {
    return categoryRepository.save(category);
}

@DeleteMapping("/{id}")
@PreAuthorize("hasAnyRole('MANAGER', 'SUPER_ADMIN')")
public void deleteCategory(@PathVariable Long id) {
    categoryRepository.deleteById(id);
}
    }
    