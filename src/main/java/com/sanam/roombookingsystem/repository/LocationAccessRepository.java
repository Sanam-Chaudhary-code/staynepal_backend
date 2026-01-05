package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.LocationAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface LocationAccessRepository extends JpaRepository<LocationAccess, Long> {

    boolean existsByUserIdAndRoomIdAndAccessEndAfter(Long userId, Long roomId, LocalDateTime now);
}