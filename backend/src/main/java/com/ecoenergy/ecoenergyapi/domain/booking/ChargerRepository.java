package com.ecoenergy.ecoenergyapi.domain.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChargerRepository extends JpaRepository<ChargerEntity, Long> {
    List<ChargerEntity> findAllByOrderByIdAsc();
}
