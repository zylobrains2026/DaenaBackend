package com.daena.backend.productCategory;

import com.daena.backend.productCategory.DTO.CategoryCreateDTO;
import com.daena.backend.productCategory.DTO.CategoryDTO;
import com.daena.backend.productCategory.model.Category;
import com.daena.backend.productCategory.repository.CategoryRepository;
import com.daena.backend.productCategory.serviceImpl.CategoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService — Unit Tests")
class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;

    @InjectMocks
    CategoryServiceImpl categoryService;

    private Category knitwear;

    @BeforeEach
    void setUp() {
        knitwear = new Category();
        knitwear.setId(UUID.randomUUID());
        knitwear.setName("Knitwear");
        knitwear.setSlug("knitwear");
        knitwear.setIsActive(true);
        knitwear.setDisplayOrder(1);
    }

    @Test
    @DisplayName("getAllCategories returns all categories ordered by displayOrder")
    void getAllCategories_returnsList() {
        // Service calls findAllByOrderByDisplayOrderAsc(), not findAll()
        when(categoryRepository.findAllByOrderByDisplayOrderAsc()).thenReturn(List.of(knitwear));

        List<CategoryDTO> result = categoryService.getAllCategories();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Knitwear");
        assertThat(result.get(0).getSlug()).isEqualTo("knitwear");
    }

    @Test
    @DisplayName("getCategoryById throws IllegalArgumentException when not found")
    void getCategoryById_notFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        // Service throws IllegalArgumentException, not ResourceNotFoundException
        assertThatThrownBy(() -> categoryService.getCategoryById(id))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Category not found with id");
    }

    @Test
    @DisplayName("getCategoryById returns DTO when found")
    void getCategoryById_found_returnsDTO() {
        when(categoryRepository.findById(knitwear.getId())).thenReturn(Optional.of(knitwear));

        CategoryDTO result = categoryService.getCategoryById(knitwear.getId());

        assertThat(result.getName()).isEqualTo("Knitwear");
        assertThat(result.getId()).isEqualTo(knitwear.getId());
    }

    @Test
    @DisplayName("createCategory persists and returns DTO")
    void createCategory_savesAndReturns() {
        CategoryCreateDTO dto = new CategoryCreateDTO();
        dto.setName("Accessories");
        dto.setSlug("accessories");
        dto.setIsActive(true);
        dto.setDisplayOrder(3);

        Category saved = new Category();
        saved.setId(UUID.randomUUID());
        saved.setName("Accessories");
        saved.setSlug("accessories");
        saved.setIsActive(true);
        saved.setDisplayOrder(3);

        when(categoryRepository.existsBySlug("accessories")).thenReturn(false);
        when(categoryRepository.existsByName("Accessories")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);

        CategoryDTO result = categoryService.createCategory(dto);

        assertThat(result.getName()).isEqualTo("Accessories");
        assertThat(result.getSlug()).isEqualTo("accessories");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    @DisplayName("createCategory throws when slug already exists")
    void createCategory_duplicateSlug_throwsException() {
        CategoryCreateDTO dto = new CategoryCreateDTO();
        dto.setName("Knitwear 2");
        dto.setSlug("knitwear"); // duplicate

        when(categoryRepository.existsBySlug("knitwear")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(dto))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("deleteCategory calls existsById and deleteById")
    void deleteCategory_callsDelete() {
        UUID id = knitwear.getId();
        when(categoryRepository.existsById(id)).thenReturn(true);
        doNothing().when(categoryRepository).deleteById(id);

        categoryService.deleteCategory(id);

        verify(categoryRepository).existsById(id);
        verify(categoryRepository).deleteById(id);
    }

    @Test
    @DisplayName("deleteCategory throws when category not found")
    void deleteCategory_notFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(categoryRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.deleteCategory(id))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Category not found with id");
    }
}
