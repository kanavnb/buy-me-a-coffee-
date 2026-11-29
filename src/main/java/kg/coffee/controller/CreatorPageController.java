package kg.coffee.controller;

import jakarta.validation.Valid;
import kg.coffee.dto.SupportForm;
import kg.coffee.entity.Creator;
import kg.coffee.entity.Support;
import kg.coffee.service.CreatorService;
import kg.coffee.service.SupportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/** Public creator page: anyone can buy a coffee, no account needed. */
@Controller
@RequiredArgsConstructor
public class CreatorPageController {

    private final CreatorService creatorService;
    private final SupportService supportService;

    @GetMapping("/c/{slug}")
    public String page(@PathVariable String slug, Model model) {
        Creator creator = creatorService.bySlug(slug);
        model.addAttribute("form", new SupportForm());
        fillPage(creator, model);
        return "creator";
    }

    @PostMapping("/c/{slug}/support")
    public String support(@PathVariable String slug, @Valid @ModelAttribute("form") SupportForm form,
                          BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            fillPage(creatorService.bySlug(slug), model);
            return "creator";
        }
        Support support = supportService.start(slug, form);
        return "redirect:/checkout/" + support.getCheckoutToken();
    }

    private void fillPage(Creator creator, Model model) {
        model.addAttribute("creator", creator);
        model.addAttribute("feed", supportService.publicFeed(creator));
        model.addAttribute("stats", supportService.stats(creator));
    }
}
