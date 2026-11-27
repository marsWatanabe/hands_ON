package com.aojt.mgmt;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aojt.mgmt.model.Role;
import com.aojt.mgmt.model.User;
import com.aojt.mgmt.repository.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** アカウント更新、失効、ADMIN無効化を実際の認証設定とH2で確認する結合テスト。 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountManagementApiIntegrationTest {

    private static final String PASSWORD = "password123";
    private static final String NEW_PASSWORD = "new-password123";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void profileUpdateRotatesRefreshTokenAndMovesLoginEmail() throws Exception {
        String oldEmail = uniqueEmail("profile-old");
        String newEmail = uniqueEmail("profile-new");
        JsonNode registered = register(oldEmail, PASSWORD);

        String updatedJson = mvc.perform(put("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(registered.get("accessToken").asText()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson(newEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value(newEmail))
                .andExpect(jsonPath("$.user.active").value(true))
                .andReturn().getResponse().getContentAsString();
        JsonNode updated = objectMapper.readTree(updatedJson);

        authenticatedGet("/api/v1/users/me", registered.get("accessToken").asText(), 401);
        refresh(registered.get("refreshToken").asText(), 401);
        refresh(updated.get("refreshToken").asText(), 200);
        login(oldEmail, PASSWORD, 401);
        login(newEmail, PASSWORD, 200);
    }

    @Test
    void passwordChangeRejectsOldPasswordAndOldRefreshToken() throws Exception {
        String email = uniqueEmail("password");
        JsonNode registered = register(email, PASSWORD);

        mvc.perform(put("/api/v1/users/me/password")
                        .header(HttpHeaders.AUTHORIZATION, bearer(registered.get("accessToken").asText()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"%s","newPassword":"%s"}
                                """.formatted(PASSWORD, NEW_PASSWORD)))
                .andExpect(status().isOk());

        authenticatedGet("/api/v1/users/me", registered.get("accessToken").asText(), 401);
        refresh(registered.get("refreshToken").asText(), 401);
        login(email, PASSWORD, 401);
        login(email, NEW_PASSWORD, 200);
    }

    @Test
    void selfDeletionRejectsSubsequentLoginAndRefresh() throws Exception {
        String email = uniqueEmail("delete-self");
        JsonNode registered = register(email, PASSWORD);

        mvc.perform(delete("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(registered.get("accessToken").asText()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("success"));

        login(email, PASSWORD, 401);
        refresh(registered.get("refreshToken").asText(), 401);
        authenticatedGet("/api/v1/users/me", registered.get("accessToken").asText(), 401);
    }

    @Test
    void adminCanFindAndDisableAnotherAccount() throws Exception {
        String adminEmail = uniqueEmail("admin");
        userRepository.saveAndFlush(new User(
                "管理", "者", adminEmail, passwordEncoder.encode(PASSWORD), Role.ADMIN));
        JsonNode admin = login(adminEmail, PASSWORD, 200);

        String targetEmail = uniqueEmail("admin-target");
        JsonNode target = register(targetEmail, PASSWORD);
        int targetId = target.get("user").get("id").asInt();

        mvc.perform(get("/api/v1/admin/users")
                        .param("query", targetEmail)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin.get("accessToken").asText())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.total").value(1))
                .andExpect(jsonPath("$.data[0].email").value(targetEmail));

        mvc.perform(delete("/api/v1/admin/users/{id}", targetId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin.get("accessToken").asText())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("success"));

        authenticatedGet("/api/v1/users/me", target.get("accessToken").asText(), 401);
        login(targetEmail, PASSWORD, 401);
        mvc.perform(get("/api/v1/admin/users")
                        .param("query", targetEmail)
                        .param("active", "false")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin.get("accessToken").asText())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.total").value(1))
                .andExpect(jsonPath("$.data[0].active").value(false));
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() throws Exception {
        JsonNode registered = register(uniqueEmail("refresh-as-access"), PASSWORD);

        authenticatedGet("/api/v1/users/me", registered.get("refreshToken").asText(), 401);
    }

    @Test
    void wrongCurrentPasswordReturnsBusinessErrorWithoutInvalidatingSession() throws Exception {
        String email = uniqueEmail("wrong-current-password");
        JsonNode registered = register(email, PASSWORD);
        String accessToken = registered.get("accessToken").asText();

        mvc.perform(put("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstname":"Taro","lastname":"Test","email":"%s","currentPassword":"wrong-pass"}
                                """.formatted(email)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BUSINESS_ERROR"));

        authenticatedGet("/api/v1/users/me", accessToken, 200);
    }

    private JsonNode register(String email, String password) throws Exception {
        String json = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstname":"Taro","lastname":"Test","email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    private JsonNode login(String email, String password, int expectedStatus) throws Exception {
        String json = mvc.perform(post("/api/v1/auth/authenticate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return expectedStatus == 200 ? objectMapper.readTree(json) : null;
    }

    private void refresh(String refreshToken, int expectedStatus) throws Exception {
        mvc.perform(post("/api/v1/auth/refresh-token")
                        .header(HttpHeaders.AUTHORIZATION, bearer(refreshToken)))
                .andExpect(status().is(expectedStatus));
    }

    private void authenticatedGet(String path, String token, int expectedStatus) throws Exception {
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().is(expectedStatus));
    }

    private static String profileJson(String email) {
        return """
                {"firstname":"更新","lastname":"利用者","email":"%s","currentPassword":"%s"}
                """.formatted(email, PASSWORD);
    }

    private static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
