package com.pnu.quitvape.web;

import com.pnu.quitvape.domain.Craving;
import com.pnu.quitvape.domain.User;
import com.pnu.quitvape.service.CravingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/cravings")
@RequiredArgsConstructor
public class CravingController {

    private final CravingService cravingService;

    @PostMapping
    public CravingDto log(@AuthenticationPrincipal User user,
                          @Valid @RequestBody CravingRequest request) {
        Craving saved = cravingService.log(
                user,
                request.occurredAt(),
                request.intensity().shortValue(),
                request.trigger(),
                request.note(),
                request.resisted());
        return CravingDto.from(saved);
    }

    @GetMapping
    public List<CravingDto> recent(@AuthenticationPrincipal User user,
                                   @RequestParam(defaultValue = "30") int days) {
        return cravingService.recent(user, days).stream().map(CravingDto::from).toList();
    }

    @GetMapping("/daily")
    public List<DailyDto> daily(@AuthenticationPrincipal User user,
                                @RequestParam(defaultValue = "14") int days) {
        return cravingService.daily(user, days).stream()
                .map(d -> new DailyDto(d.date(), d.cravings(), d.resisted()))
                .toList();
    }

    @GetMapping("/triggers")
    public List<TriggerDto> triggers(@AuthenticationPrincipal User user,
                                     @RequestParam(defaultValue = "30") int days) {
        return cravingService.byTrigger(user, days).stream()
                .map(t -> new TriggerDto(t.trigger(), t.total(), t.resisted()))
                .toList();
    }

    public record CravingRequest(
            OffsetDateTime occurredAt,
            @NotNull @Min(1) @Max(10) Integer intensity,
            Craving.Trigger trigger,
            String note,
            boolean resisted) {}

    public record CravingDto(Long id, OffsetDateTime occurredAt, int intensity,
                             Craving.Trigger trigger, String note, boolean resisted) {
        static CravingDto from(Craving c) {
            return new CravingDto(c.getId(), c.getOccurredAt(), c.getIntensity(),
                    c.getTrigger(), c.getNote(), c.isResisted());
        }
    }

    public record DailyDto(LocalDate date, long cravings, long resisted) {}

    public record TriggerDto(Craving.Trigger trigger, long total, long resisted) {}
}
