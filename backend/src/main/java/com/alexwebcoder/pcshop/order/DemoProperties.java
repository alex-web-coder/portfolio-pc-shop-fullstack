package com.alexwebcoder.pcshop.order;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Orders with {@code failingOrderEmail} fail on purpose, so the demo can show how
 * the frontend handles a failed checkout. An empty value turns this off.
 */
@ConfigurationProperties("shop.demo")
record DemoProperties(@DefaultValue("fehler@beispiel.de") String failingOrderEmail) {
}
