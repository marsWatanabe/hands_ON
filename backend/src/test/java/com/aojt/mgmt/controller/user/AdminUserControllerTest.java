package com.aojt.mgmt.controller.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aojt.mgmt.config.SecurityConfig;
import com.aojt.mgmt.config.SecurityErrorHandlers;
import com.aojt.mgmt.dto.common.PageResponse;
import com.aojt.mgmt.repository.user.UserRepository;
import com.aojt.mgmt.service.user.UserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** 管理者アカウントAPIの認可と基本契約を確認する。 */
@WebMvcTest(AdminUserController.class)
@Import({SecurityConfig.class, SecurityErrorHandlers.class})
class AdminUserControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    UserRepository userRepository;

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void list_rejectsRegularUser() throws Exception {
        mvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void list_allowsAdmin() throws Exception {
        org.mockito.Mockito.when(userService.search(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new PageResponse<>(List.of(), new PageResponse.Meta(0, 1, 20, 0)));

        mvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.total").value(0));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void list_rejectsBlankPagingParameter() throws Exception {
        mvc.perform(get("/api/v1/admin/users").param("page", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void delete_rejectsRegularUser() throws Exception {
        mvc.perform(delete("/api/v1/admin/users/2"))
                .andExpect(status().isForbidden());
    }
}
