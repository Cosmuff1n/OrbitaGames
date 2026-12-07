package cl.orbitagames.service;

import cl.orbitagames.dto.*;
import java.util.List;

public interface UserProfileService {

    UserProfileDto mine(String cognitoSub);

    UserProfileDto updateMine(String cognitoSub, UserProfileDto request);

    List<UserProfileDto> all();

    UserProfileDto create(UserProfileDto request);

    UserProfileDto update(Long profileId, UserProfileDto request);

    void delete(Long profileId);
}
