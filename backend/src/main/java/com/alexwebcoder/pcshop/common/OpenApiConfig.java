package com.alexwebcoder.pcshop.common;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "PC Shop API",
        version = "1.0",
        description = "Backend of a demo PC-hardware shop: the product catalog and order placement. "
                + "All products, prices and orders are fictional."))
class OpenApiConfig {
}
