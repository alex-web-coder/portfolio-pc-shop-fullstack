package com.alexwebcoder.pcshop.order;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** How many orders the whole application accepts per minute. */
@ConfigurationProperties("shop.rate-limit")
record RateLimitProperties(@DefaultValue("20") int ordersPerMinute) {
}
