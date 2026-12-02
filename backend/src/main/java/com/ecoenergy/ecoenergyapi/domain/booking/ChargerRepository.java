package com.ecoenergy.ecoenergyapi.domain.booking;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChargerRepository extends JpaRepository<ChargerEntity, Long> {
    List<ChargerEntity> findAllByOrderByIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ChargerEntity c where c.id = :id")
    Optional<ChargerEntity> findByIdForUpdate(@Param("id") Long id);
}
