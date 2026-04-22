package tn.stadna.project.services.userServices;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ForumSentimentApiResponse(String mood, Double confidence, String rawLabel) {}
