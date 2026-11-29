package kg.coffee.service;

import kg.coffee.dto.ProfileForm;
import kg.coffee.dto.SignupForm;
import kg.coffee.entity.Creator;
import kg.coffee.exception.NotFoundException;
import kg.coffee.repository.CreatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CreatorService {

    /** Slugs that would collide with app routes. */
    private static final Set<String> RESERVED = Set.of("login", "logout", "signup", "dashboard", "admin",
            "api", "checkout", "css", "c", "about", "help", "settings");

    private final CreatorRepository creatorRepository;
    private final PasswordEncoder passwordEncoder;

    /** Business-rule errors go into the same BindingResult as validation errors, so the form shows them inline. */
    @Transactional
    public Creator register(SignupForm form, BindingResult errors) {
        String email = form.getEmail().trim().toLowerCase();
        String slug = form.getSlug().trim().toLowerCase();
        if (creatorRepository.existsByEmailIgnoreCase(email)) {
            errors.rejectValue("email", "taken", "An account with this email already exists");
        }
        if (RESERVED.contains(slug) || creatorRepository.existsBySlug(slug)) {
            errors.rejectValue("slug", "taken", "This page address is taken");
        }
        if (errors.hasErrors()) {
            return null;
        }
        return creatorRepository.save(new Creator(email, passwordEncoder.encode(form.getPassword()), slug,
                form.getDisplayName().trim(), form.getCoffeePrice()));
    }

    @Transactional
    public void updateProfile(Long creatorId, ProfileForm form) {
        Creator c = get(creatorId);
        c.setDisplayName(form.getDisplayName().trim());
        c.setBio(StringUtils.hasText(form.getBio()) ? form.getBio().trim() : null);
        c.setCoffeePrice(form.getCoffeePrice());
        c.setMonthlyGoal(form.getMonthlyGoal());
    }

    @Transactional(readOnly = true)
    public Creator get(Long id) {
        return creatorRepository.findById(id).orElseThrow(() -> new NotFoundException("Creator not found"));
    }

    @Transactional(readOnly = true)
    public Creator bySlug(String slug) {
        return creatorRepository.findBySlug(slug.toLowerCase())
                .orElseThrow(() -> new NotFoundException("No page at /c/" + slug));
    }

    @Transactional(readOnly = true)
    public List<Creator> newest() {
        return creatorRepository.findTop6ByOrderByCreatedAtDesc();
    }

    public ProfileForm toForm(Creator c) {
        ProfileForm f = new ProfileForm();
        f.setDisplayName(c.getDisplayName());
        f.setBio(c.getBio());
        f.setCoffeePrice(c.getCoffeePrice());
        f.setMonthlyGoal(c.getMonthlyGoal());
        return f;
    }
}
