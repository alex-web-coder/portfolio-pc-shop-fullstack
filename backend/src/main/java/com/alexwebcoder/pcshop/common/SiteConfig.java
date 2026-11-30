package com.alexwebcoder.pcshop.common;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the Angular site, which the Docker image bundles into {@code static/},
 * so one container serves the site and the API. In development the site comes
 * from {@code ng serve} instead and {@code static/} is empty.
 */
@Configuration
class SiteConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new ClientRouteFallbackResolver());
    }

    /**
     * Angular routes such as {@code /checkout} exist only in the browser. Opened directly
     * or reloaded, they must return {@code index.html} so the Angular router can take over.
     * Missing files ({@code .js}, {@code .png} …) and API paths still end in a 404.
     */
    private static final class ClientRouteFallbackResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource resource = super.getResource(resourcePath, location);
            if (resource != null || !isClientRoute(resourcePath)) {
                return resource;
            }
            return super.getResource("index.html", location);
        }

        private static boolean isClientRoute(String path) {
            String lastSegment = path.substring(path.lastIndexOf('/') + 1);
            return !path.startsWith("api/") && !path.startsWith("actuator/") && !lastSegment.contains(".");
        }
    }
}
