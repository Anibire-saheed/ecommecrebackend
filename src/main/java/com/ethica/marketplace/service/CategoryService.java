package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.CategoryRequest;
import com.ethica.marketplace.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {
    CategoryResponse create(CategoryRequest request);
    List<CategoryResponse> getAll();
    List<CategoryResponse> getRoots();
    List<CategoryResponse> getChildren(Long parentId);
    void delete(Long id);
}
