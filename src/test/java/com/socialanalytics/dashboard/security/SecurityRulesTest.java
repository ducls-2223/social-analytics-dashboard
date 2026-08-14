package com.socialanalytics.dashboard.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityRulesTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anonymousRequestToApiIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/posts"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void loginPageIsPublicAndOffersBothProviders() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/oauth2/authorization/facebook")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/oauth2/authorization/twitter")));
    }

    @Test
    void swaggerEndpointsStayPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void facebookAuthorizationRedirectsToFacebookWithClientId() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/facebook"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location",
                        org.hamcrest.Matchers.containsString("facebook.com")))
                .andExpect(header().string("Location",
                        org.hamcrest.Matchers.containsString("client_id=test-facebook-client")));
    }

    @Test
    void twitterAuthorizationUsesPkceChallenge() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/twitter"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("x.com/i/oauth2/authorize")))
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("code_challenge=")))
                .andExpect(header().string("Location",
                        org.hamcrest.Matchers.containsString("code_challenge_method=S256")));
    }

    @Test
    @WithMockUser
    void authenticatedGetIsAllowed() throws Exception {
        mockMvc.perform(get("/posts")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser
    void postWithoutCsrfTokenIsForbidden() throws Exception {
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"externalPostId\":\"fb_x\",\"provider\":\"FACEBOOK\",\"content\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void postWithCsrfTokenIsAccepted() throws Exception {
        mockMvc.perform(post("/posts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"externalPostId\":\"fb_csrf\",\"provider\":\"FACEBOOK\",\"content\":\"x\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser
    void csrfTokenIsPublishedAsReadableCookie() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    @WithMockUser
    void dashboardRendersCsrfHiddenFieldInsideUploadForm() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")));
    }

    @Test
    @WithMockUser
    void rootRedirectsToDashboard() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }
}
