package az.iktex.organization.structure.testders.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

/**
 * Dil əvvəlcə ?lang= parametrindən, sonra Accept-Language header-indən oxunur.
 * az/aze, en/eng, ru/rus qəbul olunur, tanınmayan dil → az.
 */
public class LanguageLocaleResolver implements LocaleResolver {

    public static final Locale AZ = Locale.of("az");

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        String lang = request.getParameter("lang");
        if (lang == null || lang.isBlank()) {
            lang = request.getHeader("Accept-Language");
        }
        return toLocale(lang);
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        throw new UnsupportedOperationException("Dil ?lang= və ya Accept-Language ilə seçilir");
    }

    private Locale toLocale(String lang) {
        if (lang == null || lang.isBlank()) {
            return AZ;
        }
        // "en-US,en;q=0.9" → "en"
        String code = lang.split("[,;\\-_]")[0].trim().toLowerCase();
        return switch (code) {
            case "en", "eng" -> Locale.ENGLISH;
            case "ru", "rus" -> Locale.of("ru");
            default -> AZ;
        };
    }
}
