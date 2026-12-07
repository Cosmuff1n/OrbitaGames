package cl.orbitagames.repository;

import cl.orbitagames.model.UserProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfileEntity, Long> {

    Optional<UserProfileEntity> findByCognitoSub(String cognitoSub);
}
