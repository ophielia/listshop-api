/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

package com.meg.listshop.lmt.service.impl;

import com.meg.listshop.auth.service.UserService;
import com.meg.listshop.lmt.api.exception.ObjectNotFoundException;
import com.meg.listshop.lmt.data.entity.ListLayoutCategoryEntity;
import com.meg.listshop.lmt.data.entity.ListLayoutEntity;
import com.meg.listshop.lmt.data.entity.TagEntity;
import com.meg.listshop.lmt.data.repository.ListLayoutCategoryRepository;
import com.meg.listshop.lmt.data.repository.ListLayoutRepository;
import com.meg.listshop.lmt.data.repository.TagRepository;
import com.meg.listshop.lmt.service.layout.impl.V2LayoutServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LayoutServiceBulkAssignmentTest {

    private V2LayoutServiceImpl layoutService;

    @Mock
    private ListLayoutRepository listLayoutRepository;

    @Mock
    private ListLayoutCategoryRepository categoryRepository;

    @Mock
    private TagRepository tagRepository;

    @Mock
    private UserService userService;

    @BeforeEach
    void setUp() {
        layoutService = new V2LayoutServiceImpl(listLayoutRepository, categoryRepository, tagRepository, userService);
    }

    @Test
    void testAssignDefaultLayoutCategoryToTags_Success() throws ObjectNotFoundException {
        // Setup
        Long standardLayoutId = 1L;
        Long targetCategoryId = 10L;
        Long oldCategoryId = 20L;
        List<Long> tagIds = Arrays.asList(100L, 101L);

        ListLayoutEntity standardLayout = new ListLayoutEntity(standardLayoutId);
        ListLayoutCategoryEntity targetCategory = new ListLayoutCategoryEntity(targetCategoryId);
        targetCategory.setLayoutId(standardLayoutId);

        ListLayoutCategoryEntity oldCategory = new ListLayoutCategoryEntity(oldCategoryId);
        oldCategory.setLayoutId(standardLayoutId);

        TagEntity tag1 = new TagEntity(100L);
        tag1.addCategory(oldCategory);
        TagEntity tag2 = new TagEntity(101L);
        // tag2 has no category yet

        when(listLayoutRepository.getStandardLayout()).thenReturn(standardLayout);
        when(categoryRepository.findById(targetCategoryId)).thenReturn(Optional.of(targetCategory));
        when(tagRepository.getTagsForIdList(anySet())).thenReturn(Arrays.asList(tag1, tag2));

        // Execute
        layoutService.assignDefaultLayoutCategoryToTags(tagIds, targetCategoryId);

        // Verify
        Assertions.assertTrue(targetCategory.getTags().contains(tag1));
        Assertions.assertTrue(targetCategory.getTags().contains(tag2));
        Assertions.assertFalse(oldCategory.getTags().contains(tag1));

        verify(categoryRepository).save(targetCategory);
    }

    @Test
    void testAssignDefaultLayoutCategoryToTags_TagNotFound() {
        // Setup
        Long standardLayoutId = 1L;
        Long targetCategoryId = 10L;
        List<Long> tagIds = Arrays.asList(100L, 101L);

        ListLayoutEntity standardLayout = new ListLayoutEntity(standardLayoutId);
        ListLayoutCategoryEntity targetCategory = new ListLayoutCategoryEntity(targetCategoryId);
        targetCategory.setLayoutId(standardLayoutId);

        when(listLayoutRepository.getStandardLayout()).thenReturn(standardLayout);
        when(categoryRepository.findById(targetCategoryId)).thenReturn(Optional.of(targetCategory));
        when(tagRepository.getTagsForIdList(anySet())).thenReturn(Collections.singletonList(new TagEntity(100L)));

        // Execute & Verify
        Assertions.assertThrows(ObjectNotFoundException.class, () -> {
            layoutService.assignDefaultLayoutCategoryToTags(tagIds, targetCategoryId);
        });
    }

    @Test
    void testAssignDefaultLayoutCategoryToTags_InvalidCategory() {
        // Setup
        Long standardLayoutId = 1L;
        Long otherLayoutId = 2L;
        Long targetCategoryId = 10L;
        List<Long> tagIds = Arrays.asList(100L, 101L);

        ListLayoutEntity standardLayout = new ListLayoutEntity(standardLayoutId);
        ListLayoutCategoryEntity targetCategory = new ListLayoutCategoryEntity(targetCategoryId);
        targetCategory.setLayoutId(otherLayoutId); // Different layout!

        when(listLayoutRepository.getStandardLayout()).thenReturn(standardLayout);
        when(categoryRepository.findById(targetCategoryId)).thenReturn(Optional.of(targetCategory));

        // Execute & Verify
        Assertions.assertThrows(ObjectNotFoundException.class, () -> {
            layoutService.assignDefaultLayoutCategoryToTags(tagIds, targetCategoryId);
        });
    }

    @Test
    void testAssignDefaultLayoutCategoryToTags_Isolation() throws ObjectNotFoundException {
        // Setup
        Long standardLayoutId = 1L;
        Long userLayoutId = 5L;
        Long targetCategoryId = 10L;
        List<Long> tagIds = Collections.singletonList(100L);

        ListLayoutEntity standardLayout = new ListLayoutEntity(standardLayoutId);
        ListLayoutCategoryEntity targetCategory = new ListLayoutCategoryEntity(targetCategoryId);
        targetCategory.setLayoutId(standardLayoutId);

        ListLayoutCategoryEntity userCategory = new ListLayoutCategoryEntity(50L);
        userCategory.setLayoutId(userLayoutId);

        TagEntity tag = new TagEntity(100L);
        tag.addCategory(userCategory);

        when(listLayoutRepository.getStandardLayout()).thenReturn(standardLayout);
        when(categoryRepository.findById(targetCategoryId)).thenReturn(Optional.of(targetCategory));
        when(tagRepository.getTagsForIdList(anySet())).thenReturn(Collections.singletonList(tag));

        // Execute
        layoutService.assignDefaultLayoutCategoryToTags(tagIds, targetCategoryId);

        // Verify
        Assertions.assertTrue(targetCategory.getTags().contains(tag));
        Assertions.assertTrue(userCategory.getTags().contains(tag), "User category mapping should remain untouched");
    }
}
