package com.expense.util;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;

public final class JsonUtil {
  private JsonUtil() {}

  private static final ObjectMapper MAPPER =
      new ObjectMapper()
          .registerModule(new JavaTimeModule())
          .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  public static ObjectMapper mapper() {
    return MAPPER;
  }

  public static <T> T readJson(HttpServletRequest req, Class<T> clazz) throws IOException {
    try (InputStream in = req.getInputStream()) {
      return MAPPER.readValue(in, clazz);
    }
  }
}

