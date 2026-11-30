package com.alexwebcoder.pcshop.common;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Origins allowed to call the API from another site. Empty by default: the
 * frontend reaches the API through the dev proxy or the same host, so no
 * cross-origin access is needed until a deployment says otherwise.
 */
@ConfigurationProperties("shop.cors")
public record CorsProperties(@DefaultValue List<String> allowedOrigins) {
}
