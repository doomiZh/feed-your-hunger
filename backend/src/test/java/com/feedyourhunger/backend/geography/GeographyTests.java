package com.feedyourhunger.backend.geography;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.feedyourhunger.backend.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class GeographyTests {

    private static final String COUNTRIES_PATH = "/api/v1/countries";
    private static final String MUNICIPALITIES_PATH = "/api/v1/countries/{codigo}/municipalities";

    @Autowired
    private MockMvc mvc;

    @Test
    void countries_withoutSession_returnTheWholeCatalog() throws Exception {
        List<Map<String, Object>> countries = getList(COUNTRIES_PATH);

        assertThat(countries.size()).isGreaterThan(150);
        assertThat(countries).contains(Map.of("codigo", "ES", "nombre", "España"));
    }

    @Test
    void countries_exposeOnlyCodeAndName() throws Exception {
        List<Map<String, Object>> countries = getList(COUNTRIES_PATH);

        assertThat(countries).allSatisfy(country ->
                assertThat(country).containsOnlyKeys("codigo", "nombre"));
    }

    @Test
    void countries_areSortedByName() throws Exception {
        List<String> names = namesOf(getList(COUNTRIES_PATH));

        assertThat(names).containsSubsequence("Alemania", "España", "Zimbabue");
    }

    @Test
    void municipalities_withoutSession_returnTheMunicipalitiesOfTheCountry() throws Exception {
        List<Map<String, Object>> municipalities = getList(MUNICIPALITIES_PATH, "ES");

        assertThat(municipalities).isNotEmpty();
        assertThat(municipalities).allSatisfy(municipality ->
                assertThat(municipality).containsOnlyKeys("id", "nombre"));

        Map<String, Object> zaragoza = municipalities.stream()
                .filter(municipality -> "Zaragoza".equals(municipality.get("nombre")))
                .findFirst()
                .orElseThrow();
        assertThat(zaragoza.get("id")).isNotNull();
    }

    @Test
    void municipalities_areSortedByName() throws Exception {
        List<String> names = namesOf(getList(MUNICIPALITIES_PATH, "ES"));

        assertThat(names.get(0)).isEqualTo("Alagón");
        assertThat(names).containsSubsequence("Cadrete", "Tauste", "Zuera");
    }

    @Test
    void municipalities_acceptALowercaseCountryCode() throws Exception {
        List<String> uppercase = namesOf(getList(MUNICIPALITIES_PATH, "ES"));
        List<String> lowercase = namesOf(getList(MUNICIPALITIES_PATH, "es"));

        assertThat(lowercase).isEqualTo(uppercase);
    }

    @Test
    void municipalities_ofACountryWithoutCatalog_returnAnEmptyList() throws Exception {
        assertThat(getList(MUNICIPALITIES_PATH, "PE")).isEmpty();
    }

    @Test
    void municipalities_ofAnUnknownCountryCode_returnAnEmptyList() throws Exception {
        assertThat(getList(MUNICIPALITIES_PATH, "ZZ")).isEmpty();
    }

    @Test
    void municipalities_ofAnInvalidCountryCode_returnAnEmptyList() throws Exception {
        assertThat(getList(MUNICIPALITIES_PATH, "XXX")).isEmpty();
    }

    @Test
    void countries_doNotAcceptPost() throws Exception {
        mvc.perform(post(COUNTRIES_PATH).with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    private List<Map<String, Object>> getList(String path, Object... variables) throws Exception {
        String body = mvc.perform(get(path, variables))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$");
    }

    private List<String> namesOf(List<Map<String, Object>> items) {
        return items.stream().map(item -> (String) item.get("nombre")).toList();
    }
}
