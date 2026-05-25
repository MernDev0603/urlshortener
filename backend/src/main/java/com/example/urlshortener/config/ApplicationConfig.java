package com.example.urlshortener.config;

import com.example.urlshortener.application.ShortUrlService;
import com.example.urlshortener.domain.Base62AliasEncoder;
import com.example.urlshortener.persistence.ShortUrlRepository;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class ApplicationConfig {

    @Bean
    Base62AliasEncoder base62AliasEncoder() {
        return new Base62AliasEncoder();
    }

    @Bean
    ShortUrlService shortUrlService(ShortUrlRepository repository,
                                    Base62AliasEncoder encoder) {
        return new ShortUrlService(repository, encoder);
    }
}
