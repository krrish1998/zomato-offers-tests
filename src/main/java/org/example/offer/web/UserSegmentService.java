package org.example.offer.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Service
public class UserSegmentService {
    private final WebClient webClient;

    public UserSegmentService(@Value("${USER_SEGMENT_BASE_URL:http://localhost:1080}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public String fetchSegmentForUserOrThrow(int userId) {
        Map<?, ?> response = webClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/user_segment").queryParam("user_id", userId).build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, r ->
                        Mono.error(new UpstreamException("user_segment upstream " + r.statusCode().value())))
                .bodyToMono(Map.class)
                .block();
        return response == null ? null : (String) response.get("segment");
    }
}
