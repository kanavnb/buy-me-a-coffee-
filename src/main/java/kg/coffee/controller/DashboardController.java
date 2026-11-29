package kg.coffee.controller;

import jakarta.validation.Valid;
import kg.coffee.dto.ProfileForm;
import kg.coffee.entity.Creator;
import kg.coffee.service.CreatorService;
import kg.coffee.service.SupportService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.format.DateTimeFormatter;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(SupportService.ZONE);

    private final CreatorService creatorService;
    private final SupportService supportService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal Creator principal, @RequestParam(defaultValue = "0") int page,
                            Model model) {
        Creator creator = creatorService.get(principal.getId());
        model.addAttribute("form", creatorService.toForm(creator));
        fill(creator, Math.max(page, 0), model);
        return "dashboard";
    }

    @PostMapping("/dashboard/profile")
    public String updateProfile(@AuthenticationPrincipal Creator principal,
                                @Valid @ModelAttribute("form") ProfileForm form, BindingResult errors,
                                Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            fill(creatorService.get(principal.getId()), 0, model);
            return "dashboard";
        }
        creatorService.updateProfile(principal.getId(), form);
        redirect.addFlashAttribute("saved", true);
        return "redirect:/dashboard";
    }

    private void fill(Creator creator, int page, Model model) {
        model.addAttribute("creator", creator);
        model.addAttribute("dateFormat", DATE_FORMAT);
        model.addAttribute("stats", supportService.stats(creator));
        model.addAttribute("supports", supportService.paidSupports(creator.getId(),
                PageRequest.of(page, 20, Sort.by(Sort.Direction.DESC, "paidAt"))));
    }
}
