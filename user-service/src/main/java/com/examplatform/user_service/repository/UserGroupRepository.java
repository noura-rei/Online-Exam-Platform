package com.examplatform.user_service.repository;

import com.examplatform.user_service.entity.UserGroup;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserGroupRepository extends JpaRepository<UserGroup, Long> {

    boolean existsByName(String name);

    Optional<UserGroup> findByName(String name);
}