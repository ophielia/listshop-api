/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

package com.meg.listshop.lmt.list;

import com.meg.listshop.lmt.api.model.CategoryRole;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.EnumMap;
import java.util.Map;

/**
 * Created by margaretmartin on 30/10/2017.
 */
@Configuration
@ConfigurationProperties(prefix = "shopping.list.properties")
public class ShoppingListProperties {

    private String testValue;


    private String frequentCategoryName = "frequent";
    private Integer frequentIdAndSort = -2;
    private String uncategorizedCategoryName = "non-cat";
    private Integer uncategorizedIdAndSort = 999;
    private Integer highlightIdAndSort = -1;
    private final Integer highlightListIdAndSort = -3;
    private final Long defaultIdAndSort = 800L;
    private Map<CategoryRole, String> nameMapByType = null;
    private Map<CategoryRole, Long> idMapByType = null;

    public String getTestValue() {
        return testValue;
    }


    public void setTestValue(String testValue) {
        this.testValue = testValue;
    }

    public String getFrequentCategoryName() {
        return frequentCategoryName;
    }

    public void setFrequentCategoryName(String frequentCategoryName) {
        this.frequentCategoryName = frequentCategoryName;
    }

    public Integer getFrequentIdAndSort() {
        return frequentIdAndSort;
    }

    public void setFrequentIdAndSort(Integer frequentIdAndSort) {
        this.frequentIdAndSort = frequentIdAndSort;
    }

    public String getUncategorizedCategoryName() {
        return uncategorizedCategoryName;
    }

    public void setUncategorizedCategoryName(String uncategorizedCategoryName) {
        this.uncategorizedCategoryName = uncategorizedCategoryName;
    }

    public Integer getUncategorizedIdAndSort() {
        return uncategorizedIdAndSort;
    }

    public void setUncategorizedIdAndSort(Integer uncategorizedIdAndSort) {
        this.uncategorizedIdAndSort = uncategorizedIdAndSort;
    }

    public Long getFrequentIdAndSortAsLong() {
        return Long.valueOf(getFrequentIdAndSort());
    }

    public Long getUncategorizedIdAndSortAsLong() {
        return Long.valueOf(getUncategorizedIdAndSort());
    }

    public Integer getHighlightIdAndSort() {
        return highlightIdAndSort;
    }

    public Long getHighlightIdAndSortAsLong() {
        return Long.valueOf(highlightIdAndSort);
    }

    public Long getHighlightListIdAndSortAsLong() {
        return Long.valueOf(highlightListIdAndSort);
    }

    public Integer getHighlightListIdAndSort() {
        return highlightListIdAndSort;
    }

    public void setHighlightIdAndSort(Integer highlightIdAndSort) {
        this.highlightIdAndSort = highlightIdAndSort;
    }

    public String getCategoryNameByType(CategoryRole categoryType) {
        if (nameMapByType == null) {
            createNameMapByType();
        }
        if (nameMapByType.containsKey(categoryType)) {
            return nameMapByType.get(categoryType);
        }
        return null;
    }

    private void createNameMapByType() {
        nameMapByType = new EnumMap<CategoryRole, String>(CategoryRole.class);
        nameMapByType.put(CategoryRole.Frequent, getFrequentCategoryName());
        nameMapByType.put(CategoryRole.UnCategorized, getUncategorizedCategoryName());
    }

    public Long getIdAndSortByType(CategoryRole categoryType) {
        if (idMapByType == null) {
            createIdMapByType();
        }
        if (idMapByType.containsKey(categoryType)) {
            return idMapByType.get(categoryType);
        }
        return defaultIdAndSort;
    }

    private void createIdMapByType() {
        idMapByType = new EnumMap<CategoryRole, Long>(CategoryRole.class);
        idMapByType.put(CategoryRole.Frequent, getFrequentIdAndSortAsLong());
        idMapByType.put(CategoryRole.UnCategorized, getUncategorizedIdAndSortAsLong());
        idMapByType.put(CategoryRole.Highlight, getHighlightIdAndSortAsLong());
        idMapByType.put(CategoryRole.HighlightList, getHighlightListIdAndSortAsLong());
    }


}
