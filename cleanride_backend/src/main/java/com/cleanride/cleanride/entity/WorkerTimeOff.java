package com.cleanride.cleanride.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "worker_time_off")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkerTimeOff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "worker_id", nullable = false)
    private Integer workerId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** van olyan hogy nem tudod meddig van el igy van open ended le zárás amit az admin tudd lézárni */
    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "reason")
    private String reason;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
}
