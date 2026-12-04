package az.iktex.organization.structure.testders.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

// Bonus: konflikt (409) alanda əməliyyatı 3 dəfəyə qədər təkrarlayır.
// Bu bean-in özündə @Transactional YOXDUR: hər cəhd IsolationDemoService-in proxy-si üzərindən
// çağırılır, ona görə hər dəfə YENİ tranzaksiya açılır və təzə məlumat oxunur.
@Slf4j
@Service
public class RetryService {

    private static final int MAX_ATTEMPTS = 3;

    public <T> T retry(Supplier<T> action) {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (ConcurrencyFailureException ex) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw ex;
                }
                log.info("Concurrency conflict, retrying (attempt {} of {}): {}", attempt + 1, MAX_ATTEMPTS, ex.getMessage());
            }
        }
    }
}
