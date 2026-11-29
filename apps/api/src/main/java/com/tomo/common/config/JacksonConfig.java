package com.tomo.common.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** API 요청의 문자열, 정수 및 Enum 타입 강제 변환을 제한한다. */
@Configuration(proxyBeanMethods = false)
public class JacksonConfig {
  /**
   * 요청에 명시한 JSON 타입을 유지하도록 Jackson을 설정한다.
   *
   * @return ObjectMapper 구성 함수
   */
  @Bean
  public Jackson2ObjectMapperBuilderCustomizer strictRequestTypes() {
    return builder ->
        builder.postConfigurer(
            mapper -> {
              mapper
                  .coercionConfigFor(LogicalType.Textual)
                  .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                  .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                  .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
              mapper
                  .coercionConfigFor(LogicalType.Integer)
                  .setCoercion(CoercionInputShape.String, CoercionAction.Fail)
                  .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                  .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail)
                  .setCoercion(CoercionInputShape.EmptyString, CoercionAction.Fail);
              mapper
                  .coercionConfigFor(LogicalType.Enum)
                  .setCoercion(CoercionInputShape.EmptyString, CoercionAction.Fail);
              mapper
                  .coercionConfigFor(LogicalType.DateTime)
                  .setCoercion(CoercionInputShape.EmptyString, CoercionAction.Fail);
              mapper.enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS);
            });
  }
}
