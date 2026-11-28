package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.CategoryRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.CategoryResponse;
import com.ethica.marketplace.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Browse categories (public) and manage them (admin).")
public class CategoryController {

    private final CategoryService categoryService;

    // Short browser/CDN cache hint on top of the server-side Caffeine cache
    // (see CacheConfig) — the category tree changes rarely, so a client that
    // re-requests it within 60s can skip the round trip entirely.
    private static final CacheControl BROWSE_CACHE = CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic();

    // ---- public browsing endpoints (no auth — see SecurityConfig PUBLIC_ENDPOINTS) ----

    @GetMapping("/api/categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listAllCategories() {
        return ResponseEntity.ok().cacheControl(BROWSE_CACHE).body(ApiResponse.success("OK", categoryService.getAll()));
    }

    @GetMapping("/api/categories/roots")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listTopLevelCategories() {
        return ResponseEntity.ok().cacheControl(BROWSE_CACHE).body(ApiResponse.success("OK", categoryService.getRoots()));
    }

    @GetMapping("/api/categories/{id}/children")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listSubcategories(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(BROWSE_CACHE).body(ApiResponse.success("OK", categoryService.getChildren(id)));
    }

    // ---- admin-only endpoints — intentionally under /api/admin/** so
    // SecurityConfig's existing "hasRole(ADMIN)" rule for that prefix covers
    // them, instead of accidentally falling under the public /api/categories/** rule ----

    @PostMapping("/api/admin/categories")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(@Valid @RequestBody CategoryRequest request) {
        CategoryResponse category = categoryService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Category created", category));
    }

    @DeleteMapping("/api/admin/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Category deleted"));
    }
}
