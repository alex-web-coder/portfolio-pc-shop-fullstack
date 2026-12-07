package com.alexwebcoder.pcshop.chat;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * How many chat messages the whole application answers. Every answer is a paid LLM call,
 * so besides the burst limit per minute there is a daily cap that bounds the cost.
 */
@ConfigurationProperties("shop.chat")
record ChatProperties(
        @DefaultValue("10") int requestsPerMinute,
        @DefaultValue("1000") int requestsPerDay) {
}
