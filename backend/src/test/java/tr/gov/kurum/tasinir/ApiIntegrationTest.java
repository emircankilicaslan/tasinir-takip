package tr.gov.kurum.tasinir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Gerçek PostgreSQL üzerinde uçtan uca testler. Boş bir veritabanı ister (DB_URL, DB_USER, DB_PASSWORD). */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    record Result(int status, JsonNode body) {}

    private Result call(HttpMethod method, String url, String token, String body) throws Exception {
        var req = request(method, url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(body);
        var res = mvc.perform(req).andReturn().getResponse();
        String text = res.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return new Result(res.getStatus(), text.isBlank() ? null : json.readTree(text));
    }

    private String login(String username) throws Exception {
        return call(HttpMethod.POST, "/api/auth/login", null,
                "{\"username\":\"%s\",\"password\":\"Demo1234!\"}".formatted(username)).body().get("token").asText();
    }

    @Test @Order(1)
    void kimliksizIstek401_yetkisizRol403() throws Exception {
        assertThat(call(HttpMethod.GET, "/api/assets", null, null).status()).isEqualTo(401);
        assertThat(call(HttpMethod.GET, "/api/assets", "gecersiz", null).status()).isEqualTo(401);
        String personel = login("personel");
        assertThat(call(HttpMethod.GET, "/api/assets", personel, null).status()).isEqualTo(403);
        assertThat(call(HttpMethod.GET, "/api/audit", login("teknisyen"), null).status()).isEqualTo(403);
    }

    @Test @Order(2)
    void zimmetYalnizcaTeslimAlanTarafindanOnaylanir() throws Exception {
        String tek = login("teknisyen");
        var created = call(HttpMethod.POST, "/api/assets/2/assign", tek, "{\"userId\":3}");
        assertThat(created.status()).isEqualTo(201);
        long id = created.body().get("id").asLong();

        assertThat(call(HttpMethod.POST, "/api/assets/2/assign", tek, "{\"userId\":4}").status()).isEqualTo(409);
        assertThat(call(HttpMethod.POST, "/api/assignments/" + id + "/accept", login("personel2"), null).status()).isEqualTo(404);
        assertThat(call(HttpMethod.GET, "/api/assignments/" + id, login("personel2"), null).status()).isEqualTo(404);

        var accepted = call(HttpMethod.POST, "/api/assignments/" + id + "/accept", login("personel"), null);
        assertThat(accepted.body().get("status").asText()).isEqualTo("ONAYLANDI");
        assertThat(call(HttpMethod.GET, "/api/assets/2", tek, null).body().at("/asset/status").asText()).isEqualTo("ZIMMETLI");
    }

    @Test @Order(3)
    void softDeleteKaydiSaklarVeDenetimIziYazar() throws Exception {
        String admin = login("admin");
        assertThat(call(HttpMethod.DELETE, "/api/assets/2", admin, null).status()).isEqualTo(409); // zimmetli
        assertThat(call(HttpMethod.DELETE, "/api/assets/5", admin, null).status()).isEqualTo(204);
        assertThat(call(HttpMethod.GET, "/api/assets/5", admin, null).status()).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT is_deleted FROM assets WHERE id = 5", Boolean.class)).isTrue();

        var log = jdbc.queryForMap("SELECT username, ip_address, action FROM audit_logs WHERE entity_type='Asset' AND entity_id=5");
        assertThat(log.get("username")).isEqualTo("admin");
        assertThat(log.get("ip_address")).isNotNull();
        assertThat(log.get("action")).isEqualTo("DELETE");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM audit_logs")).hasMessageContaining("degistirilemez");
    }

    @Test @Order(4)
    void parolaOzetiDenetimIzineGirmez() throws Exception {
        var res = call(HttpMethod.POST, "/api/users", login("admin"),
                "{\"username\":\"yeni.personel\",\"password\":\"GecerliParola1\",\"fullName\":\"Yeni\",\"role\":\"PERSONEL\",\"unitId\":2}");
        assertThat(res.status()).isEqualTo(201);
        String values = jdbc.queryForObject(
                "SELECT new_values FROM audit_logs WHERE entity_type='AppUser' AND action='CREATE'", String.class);
        assertThat(values).contains("yeni.personel").doesNotContain("password").doesNotContain("$2a$");
    }

    @Test @Order(5)
    void talepAkisiVeSahiplik() throws Exception {
        String personel = login("personel");
        String body = "{\"type\":\"ARIZA\",\"priority\":\"YUKSEK\",\"title\":\"Ekran titriyor\",\"description\":\"Aralıklı titreme\",\"assetId\":1}";
        var created = call(HttpMethod.POST, "/api/requests", personel, body);
        assertThat(created.status()).isEqualTo(201);
        long id = created.body().get("id").asLong();

        assertThat(call(HttpMethod.POST, "/api/requests", login("personel2"), body).status()).isEqualTo(409);
        assertThat(call(HttpMethod.POST, "/api/requests/" + id + "/cancel", login("personel2"), null).status()).isEqualTo(404);
        assertThat(call(HttpMethod.GET, "/api/requests", login("personel2"), null).body().get("totalElements").asInt()).isZero();

        String tek = login("teknisyen");
        assertThat(call(HttpMethod.POST, "/api/requests/" + id + "/take", tek, null).status()).isEqualTo(200);
        var done = call(HttpMethod.POST, "/api/requests/" + id + "/resolve", tek, "{\"resolution\":\"Kablo değiştirildi\"}");
        assertThat(done.body().get("status").asText()).isEqualTo("COZULDU");
    }

    @Test @Order(6)
    void sayimEksikVeFazlayiBulur() throws Exception {
        String admin = login("admin");
        var opened = call(HttpMethod.POST, "/api/counts", admin, "{\"name\":\"2026 yıl sonu\",\"unitId\":2}");
        assertThat(opened.status()).isEqualTo(201);
        long id = opened.body().get("id").asLong();
        assertThat(call(HttpMethod.POST, "/api/counts", admin, "{\"name\":\"ikinci\",\"unitId\":2}").status()).isEqualTo(409);

        call(HttpMethod.POST, "/api/counts/" + id + "/scan", admin, "{\"tag\":\"bil-0001\"}"); // beklenen
        call(HttpMethod.POST, "/api/counts/" + id + "/scan", admin, "{\"tag\":\"YAZ-0001\"}"); // başka birimin
        var detail = call(HttpMethod.POST, "/api/counts/" + id + "/close", admin, null).body();
        assertThat(detail.get("expected").asInt()).isEqualTo(3);
        assertThat(detail.get("missing").asInt()).isEqualTo(2);
        assertThat(detail.get("surplus").asInt()).isEqualTo(1);
        assertThat(call(HttpMethod.POST, "/api/counts/" + id + "/scan", admin, "{\"tag\":\"MON-0001\"}").status()).isEqualTo(409);
    }

    @Test @Order(7)
    void sayfalamaSiralamaVeRaporlar() throws Exception {
        String admin = login("admin");
        var page = call(HttpMethod.GET, "/api/assets?size=500&sort=olmayanAlan", admin, null).body();
        assertThat(page.get("size").asInt()).isEqualTo(100);
        assertThat(call(HttpMethod.GET, "/api/assets?q=%25", admin, null).body().get("totalElements").asInt()).isZero();
        var report = call(HttpMethod.GET, "/api/reports/summary", admin, null).body();
        assertThat(report.get("assets")).hasSize(3);
        assertThat(report.get("requests")).hasSize(3);
        assertThat(call(HttpMethod.GET, "/api/audit?entityType=Asset", admin, null).body().get("totalElements").asInt()).isPositive();
    }

    @Test @Order(8)
    void besHataliGiristenSonraKilitlenir() throws Exception {
        String wrong = "{\"username\":\"personel2\",\"password\":\"yanlis-parola\"}";
        for (int i = 0; i < 5; i++) assertThat(call(HttpMethod.POST, "/api/auth/login", null, wrong).status()).isEqualTo(401);
        assertThat(call(HttpMethod.POST, "/api/auth/login", null, wrong).status()).isEqualTo(429);
    }

    @Test @Order(20)
    void aramaBuyukHarfliEtiketiVeTurkceIHarfiniBulur() throws Exception {
        String tek = login("teknisyen");
        for (String q : new String[] {"BIL-0001", "bil-0001", "Bilgi"}) {
            var res = mvc.perform(get("/api/assets").param("q", q).header("Authorization", "Bearer " + tek))
                    .andReturn().getResponse();
            assertThat(res.getStatus()).isEqualTo(200);
            if (!q.equals("Bilgi")) assertThat(res.getContentAsString()).as(q).contains("BIL-0001");
        }
        var masaustu = mvc.perform(get("/api/assets").param("q", "DİZÜSTÜ").header("Authorization", "Bearer " + tek))
                .andReturn().getResponse().getContentAsString();
        assertThat(masaustu).contains("BIL-0001");
    }
}
