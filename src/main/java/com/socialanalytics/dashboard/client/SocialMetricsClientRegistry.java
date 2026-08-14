package com.socialanalytics.dashboard.client;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.entity.SocialProvider;

@Component
public class SocialMetricsClientRegistry {

    private final Map<SocialProvider, SocialMetricsClient> clients = new EnumMap<>(SocialProvider.class);

    public SocialMetricsClientRegistry(List<SocialMetricsClient> availableClients) {
        availableClients.forEach(client -> clients.put(client.provider(), client));
    }

    public SocialMetricsClient forProvider(SocialProvider provider) {
        SocialMetricsClient client = clients.get(provider);
        if (client == null) {
            throw new IllegalStateException("No metrics client registered for provider " + provider);
        }
        return client;
    }
}
