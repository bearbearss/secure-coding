package com.tinyshop.category;

import com.tinyshop.category.dto.CategoryCreateRequest;
import com.tinyshop.category.dto.CategoryResponse;
import com.tinyshop.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<CategoryResponse> findTree() {
        List<Category> topLevel = categoryRepository.findByParentIsNull();
        return topLevel.stream()
                .map(parent -> CategoryResponse.of(
                        parent,
                        categoryRepository.findByParentId(parent.getId()).stream()
                                .map(CategoryResponse::leaf)
                                .toList()))
                .toList();
    }

    @Transactional
    public CategoryResponse create(CategoryCreateRequest request) {
        Category parent = null;
        if (request.parentId() != null) {
            parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new NotFoundException("상위 카테고리를 찾을 수 없습니다."));
        }
        Category saved = categoryRepository.save(new Category(request.name(), parent));
        return CategoryResponse.leaf(saved);
    }

    public Category getOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("카테고리를 찾을 수 없습니다."));
    }
}
