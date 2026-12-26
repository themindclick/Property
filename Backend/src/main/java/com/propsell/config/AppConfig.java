package com.propsell.config;

import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AppConfig implements WebMvcConfigurer {

    private static final List<String> DEFAULT_ALLOWED_ORIGINS = List.of(
            "https://property-brown-seven.vercel.app",
            "http://localhost:5173",
            "http://localhost:3000"
    );

    private final AppProperties props;

    public AppConfig(AppProperties props) {
        this.props = props;
    }

    /** One clock for the whole app, so tests can replace it and time zones stay consistent. */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of(props.timezone()));
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        Set<String> origins = new LinkedHashSet<>();
        if (props.cors() != null && props.cors().allowedOrigins() != null) {
            origins.addAll(props.cors().allowedOrigins());
        }
        origins.addAll(DEFAULT_ALLOWED_ORIGINS);

        registry.addMapping("/api/**")
                .allowedOrigins(origins.toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }

    /** Serve uploaded photos from the upload folder at /files/... */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(props.uploads().directory()).toAbsolutePath().toUri().toString();
        registry.addResourceHandler(props.uploads().publicPath() + "/**").addResourceLocations(location);
    }
}