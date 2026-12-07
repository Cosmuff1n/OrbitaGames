package cl.orbitagames.serviceimpl;

import cl.orbitagames.dto.*;
import cl.orbitagames.exception.DomainException;
import cl.orbitagames.model.UserProfileEntity;
import cl.orbitagames.repository.UserProfileRepository;
import cl.orbitagames.service.UserProfileService;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository repository;

    @Override
    @Transactional(readOnly = true)
    public UserProfileDto mine(String cognitoSub) {
        return toDto(repository.findByCognitoSub(cognitoSub)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Perfil inexistente.")));
    }

    @Override
    @Transactional
    public UserProfileDto updateMine(String cognitoSub, UserProfileDto request) {
        requireNoServerControlledFields(request);
        if (request.cognitoSub() != null) {
            throw invalidProfile("No se puede especificar cognitoSub al editar el perfil propio.");
        }
        UserProfileEntity profile = repository.findByCognitoSub(cognitoSub).orElseGet(() -> {
            UserProfileEntity created = new UserProfileEntity();
            created.setCognitoSub(cognitoSub);
            created.setCreatedAt(Instant.now());
            return created;
        });
        profile.setName(request.name().trim());
        profile.setEmail(request.email().trim());
        return toDto(repository.save(profile));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserProfileDto> all() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public UserProfileDto create(UserProfileDto request) {
        requireNoServerControlledFields(request);
        String targetSub = requireAdminCognitoSub(request);
        if (repository.findByCognitoSub(targetSub).isPresent()) {
            throw new DomainException(HttpStatus.CONFLICT, "PROFILE_EXISTS", "Ya existe un perfil con ese sub.");
        }
        UserProfileEntity profile = new UserProfileEntity();
        profile.setCognitoSub(targetSub);
        profile.setCreatedAt(Instant.now());
        profile.setName(request.name().trim());
        profile.setEmail(request.email().trim());
        return toDto(repository.save(profile));
    }

    @Override
    @Transactional
    public UserProfileDto update(Long profileId, UserProfileDto request) {
        requireNoServerControlledFields(request);
        String targetSub = requireAdminCognitoSub(request);
        UserProfileEntity profile = find(profileId);
        repository.findByCognitoSub(targetSub).ifPresent(existing -> {
            if (!existing.getId().equals(profileId)) {
                throw new DomainException(HttpStatus.CONFLICT, "PROFILE_EXISTS", "Ese sub ya tiene un perfil.");
            }
        });
        profile.setCognitoSub(targetSub);
        profile.setName(request.name().trim());
        profile.setEmail(request.email().trim());
        return toDto(repository.save(profile));
    }

    @Override
    @Transactional
    public void delete(Long profileId) {
        repository.delete(find(profileId));
    }

    private void requireNoServerControlledFields(UserProfileDto request) {
        if (request.id() != null || request.createdAt() != null) {
            throw invalidProfile("id y createdAt son datos controlados por el servidor.");
        }
    }

    private String requireAdminCognitoSub(UserProfileDto request) {
        if (request.cognitoSub() == null || request.cognitoSub().isBlank()) {
            throw invalidProfile("El identificador Cognito es obligatorio en administración.");
        }
        return request.cognitoSub().trim();
    }

    private DomainException invalidProfile(String message) {
        return new DomainException(HttpStatus.BAD_REQUEST, "INVALID_PROFILE", message);
    }

    private UserProfileEntity find(Long profileId) {
        return repository.findById(profileId).orElseThrow(()
                -> new DomainException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Perfil inexistente."));
    }

    private UserProfileDto toDto(UserProfileEntity profile) {
        return new UserProfileDto(profile.getId(), profile.getCognitoSub(), profile.getName(),
                profile.getEmail(), profile.getCreatedAt());
    }
}
