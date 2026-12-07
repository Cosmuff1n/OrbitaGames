package cl.orbitagames.controller;

import cl.orbitagames.dto.*;
import cl.orbitagames.service.UserProfileService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/users")
public class UserProfileController {

    private final UserProfileService service;

    @GetMapping("/me")
    public UserProfileDto mine(@RequestHeader("X-Member-Sub") String memberSub) {
        return service.mine(memberSub);
    }

    @PutMapping("/me")
    public UserProfileDto saveMine(@RequestHeader("X-Member-Sub") String memberSub,
            @Valid @RequestBody UserProfileDto request) {
        return service.updateMine(memberSub, request);
    }

    @GetMapping("/admin")
    public List<UserProfileDto> all() {
        return service.all();
    }

    @PostMapping("/admin")
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileDto create(@Valid @RequestBody UserProfileDto request) {
        return service.create(request);
    }

    @PutMapping("/admin/{profileId}")
    public UserProfileDto update(@PathVariable Long profileId, @Valid @RequestBody UserProfileDto request) {
        return service.update(profileId, request);
    }

    @DeleteMapping("/admin/{profileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long profileId) {
        service.delete(profileId);
    }
}
