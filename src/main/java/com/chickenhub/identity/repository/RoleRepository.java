package com.chickenhub.identity.repository;

import com.chickenhub.identity.domain.Role;
import com.chickenhub.identity.domain.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByCode(RoleCode code);
    boolean existsByCode(RoleCode code);
}
