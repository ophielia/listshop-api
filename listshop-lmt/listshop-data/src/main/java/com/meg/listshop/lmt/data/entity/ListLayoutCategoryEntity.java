/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

package com.meg.listshop.lmt.data.entity;

import com.meg.listshop.common.CategoryType;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Created by margaretmartin on 24/10/2017.
 */
@Entity
@Table(name = "list_category")
@NamedNativeQuery(
        name = "ListLayoutCategoryEntity.defaultCategoryForSiblings",
        query = "with default_categories as (select distinct ll.layout_id, lc.name, lc.category_id, count(*) " +
                "                            from list_category lc " +
                "                                     join list_layout ll on lc.layout_id = ll.layout_id " +
                "                                     join category_tags ct on lc.category_id = ct.category_id " +
                "                                     join tag t on ct.tag_id = t.tag_id " +
                "                            where ll.user_id is null " +
                "                              and ll.is_default = true " +
                "                              and t.tag_id in (:sibling_tags) " +
                "                            group by ll.layout_id, lc.name, lc.category_id " +
                "                            order by count(*) desc " +
                "                            limit 1) " +
                "select category_id " +
                "from default_categories"
)
@NamedNativeQuery(
        name = "ListLayoutCategoryEntity.userCategoriesForSiblings",
        query = "with rankings as ( " +
                "select distinct ll.layout_id,lc.category_id, first_value(lc.category_id) OVER (partition by lc.layout_id " +
                "    order by count(*) desc) as default_category_ids " +
                "from list_category lc " +
                "         join list_layout ll on lc.layout_id = ll.layout_id " +
                "         join category_tags ct on lc.category_id = ct.category_id " +
                "         join tag t on ct.tag_id = t.tag_id " +
                "where ll.user_id = :user_id " +
                "      and t.tag_id in (:sibling_ids) " +
                "group by ll.layout_id, lc.category_id) " +
                "select distinct default_category_ids from rankings;"
)
public class ListLayoutCategoryEntity {

    @Transient
    private final List<ListItemEntity> items = new ArrayList<>();
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "list_layout_category_sequence")
    @SequenceGenerator(name = "list_layout_category_sequence", sequenceName = "list_layout_category_sequence", allocationSize = 1)
    @Column(name = "category_id")
    private Long categoryId;
    private String name;
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "CATEGORY_TAGS",
            joinColumns = @JoinColumn(name = "CATEGORY_ID"),
            inverseJoinColumns = @JoinColumn(name = "TAG_ID"))
    private Set<TagEntity> tags = new HashSet<>();
    @Column(name = "layout_id")
    private Long layoutId;
    private Integer displayOrder;

    private Boolean isDefault;
    @Column(name = "linked_category_id")
    private Long linkedCategoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category_type")
    private CategoryType categoryType = CategoryType.PRODUCE;

    public ListLayoutCategoryEntity(Long categoryId) {
        this.categoryId = categoryId;
    }

    public ListLayoutCategoryEntity() {
        // empty constructor for jpa
    }

    public Long getId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Set<TagEntity> getTags() {
        return tags;
    }

    public void setTags(Set<TagEntity> tags) {
        this.tags = tags;
    }

    public Long getLayoutId() {
        return layoutId;
    }

    public void setLayoutId(Long layoutId) {
        this.layoutId = layoutId;
    }

    public void addItem(ListItemEntity item) {
        this.items.add(item);
    }

    public List<ListItemEntity> getItems() {
        return items;
    }


    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Boolean getDefault() {
        return isDefault;
    }

    public void setDefault(Boolean aDefault) {
        isDefault = aDefault;
    }

    public Long getLinkedCategoryId() {
        return linkedCategoryId;
    }

    public void setLinkedCategoryId(Long linkedCategoryId) {
        this.linkedCategoryId = linkedCategoryId;
    }

    public CategoryType getCategoryType() {
        return categoryType;
    }

    public void setCategoryType(CategoryType categoryType) {
        this.categoryType = categoryType;
    }

    public void addTag(TagEntity tag) {
        this.tags.add(tag);
        tag.getCategories().add(this);
    }

    public void removeTag(TagEntity tag) {
        this.tags.remove(tag);
        tag.getCategories().remove(this);
    }
}
