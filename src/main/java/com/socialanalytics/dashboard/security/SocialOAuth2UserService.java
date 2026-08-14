package com.socialanalytics.dashboard.security;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.entity.User;
import com.socialanalytics.dashboard.repository.UserRepository;

@Service
public class SocialOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private static final String ID_ATTRIBUTE = "id";
    private static final String NESTED_PAYLOAD_ATTRIBUTE = "data";

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final UserRepository userRepository;

    @Autowired
    public SocialOAuth2UserService(UserRepository userRepository) {
        this(new DefaultOAuth2UserService(), userRepository);
    }

    SocialOAuth2UserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate, UserRepository userRepository) {
        this.delegate = delegate;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest request) {
        OAuth2User oauth2User = delegate.loadUser(request);
        Map<String, Object> attributes = flatten(oauth2User.getAttributes());
        SocialProvider provider = resolveProvider(request.getClientRegistration().getRegistrationId());
        String socialId = requireAttribute(attributes, ID_ATTRIBUTE);

        storeUser(provider, socialId, attributes, request);

        return new DefaultOAuth2User(Set.of(new SimpleGrantedAuthority("ROLE_USER")), attributes, ID_ATTRIBUTE);
    }

    private void storeUser(SocialProvider provider, String socialId, Map<String, Object> attributes,
            OAuth2UserRequest request) {
        User user = userRepository.findByProviderAndSocialId(provider, socialId)
                .orElseGet(() -> new User(socialId, provider, displayNameOf(attributes, socialId)));
        user.setDisplayName(displayNameOf(attributes, socialId));
        user.setEmail(stringOrNull(attributes.get("email")));
        user.setAccessToken(request.getAccessToken().getTokenValue());
        user.setTokenExpiresAt(expiresAt(request));
        userRepository.save(user);
    }

    private Map<String, Object> flatten(Map<String, Object> attributes) {
        Object nested = attributes.get(NESTED_PAYLOAD_ATTRIBUTE);
        if (!(nested instanceof Map<?, ?> nestedMap)) {
            return attributes;
        }
        Map<String, Object> flattened = new HashMap<>(attributes);
        flattened.remove(NESTED_PAYLOAD_ATTRIBUTE);
        nestedMap.forEach((key, value) -> flattened.put(String.valueOf(key), value));
        return flattened;
    }

    private SocialProvider resolveProvider(String registrationId) {
        try {
            return SocialProvider.valueOf(registrationId.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("unsupported_provider"), "Unsupported provider: " + registrationId, e);
        }
    }

    private String requireAttribute(Map<String, Object> attributes, String name) {
        String value = stringOrNull(attributes.get(name));
        if (value == null || value.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("missing_attribute"), "Provider response has no '" + name + "'", null);
        }
        return value;
    }

    private String displayNameOf(Map<String, Object> attributes, String fallback) {
        String name = stringOrNull(attributes.get("name"));
        if (name != null && !name.isBlank()) {
            return name;
        }
        String username = stringOrNull(attributes.get("username"));
        return username == null || username.isBlank() ? fallback : username;
    }

    private Instant expiresAt(OAuth2UserRequest request) {
        return request.getAccessToken() == null ? null : request.getAccessToken().getExpiresAt();
    }

    private String stringOrNull(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
