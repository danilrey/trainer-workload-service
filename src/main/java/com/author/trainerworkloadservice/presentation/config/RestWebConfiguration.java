package com.author.trainerworkloadservice.presentation.config;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.validation.Validator;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
public class RestWebConfiguration implements WebMvcConfigurer {
    private static final String API_URL_PATTERN = "/api/*";

    @Bean
    public FilterRegistrationBean<RestTransactionFilter> restTransactionFilterRegistration() {
        FilterRegistrationBean<RestTransactionFilter> registration =
                new FilterRegistrationBean<>(new RestTransactionFilter());
        registration.addUrlPatterns(API_URL_PATTERN);
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);

        return registration;
    }

    public static LocalValidatorFactoryBean createValidator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        return validator;
    }

    public static JacksonJsonHttpMessageConverter createJsonConverter() {
        return new JacksonJsonHttpMessageConverter(
                JsonMapper.builder().disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT));
    }

    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        builder.withJsonConverter(createJsonConverter());
    }

    @Override
    public Validator getValidator() {
        return createValidator();
    }
}
