package kg.coffee.service;

import kg.coffee.dto.DashboardStats;
import kg.coffee.dto.SupportForm;
import kg.coffee.entity.Creator;
import kg.coffee.entity.Support;
import kg.coffee.entity.SupportStatus;
import kg.coffee.exception.NotFoundException;
import kg.coffee.repository.SupportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SupportService {

    /** Monthly totals follow the creators' local calendar. */
    public static final ZoneId ZONE = ZoneId.of("Asia/Bishkek");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SupportRepository supportRepository;
    private final CreatorService creatorService;

    /** Creates a PENDING support; it only counts once the payment webhook confirms it. */
    @Transactional
    public Support start(String slug, SupportForm form) {
        Creator creator = creatorService.bySlug(slug);
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String message = StringUtils.hasText(form.getMessage()) ? form.getMessage().trim() : null;
        return supportRepository.save(new Support(creator, form.getSupporterName().trim(), message,
                form.getCoffees(), form.isPrivateMessage(), token));
    }

    @Transactional(readOnly = true)
    public Support byCheckoutToken(String token) {
        return supportRepository.findByCheckoutToken(token)
                .orElseThrow(() -> new NotFoundException("Checkout not found"));
    }

    @Transactional(readOnly = true)
    public List<Support> publicFeed(Creator creator) {
        return supportRepository.findTop20ByCreatorIdAndStatusOrderByPaidAtDesc(creator.getId(), SupportStatus.PAID);
    }

    @Transactional(readOnly = true)
    public Page<Support> paidSupports(Long creatorId, Pageable pageable) {
        return supportRepository.findByCreatorIdAndStatus(creatorId, SupportStatus.PAID, pageable);
    }

    @Transactional(readOnly = true)
    public DashboardStats stats(Creator creator) {
        Long id = creator.getId();
        var monthStart = LocalDate.now(ZONE).withDayOfMonth(1).atStartOfDay(ZONE).toInstant();
        BigDecimal thisMonth = supportRepository.earnedSince(id, monthStart);
        Integer goalPercent = null;
        if (creator.getMonthlyGoal() != null && creator.getMonthlyGoal().signum() > 0) {
            goalPercent = thisMonth.multiply(BigDecimal.valueOf(100))
                    .divide(creator.getMonthlyGoal(), 0, RoundingMode.DOWN).min(BigDecimal.valueOf(100)).intValue();
        }
        return new DashboardStats(supportRepository.totalEarned(id), thisMonth,
                supportRepository.countByCreatorIdAndStatus(id, SupportStatus.PAID),
                supportRepository.totalCoffees(id), goalPercent);
    }
}
