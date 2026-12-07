package com.izzdev.wedding;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RsvpRepository extends JpaRepository<Rsvp, Long> {
    List<Rsvp> findAllByOrderByCreatedAtDesc();
    List<Rsvp> findAllByAttendingOrderByCreatedAtDesc(boolean attending);
    long countByAttendingTrue();
    long countByAttendingFalse();

    @Query("select coalesce(sum(r.pax), 0) from Rsvp r where r.attending = true")
    long sumPaxByAttendingTrue();

    @Query("select r from Rsvp r where r.message is not null and trim(r.message) <> '' order by r.createdAt desc")
    List<Rsvp> findRecentWishes(Pageable pageable);
}
