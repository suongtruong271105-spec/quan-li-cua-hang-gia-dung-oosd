package com.householdstore.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:security-integration-test;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "salespoint.storage.location=./target/test-uploads/security-integration"
})
class SecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    // Dang nhap qua SecurityFilterChain that, dung tai khoan mau.
    private MockHttpSession login(String username, String password)
            throws Exception {

        var result = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername(username))
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    // UC-01: Trang dang nhap duoc truy cap cong khai.
    @Test
    void loginPageShouldBePublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andExpect(unauthenticated());
    }

    @Test
    void managerCanLoginAndAccessManagementPages() throws Exception {
        MockHttpSession session = login("manager", "Manager123");

        mockMvc.perform(get("/manager/products/create").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("products/create"))
                .andExpect(authenticated().withUsername("manager"));

        mockMvc.perform(get("/manager/inventory/import").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void staffCanLoginButCannotAccessManagementPages() throws Exception {
        MockHttpSession session = login("staff", "Staff123");

        mockMvc.perform(get("/products").session(session))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("staff"));

        mockMvc.perform(get("/inventory").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(get("/manager/products/create").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/products/create")
                        .session(session).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void secondStaffAccountHasSamePermissions() throws Exception {
        MockHttpSession session = login("staff2", "123");

        mockMvc.perform(get("/products").session(session))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("staff2"));

        mockMvc.perform(get("/manager/products/create").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginShouldRejectIncorrectPassword() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "manager")
                        .param("password", "wrong-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void anonymousUserShouldBeRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/products"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(unauthenticated());
    }

    // UC-02: Dang xuat huy phien.
    @Test
    void logoutShouldInvalidateSession() throws Exception {
        MockHttpSession session = login("manager", "Manager123");

        mockMvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());

        assertThat(session.isInvalid()).isTrue();

        mockMvc.perform(get("/products"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(unauthenticated());
    }

    // Bao ve yeu cau thay doi du lieu bang CSRF token.
    @Test
    void managerPostWithoutCsrfShouldBeRejected() throws Exception {
        MockHttpSession session = login("manager", "Manager123");

        mockMvc.perform(post("/manager/products/create").session(session))
                .andExpect(status().isForbidden());
    }
}
