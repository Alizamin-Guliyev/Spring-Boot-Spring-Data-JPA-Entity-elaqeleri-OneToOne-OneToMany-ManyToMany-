package az.iktex.organization.structure.testders.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;

@Configuration
public class LocaleConfig {

    // Bean adı mütləq "localeResolver" olmalıdır, yoxsa DispatcherServlet onu görmür
    @Bean(name = "localeResolver")
    public LocaleResolver localeResolver() {
        return new LanguageLocaleResolver();
    }
}
