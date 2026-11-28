package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.CategoryRequest;
import com.ethica.marketplace.dto.response.CategoryResponse;
import com.ethica.marketplace.entity.Category;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.CategoryRepository;
import com.ethica.marketplace.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    // Hit on nearly every product-browsing request, change only via these
    // two admin-only write paths below — a clean cache candidate. Evicting
    // all three caches on every write is simpler and safer than trying to
    // invalidate just the affected entries (the category tree is small
    // enough that this is cheap either way).
    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "categories", allEntries = true),
            @CacheEvict(value = "rootCategories", allEntries = true),
            @CacheEvict(value = "categoryChildren", allEntries = true)
    })
    public CategoryResponse create(CategoryRequest request) {
        Category parent = null;
        if (request.getParentId() != null) {
            parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
        }
        Category category = Category.builder()
                .name(request.getName())
                .parent(parent)
                .build();
        return CategoryResponse.fromEntity(categoryRepository.save(category));
    }

    @Override
    @Cacheable("categories")
    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll().stream().map(CategoryResponse::fromEntity).toList();
    }

    @Override
    @Cacheable("rootCategories")
    public List<CategoryResponse> getRoots() {
        return categoryRepository.findByParentIsNull().stream().map(CategoryResponse::fromEntity).toList();
    }

    @Override
    @Cacheable(value = "categoryChildren", key = "#parentId")
    public List<CategoryResponse> getChildren(Long parentId) {
        return categoryRepository.findByParentId(parentId).stream().map(CategoryResponse::fromEntity).toList();
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "categories", allEntries = true),
            @CacheEvict(value = "rootCategories", allEntries = true),
            @CacheEvict(value = "categoryChildren", allEntries = true)
    })
    public void delete(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Category not found");
        }
        categoryRepository.deleteById(id);
    }
}
