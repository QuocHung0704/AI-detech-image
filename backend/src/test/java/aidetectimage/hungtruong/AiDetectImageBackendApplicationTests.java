package aidetectimage.hungtruong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiDetectImageBackendApplicationTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.execute("truncate regions, analyses");
    }

    @Test
    void healthIsUpWithDatabase() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.db.details.database").value("PostgreSQL"));
    }

    @Test
    void schemaHasOnlyTraceTables() {
        List<String> tables = jdbc.queryForList(
                "select table_name from information_schema.tables where table_schema = 'public'", String.class);
        List<String> analysisColumns = jdbc.queryForList(
                "select column_name from information_schema.columns where table_name = 'analyses'", String.class);

        assertThat(tables).contains("analyses", "regions").doesNotContain("users");
        assertThat(analysisColumns).doesNotContain("user_id", "image_key");
    }

    @Test
    void analysisIsSavedForTracing() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "mud-creek.jpg", "image/jpeg", TestImages.encode("jpg"));

        String body = mvc.perform(multipart("/api/analyses").file(file))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        Map<String, Object> row = jdbc.queryForMap(
                "select file_name, risk_level, verdict, provider, recommendations::text as recs, "
                        + "evidence::text as ev from analyses where id = ?::uuid", id);
        assertThat(row.get("file_name")).isEqualTo("mud-creek.jpg");
        assertThat(row.get("risk_level")).isEqualTo("CRITICAL");
        assertThat(row.get("verdict")).isEqualTo("LANDSLIDE");
        assertThat(row.get("provider")).isEqualTo("fake");
        assertThat((String) row.get("recs")).startsWith("[").contains("Sơ tán");
        assertThat((String) row.get("ev")).contains("\"regionId\"");

        Map<String, Object> region = jdbc.queryForMap(
                "select idx, label, polygon::text as polygon, area_percent from regions where analysis_id = ?::uuid", id);
        assertThat(region.get("idx")).isEqualTo(1);
        assertThat((String) region.get("polygon")).startsWith("[[0.3");
        assertThat((Double) region.get("area_percent")).isBetween(34.4, 34.6);
    }
}
