package com.ecoenergy.ecoenergyapi.domain.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<BookingEntity, Long> {

    @Query("""
            select count(b) > 0 from BookingEntity b
            where b.charger.id = :chargerId
              and b.status = com.ecoenergy.ecoenergyapi.domain.booking.BookingStatus.ACTIVE
              and b.startTime < :endTime
              and b.endTime > :startTime
            """)
    boolean existsActiveOverlap(
            @Param("chargerId") Long chargerId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("select b from BookingEntity b join fetch b.charger order by b.startTime asc")
    List<BookingEntity> findAllWithChargerOrderByStartTimeAsc();

    @Query("select b from BookingEntity b join fetch b.charger where b.id = :id")
    Optional<BookingEntity> findByIdWithCharger(@Param("id") Long id);
}
