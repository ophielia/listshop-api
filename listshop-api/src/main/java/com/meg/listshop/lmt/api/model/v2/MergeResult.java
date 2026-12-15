/*
 * The List Shop
 *
 * Copyright (c) 2026.
 */

package com.meg.listshop.lmt.api.model.v2;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.meg.listshop.lmt.api.model.MergeConflicts;

public class MergeResult {

    @JsonProperty("shopping_list")
    private ShoppingList shoppingList;

    @JsonProperty("merge_conflicts")
    private MergeConflicts mergeConflicts;

    public ShoppingList getShoppingList() {
        return shoppingList;
    }

    public void setShoppingList(ShoppingList shoppingList) {
        this.shoppingList = shoppingList;
    }

    public MergeConflicts getMergeConflicts() {
        return mergeConflicts;
    }

    public void setMergeConflicts(MergeConflicts mergeConflicts) {
        this.mergeConflicts = mergeConflicts;
    }
}
