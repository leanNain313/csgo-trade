package com.csgo.trading.constant;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.csgo.trading.controller.openapi.OpenApiController;
import com.csgo.trading.util.OpenApiPath;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiCatalogTest {
    @Test
    void seedsUseUniqueNormalizedPathsAndValidParamDocs() {
        Set<String> paths = new HashSet<>();
        for (OpenApiCatalog.Seed seed : OpenApiCatalog.seeds()) {
            assertTrue(paths.add(seed.getPath()));
            assertEquals(OpenApiPath.normalize(seed.getPath()), seed.getPath());
            assertTrue(seed.getPath().startsWith("/api/open/"));
            assertFalse(seed.getPath().endsWith("/"));
            assertEquals("GET", seed.getHttpMethod());
            assertTrue(JSONUtil.isTypeJSONArray(seed.getParamDoc()));
            JSONArray array = JSONUtil.parseArray(seed.getParamDoc());
            for (int i = 0; i < array.size(); i++) {
                assertTrue(StrUtil.isNotBlank(array.getJSONObject(i).getStr("name")));
            }
        }
        assertEquals(4, paths.size());
    }

    @Test
    void seedsMatchControllerMappings() {
        RequestMapping mapping = OpenApiController.class.getAnnotation(RequestMapping.class);
        String prefix = mapping.value().length > 0 ? mapping.value()[0] : mapping.path()[0];
        Set<String> mappings = new HashSet<>();
        for (Method method : OpenApiController.class.getDeclaredMethods()) {
            GetMapping get = method.getAnnotation(GetMapping.class);
            if (get == null) {
                continue;
            }
            String[] values = get.value().length > 0 ? get.value() : get.path();
            for (String value : values) {
                mappings.add(prefix + value);
            }
        }
        Set<String> catalog = new HashSet<>();
        for (OpenApiCatalog.Seed seed : OpenApiCatalog.seeds()) {
            catalog.add(seed.getPath());
        }
        assertEquals(catalog, mappings);
    }
}
