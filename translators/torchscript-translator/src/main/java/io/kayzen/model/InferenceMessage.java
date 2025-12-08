package io.kayzen.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;
import java.util.Map;

public class InferenceMessage {

  private InferenceMessage() {
  }

  @AllArgsConstructor
  @EqualsAndHashCode
  @Getter
  @ToString
  public static class CampaignRequestData {

    // campaign Id
    @JsonProperty("id")
    private final int id;
    // campaign features
    @JsonInclude(Include.NON_NULL)
    @JsonProperty("features")
    private final Map<String, Float> features;
  }

  @AllArgsConstructor
  @EqualsAndHashCode
  @Getter
  @ToString
  public static class InferenceRequest {
    @JsonProperty("campaigns")
    private final List<CampaignRequestData> campaigns;
  }

  @AllArgsConstructor
  @EqualsAndHashCode
  @Getter
  @ToString
  public static class CampaignResponseData {

    // Final campaign Id
    private final int id;
    // cpi prediction
    private final double prediction;
  }

  @AllArgsConstructor
  @EqualsAndHashCode
  @Getter
  @ToString
  public static class InferenceResponse {
    // campaigns with cpi predictions
    // size must be same as campaigns passed in the inference request
    private final List<CampaignResponseData> campaigns;
  }
}
