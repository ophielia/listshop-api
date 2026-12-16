/*
 * The List Shop
 *
 * Copyright (c) 2022-2026.
 */

package com.meg.listshop.admin.controller;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.meg.listshop.Application;
import com.meg.listshop.admin.model.PostSearchTags;
import com.meg.listshop.admin.model.PostUpdateTags;
import com.meg.listshop.auth.data.entity.AuthorityName;
import com.meg.listshop.auth.service.CustomUserDetails;
import com.meg.listshop.configuration.ListShopPostgresqlContainer;
import com.meg.listshop.lmt.api.model.*;
import com.meg.listshop.lmt.data.entity.TagEntity;
import com.meg.listshop.lmt.data.pojos.IncludeType;
import com.meg.listshop.lmt.data.pojos.TagInternalStatus;
import com.meg.listshop.lmt.data.repository.TagRepository;
import com.meg.listshop.test.TestConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@ExtendWith(SpringExtension.class)
@Testcontainers
@SpringBootTest(classes = Application.class)
@WebAppConfiguration
@Sql(value = {"/sql/com/meg/atable/admin/AdminTagControllerTest.sql"},
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(value = {"/sql/com/meg/atable/admin/AdminTagControllerTest_rollback.sql"},
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)

@ActiveProfiles("test")
class AdminTagRestControllerTest {

    @Container
    public static ListShopPostgresqlContainer postgresSQLContainer = ListShopPostgresqlContainer.getInstance();

    private static UserDetails userDetails;
    private final MediaType contentType = new MediaType(MediaType.APPLICATION_JSON.getType(),
            MediaType.APPLICATION_JSON.getSubtype());
    @Autowired
    private
    ObjectMapper objectMapper;
    private MockMvc mockMvc;
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private WebApplicationContext webApplicationContext;


    @BeforeEach
    @WithMockUser
    void setup() {

        this.mockMvc = webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
        GrantedAuthority auth = new SimpleGrantedAuthority(AuthorityName.ROLE_ADMIN.name());
        List<GrantedAuthority> authorities = Collections.singletonList(auth);

        userDetails = new CustomUserDetails(TestConstants.USER_1_ID,
                TestConstants.USER_1_EMAIL,
                null,
                null,
                authorities,
                true,
                null);
    }

    private ResultActions performTagOperation(String json) throws Exception {
        return mockMvc.perform(put("/admin/tag")
                .with(user(userDetails))
                .contentType(contentType)
                .content(json));
    }

    private List<Long> categoryIds(long tagId) {
        return jdbcTemplate.queryForList(
                "SELECT category_id FROM category_tags WHERE tag_id = ? ORDER BY category_id", Long.class, tagId);
    }

    @Test
    void assignDefaultLayoutCategoryMovesTagsAndPreservesCustomLayout() throws Exception {
        performTagOperation("""
                {"tag_operation_type":"AssignDefaultLayoutCategory","tag_ids":[999999,888888],"assign_id":"6"}
                """).andExpect(status().isOk()).andExpect(content().string(""));

        Assertions.assertEquals(List.of(6L, 26751L), categoryIds(999999));
        Assertions.assertEquals(List.of(6L), categoryIds(888888));
    }

    @Test
    void assignDefaultLayoutCategoryRequiresCategoryAndTags() throws Exception {
        assertInvalidAssignment(Map.of("tag_ids", List.of(999999)));
        assertInvalidAssignment(Map.of("tag_ids", List.of(999999), "assign_id", ""));
        assertInvalidAssignment(Map.of("tag_ids", List.of(999999), "assign_id", " "));
        assertInvalidAssignment(Map.of("tag_ids", List.of(999999), "assign_id", "invalid"));
        assertInvalidAssignment(Map.of("assign_id", "6"));
        assertInvalidAssignment(Map.of("tag_ids", List.of(), "assign_id", "6"));
        Assertions.assertEquals(List.of(5L, 26751L), categoryIds(999999));
    }

    private void assertInvalidAssignment(Map<String, Object> fields) throws Exception {
        Map<String, Object> request = new HashMap<>(fields);
        request.put("tag_operation_type", "AssignDefaultLayoutCategory");
        performTagOperation(json(request)).andExpect(status().isBadRequest()).andExpect(content().string(""));
    }

    @Test
    void assignDefaultLayoutCategoryRejectsInvalidBatchWithoutChanges() throws Exception {
        for (String category : List.of("-1", "26751")) {
            performTagOperation("""
                    {"tag_operation_type":"AssignDefaultLayoutCategory","tag_ids":[999999],"assign_id":"%s"}
                    """.formatted(category)).andExpect(status().isNotFound());
        }
        performTagOperation("""
                {"tag_operation_type":"AssignDefaultLayoutCategory","tag_ids":[999999,-1],"assign_id":"6"}
                """).andExpect(status().isNotFound());
        Assertions.assertEquals(List.of(5L, 26751L), categoryIds(999999));
    }

    @Test
    void markAsReviewedStillAcceptsEmptySelection() throws Exception {
        performTagOperation("""
                {"tag_operation_type":"MarkAsReviewed","tag_ids":[]}
                """).andExpect(status().isOk());
    }

    @Test
    void updateTag() throws Exception {
        Optional<TagEntity> toUpdateOpt = tagRepository.findById(TestConstants.TAG_3_ID);
        Assertions.assertTrue(toUpdateOpt.isPresent());
        TagEntity toUpdate = toUpdateOpt.get();
        String updateName = "updated:" + toUpdate.getName();
        String updateDescription = "updated:" + (toUpdate.getDescription() == null ? "" : toUpdate.getDescription());
        toUpdate.setName(updateName);
        toUpdate.setDescription(updateDescription);
        toUpdate.setCategories(new ArrayList<>());
        String tagJson = json(toUpdate);

        this.mockMvc.perform(put("/admin/tag/" + toUpdate.getId())
                        .with(user(userDetails))
                        .contentType(contentType)
                        .content(tagJson))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    @WithMockUser
    void replaceTagsInDishes() throws Exception {
        this.mockMvc.perform(put("/admin/tag/" + TestConstants.TAG_CARROTS + "/dish/" + TestConstants.TAG_MEAT)
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    @WithMockUser
    void findFoodSuggestions() throws Exception {
        // @GetMapping(value = "/{tagId}/food/suggestions")
        MvcResult result = this.mockMvc.perform(get("/admin/tag/888999/food/suggestions")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        String jsonList = result.getResponse().getContentAsString();
        FoodListResource afterList = objectMapper.readValue(jsonList, FoodListResource.class);
        Assertions.assertNotNull(afterList);


        long countForCategoryThree = afterList.getEmbeddedList().getFoodResourceList().stream()
                .map(FoodResource::getFood)
                .filter(f -> f.getCategoryId().equals("3"))
                .count();
        Assertions.assertEquals(2, countForCategoryThree, "expected two foods for category 3 found");

        long countForContainsButter = afterList.getEmbeddedList().getFoodResourceList().stream()
                .map(FoodResource::getFood)
                .filter(f -> f.getName().contains("butterlike"))
                .count();
        Assertions.assertEquals(4, countForContainsButter, "expected all foods contains butter");

    }

    @Test
    @WithMockUser
    void assignFoodToTag() throws Exception {
        MvcResult result = this.mockMvc.perform(post("/admin/tag/888999/food/9000")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();
        Assertions.assertNotNull(result);
    }

    @Test
    @WithMockUser
    void assignLiquidToTag() throws Exception {
        this.mockMvc.perform(post("/admin/tag/888999/liquid/true")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        MvcResult result = this.mockMvc.perform(get("/admin/tag/888999/fullinfo")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();
        Assertions.assertNotNull(result);
        ObjectMapper mapper = new ObjectMapper();
        AdminTagFullInfoResource resultObject = mapper.readValue(result.getResponse().getContentAsString(), AdminTagFullInfoResource.class);
        Assertions.assertNotNull(resultObject);
        Assertions.assertTrue(resultObject.getTag().getLiquid());
    }

    @Test
    @WithMockUser
    void testGetFullTagInfo() throws Exception {
        long tagId = 9991029;
        MvcResult result = this.mockMvc.perform(get("/admin/tag/" + tagId + "/fullinfo")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        ObjectMapper mapper = new ObjectMapper();
        AdminTagFullInfoResource resultObject = mapper.readValue(result.getResponse().getContentAsString(), AdminTagFullInfoResource.class);
        Assertions.assertNotNull(resultObject);
    }

    @Test
    @WithMockUser
    void testFullTagInfoConversionSamplesOregano() throws Exception {
        // oregano - that is to say, one factor, converting to grams, no markers or unit sizes
        long tagId = 888888;
        MvcResult result = this.mockMvc.perform(get("/admin/tag/" + tagId + "/fullinfo")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        ObjectMapper mapper = new ObjectMapper();
        AdminTagFullInfoResource resultObject = mapper.readValue(result.getResponse().getContentAsString(), AdminTagFullInfoResource.class);
        // this "oregano" has 1 factor, which is generic
        // so we should have three samples, all converting to grams, without any markers or unit sizes
        ConversionGrid grid = resultObject.getTag().getConversionGrid();
        Assertions.assertNotNull(grid);
        Assertions.assertEquals(4, grid.getSamples().size(), "expected 4 samples");
        long commaCount = grid.getSamples().stream()
                .filter(s -> s.getFromAmount().contains(",") ||
                        s.getToAmount().contains(","))
                .count();
        Assertions.assertEquals(0L, commaCount);
    }

    @Test
    @WithMockUser
    void testFullTagInfoConversionSamplesChickenBreast() throws Exception {
        // chicken breast - one factor, between unit and grams.
        long tagId = 777777;
        MvcResult result = this.mockMvc.perform(get("/admin/tag/" + tagId + "/fullinfo")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        ObjectMapper mapper = new ObjectMapper();
        AdminTagFullInfoResource resultObject = mapper.readValue(result.getResponse().getContentAsString(), AdminTagFullInfoResource.class);
        // this "chicken" has 1 factor, which is a unit
        // so we should have one sample, converting to grams, without any markers or unit sizes
        ConversionGrid grid = resultObject.getTag().getConversionGrid();
        Assertions.assertNotNull(grid);
        Assertions.assertEquals(1, grid.getSamples().size(), "expected 3 samples");
        long commaCount = grid.getSamples().stream()
                .filter(s -> s.getFromAmount().contains(",") ||
                        s.getToAmount().contains(","))
                .count();
        Assertions.assertEquals(0L, commaCount);
    }


    @Test
    @WithMockUser
    void testFullTagInfoConversionSamplesTomatoes() throws Exception {
        // MM START HERE - To Ma To es
        // in other words - multiple unit sizes and markers
        // 3 unit sizes, 3 markers (including null) - generics

        long tagId = 666666;
        MvcResult result = this.mockMvc.perform(get("/admin/tag/" + tagId + "/fullinfo")
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        ObjectMapper mapper = new ObjectMapper();
        AdminTagFullInfoResource resultObject = mapper.readValue(result.getResponse().getContentAsString(), AdminTagFullInfoResource.class);
        // "tomatoes"" have 3 unit factors, 1 cup (generic) factor, and 2 units slice and wedge
        // so we should have 15 (3 x 5) samples, converting to units, with markers and unit sizes
        ConversionGrid grid = resultObject.getTag().getConversionGrid();
        Assertions.assertNotNull(grid);
        Assertions.assertEquals(18, grid.getSamples().size(), "expected 18 samples");
        long commaCount = grid.getSamples().stream()
                .filter(s -> s.getFromUnit().contains(",") ||
                        s.getToUnit().contains(","))
                .count();
        Assertions.assertTrue(commaCount > 1);
    }


    @Test
    void addChildren() throws Exception {
        String url = "/admin/tag/" + TestConstants.PARENT_TAG_ID_1 + "/children";
        PostUpdateTags postUpdate = new PostUpdateTags();
        postUpdate.setTagIds(List.of(TestConstants.TAG_MEAT, TestConstants.TAG_CARROTS, TestConstants.TAG_CROCKPOT).stream().map(String::valueOf).toList());
        String payload = json(postUpdate);
        this.mockMvc.perform(post(url)
                        .with(user(userDetails))
                        .contentType(contentType)
                        .content(payload))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void assignChildToParent() throws Exception {
        String url = "/admin/tag/" + TestConstants.PARENT_TAG_ID_2
                + "/child/" + TestConstants.CHILD_TAG_ID_1;

        Optional<TagEntity> toUpdateOpt = tagRepository.findById(TestConstants.CHILD_TAG_ID_1);
        Assertions.assertTrue(toUpdateOpt.isPresent());
        TagEntity toUpdate = toUpdateOpt.get();
        String updateName = "updated:" + toUpdate.getName();
        String updateDescription = "updated:" + (toUpdate.getDescription() == null ? "" : toUpdate.getDescription());
        toUpdate.setName(updateName);
        toUpdate.setDescription(updateDescription);

        this.mockMvc.perform(put(url).with(user(userDetails)))
                .andExpect(status().is2xxSuccessful());
    }


    @Test
    void assignChildToBaseTag() throws Exception {
        String url = "/admin/tag/" + TestConstants.PARENT_TAG_ID_1 + "/child/" + TestConstants.TAG_MEAT;

        this.mockMvc.perform(put(url)
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful());


    }

    @Test
    void testAssignFoodCategoryToTag() throws Exception {
        Long testTagId = 9991019L;
        long testCategoryId = 3L;
        String url = "/admin/tag/" + testTagId + "/food/category/" + testCategoryId;

        this.mockMvc.perform(post(url)
                        .with(user(userDetails)))
                .andExpect(status().is2xxSuccessful());

        TagEntity tagResult = tagRepository.findById(testTagId).orElse(null);
        Assertions.assertNotNull(tagResult);
        Assertions.assertEquals(tagResult.getInternalStatus(), (Long) TagInternalStatus.CATEGORY_ASSIGNED.value());
    }

    @Test
    void getTagInfoListGroupInclude() throws Exception {
        PostSearchTags postSearchTags = new PostSearchTags();
        postSearchTags.setGroupIncludeType(IncludeType.ONLY.getDisplayName());

        String payload = json(postSearchTags);
        String url = "/admin/tag/search";
        MvcResult result = this.mockMvc.perform(post(url)
                        .with(user(userDetails))
                        .with(user(userDetails))
                        .contentType(contentType)
                        .content(payload))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        String resultBody = result.getResponse().getContentAsString();
        System.out.println("\n\n" + resultBody + "\n\n");
        Assertions.assertNotNull(resultBody);
        TagListResource resultResource = deserializeTagListResource(resultBody);
        Assertions.assertNotNull(resultResource);

        // check that results do not contain "carrots" (since carrots are not a group)

        TagResource notFoundCarrots = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("carrots"))
                .findFirst()
                .orElse(null);
        // check that results do  contain "Frozen"
        TagResource foundDryGoods = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("frozen"))
                .findFirst()
                .orElse(null);
        Assertions.assertNotNull(foundDryGoods);
        Assertions.assertNull(notFoundCarrots);

        // now test exclude groups
        postSearchTags.setGroupIncludeType(IncludeType.EXCLUDE.getDisplayName());

        payload = json(postSearchTags);
        url = "/admin/tag/search";
        result = this.mockMvc.perform(post(url)
                        .with(user(userDetails))
                        .with(user(userDetails))
                        .contentType(contentType)
                        .content(payload))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        resultBody = result.getResponse().getContentAsString();
        System.out.println("\n\n" + resultBody + "\n\n");
        Assertions.assertNotNull(resultBody);
        resultResource = deserializeTagListResource(resultBody);
        Assertions.assertNotNull(resultResource);

        // check that results do not contain "carrots" (since carrots are not a group)

        notFoundCarrots = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("carrots"))
                .findFirst()
                .orElse(null);
        // check that results do  contain "Frozen"
        foundDryGoods = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("frozen"))
                .findFirst()
                .orElse(null);
        Assertions.assertNull(foundDryGoods);
        Assertions.assertNotNull(notFoundCarrots);
    }

    @Test
    void getTagInfoListUser() throws Exception {
        PostSearchTags postSearchTags = new PostSearchTags();
        postSearchTags.setUserId("0");  // should return the default tags only, with userId = 0

        String payload = json(postSearchTags);
        String url = "/admin/tag/search";
        MvcResult result = this.mockMvc.perform(post(url)
                        .with(user(userDetails))
                        .with(user(userDetails))
                        .contentType(contentType)
                        .content(payload))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        String resultBody = result.getResponse().getContentAsString();
        System.out.println("\n\n" + resultBody + "\n\n");
        Assertions.assertNotNull(resultBody);
        TagListResource resultResource = deserializeTagListResource(resultBody);
        Assertions.assertNotNull(resultResource);

        // check that results do not contain "carrots" (since carrots are not a group)

        TagResource notFoundSomeGreenThing = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("some green thing"))
                .findFirst()
                .orElse(null);
        // check that results do  contain "Frozen"
        TagResource foundCarrots = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("carrots"))
                .findFirst()
                .orElse(null);
        Assertions.assertNotNull(foundCarrots);
        Assertions.assertNull(notFoundSomeGreenThing);

        // now test userId - 101010
        postSearchTags.setUserId("101010");

        payload = json(postSearchTags);
        url = "/admin/tag/search";
        result = this.mockMvc.perform(post(url)
                        .with(user(userDetails))
                        .with(user(userDetails))
                        .contentType(contentType)
                        .content(payload))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        Assertions.assertNotNull(result);
        resultBody = result.getResponse().getContentAsString();
        System.out.println("\n\n" + resultBody + "\n\n");
        Assertions.assertNotNull(resultBody);
        resultResource = deserializeTagListResource(resultBody);
        Assertions.assertNotNull(resultResource);

        // check that results do  contain "some green things"
        TagResource foundSomeGreenThing = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("some green thing"))
                .findFirst()
                .orElse(null);
        // check that results do not contain "carrots"
        TagResource notFoundCarrots = resultResource.getEmbeddedList().getTagResourceList().stream()
                .filter(t -> t.getTag().getName().equalsIgnoreCase("carrots"))
                .findFirst()
                .orElse(null);
        Assertions.assertNull(notFoundCarrots);
        Assertions.assertNotNull(foundSomeGreenThing);
    }

    private String json(Object o) throws IOException {
        return objectMapper.writeValueAsString(o);
    }

    private TagListResource deserializeTagListResource(String json) throws JacksonException {
        return objectMapper.readValue(json, TagListResource.class);

    }


}
