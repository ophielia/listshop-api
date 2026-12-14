/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

package com.meg.listshop.lmt.api.model.v2;

import com.meg.listshop.lmt.data.entity.ShoppingListEntity;
import com.meg.listshop.lmt.data.pojos.CategoryDTO;
import com.meg.listshop.lmt.data.pojos.ShoppingListDTO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;

class V2ModelMapperTest {

    @Test
    void rejectsMissingCategoryType() {
        CategoryDTO category = new CategoryDTO(6L, "Produce", 6, null);
        ShoppingListDTO list = new ShoppingListDTO(new ShoppingListEntity(1L), List.of(category), List.of(), Map.of());

        assertThrows(NullPointerException.class, () -> V2ModelMapper.toModel(list));
    }
}
