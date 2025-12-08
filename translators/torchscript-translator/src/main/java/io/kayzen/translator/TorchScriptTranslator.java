package io.kayzen.translator;

import ai.djl.modality.Input;
import ai.djl.modality.Output;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDList;
import ai.djl.ndarray.NDManager;
import ai.djl.ndarray.types.DataType;
import ai.djl.ndarray.types.Shape;
import ai.djl.translate.Batchifier;
import ai.djl.translate.ServingTranslator;
import ai.djl.translate.TranslatorContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.kayzen.model.InferenceMessage.CampaignRequestData;
import io.kayzen.model.InferenceMessage.CampaignResponseData;
import io.kayzen.model.InferenceMessage.InferenceRequest;
import io.kayzen.model.InferenceMessage.InferenceResponse;
import io.kayzen.util.PooledByteBuffer;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.kayzen.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TorchScriptTranslator implements ServingTranslator, AutoCloseable {

  private static final Shape SCALAR_SHAPE = new Shape();   // scalar
  private static final String TORCH_SCRIPT_FEATURE_GROUP_KEY = "input1";
  private static final String TORCH_SCRIPT_OUTPUT_KEY = "y_pred";

  private static final Logger logger = LoggerFactory.getLogger(TorchScriptTranslator.class);
  private final List<PooledByteBuffer> recyclablePooledBuffers = new ArrayList<>();
  private int lastCampaignId = -1;

  public TorchScriptTranslator() {
    logger.info(">>> TorchScriptTranslator instantiated.");

    logger.info(">>> Translator loaded from: {}",
        TorchScriptTranslator.class
            .getProtectionDomain()
            .getCodeSource()
            .getLocation());
  }

  @Override
  public NDList processInput(TranslatorContext ctx, Input input) throws Exception {
    String body = input.getAsString(0);
    final InferenceRequest inferenceRequest = Util.objectMapper.readValue(body, InferenceRequest.class);
    if (inferenceRequest == null) {
      throw new IllegalArgumentException("Invalid JSON payload: " + body);
    }
    List<CampaignRequestData> data = inferenceRequest.getCampaigns();
    if (data == null || data.isEmpty()) {
      throw new IllegalArgumentException("No campaigns found in request: " + body);
    }

    if (data.size() != 1) {
      throw new IllegalArgumentException(
          "Expected exactly one campaign per request, found: " + data.size());
    }

    CampaignRequestData campaignRequestData = data.get(0);
    lastCampaignId = campaignRequestData.getId();
    final Map<String, Float> features = campaignRequestData.getFeatures();

    NDManager mgr = ctx.getNDManager();
    NDList nd = new NDList(features.size());

    for (Map.Entry<String, Float> feature : features.entrySet()) {
      String featureName = feature.getKey();
      float value = feature.getValue();

      PooledByteBuffer pooled = PooledByteBuffer.getPooledBuffer(recyclablePooledBuffers);
      ByteBuffer bb = pooled.getBuffer();
      bb.clear();
      bb.putFloat(value);
      bb.flip();

      NDArray arr = mgr.create(bb, SCALAR_SHAPE, DataType.FLOAT32);
      arr.setName(TORCH_SCRIPT_FEATURE_GROUP_KEY + "." + featureName);
      nd.add(arr);
    }

    return nd;
  }

  @Override
  public Output processOutput(TranslatorContext ctx, NDList list) throws JsonProcessingException {
    float cpi = list.get(TORCH_SCRIPT_OUTPUT_KEY).getFloat();
    CampaignResponseData campaignResponseData = new CampaignResponseData(lastCampaignId, cpi);
    InferenceResponse inferenceResponse = new InferenceResponse(List.of(campaignResponseData));
    String responseBody = Util.objectMapper.writeValueAsString(inferenceResponse);

    Output out = new Output();
    out.add(responseBody.getBytes(StandardCharsets.UTF_8));
    out.addProperty("content-type", "application/json");
    return out;
  }

  @Override
  public Batchifier getBatchifier() {
    return Batchifier.STACK;
  }

  @Override
  public void close() {
    for (PooledByteBuffer pooled : recyclablePooledBuffers) {
      pooled.recycle();
    }
    recyclablePooledBuffers.clear();
  }

  @Override
  public void setArguments(Map<String, ?> map) {

  }
}
