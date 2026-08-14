package com.socialanalytics.dashboard.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.verify;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.entity.User;
import com.socialanalytics.dashboard.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class SocialOAuth2UserServiceTest {

    private static final Instant EXPIRES_AT = Instant.parse("2026-08-13T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;

    private SocialOAuth2UserService service;

    @BeforeEach
    void setUp() {
        service = new SocialOAuth2UserService(delegate, userRepository);
    }

    @Test
    void facebookLoginStoresNewUserWithAccessToken() {
        stubDelegate(Map.of("id", "fb-42", "name", "Le Duc", "email", "duc@example.com"), "id");
        when(userRepository.findByProviderAndSocialId(SocialProvider.FACEBOOK, "fb-42")).thenReturn(Optional.empty());

        OAuth2User principal = service.loadUser(userRequest("facebook"));

        assertThat(principal.getName()).isEqualTo("fb-42");
        User saved = captureSavedUser();
        assertThat(saved.getProvider()).isEqualTo(SocialProvider.FACEBOOK);
        assertThat(saved.getSocialId()).isEqualTo("fb-42");
        assertThat(saved.getDisplayName()).isEqualTo("Le Duc");
        assertThat(saved.getEmail()).isEqualTo("duc@example.com");
        assertThat(saved.getAccessToken()).isEqualTo("token-value");
        assertThat(saved.getTokenExpiresAt()).isEqualTo(EXPIRES_AT);
    }

    @Test
    void twitterLoginFlattensNestedDataPayload() {
        stubDelegate(Map.of("data", Map.of("id", "tw-7", "name", "Duc", "username", "ducls")), "data");
        when(userRepository.findByProviderAndSocialId(SocialProvider.TWITTER, "tw-7")).thenReturn(Optional.empty());

        OAuth2User principal = service.loadUser(userRequest("twitter"));

        assertThat(principal.getName()).isEqualTo("tw-7");
        assertThat(principal.getAttributes()).containsEntry("username", "ducls").doesNotContainKey("data");
        assertThat(captureSavedUser().getDisplayName()).isEqualTo("Duc");
    }

    @Test
    void repeatedLoginUpdatesExistingUserInsteadOfInserting() {
        User existing = new User("fb-42", SocialProvider.FACEBOOK, "Old Name");
        existing.setAccessToken("stale-token");
        stubDelegate(Map.of("id", "fb-42", "name", "New Name"), "id");
        when(userRepository.findByProviderAndSocialId(SocialProvider.FACEBOOK, "fb-42"))
                .thenReturn(Optional.of(existing));

        service.loadUser(userRequest("facebook"));

        User saved = captureSavedUser();
        assertThat(saved).isSameAs(existing);
        assertThat(saved.getDisplayName()).isEqualTo("New Name");
        assertThat(saved.getAccessToken()).isEqualTo("token-value");
    }

    @Test
    void fallsBackToUsernameWhenProviderSendsNoName() {
        stubDelegate(Map.of("data", Map.of("id", "tw-9", "username", "ducls")), "data");
        when(userRepository.findByProviderAndSocialId(SocialProvider.TWITTER, "tw-9")).thenReturn(Optional.empty());

        service.loadUser(userRequest("twitter"));

        assertThat(captureSavedUser().getDisplayName()).isEqualTo("ducls");
    }

    @Test
    void unsupportedRegistrationIdIsRejected() {
        stubDelegate(Map.of("id", "ig-1", "name", "x"), "id");

        assertThatThrownBy(() -> service.loadUser(userRequest("instagram")))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Unsupported provider");
    }

    @Test
    void missingIdAttributeIsRejected() {
        stubDelegate(Map.of("name", "no id here"), "name");

        assertThatThrownBy(() -> service.loadUser(userRequest("facebook")))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("no 'id'");
    }

    private void stubDelegate(Map<String, Object> attributes, String nameAttribute) {
        OAuth2User user = new DefaultOAuth2User(
                Set.of(new SimpleGrantedAuthority("ROLE_USER")), attributes, nameAttribute);
        when(delegate.loadUser(any(OAuth2UserRequest.class))).thenReturn(user);
    }

    private User captureSavedUser() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        return captor.getValue();
    }

    private OAuth2UserRequest userRequest(String registrationId) {
        ClientRegistration registration = ClientRegistration.withRegistrationId(registrationId)
                .clientId("client-id")
                .clientSecret("secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/" + registrationId)
                .authorizationUri("https://example.com/authorize")
                .tokenUri("https://example.com/token")
                .userInfoUri("https://example.com/userinfo")
                .userNameAttributeName("id")
                .build();
        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "token-value", Instant.parse("2026-08-13T09:00:00Z"), EXPIRES_AT);
        return new OAuth2UserRequest(registration, token);
    }
}
