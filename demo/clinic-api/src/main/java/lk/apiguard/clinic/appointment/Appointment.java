package lk.apiguard.clinic.appointment;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The patient who created it. There is no way to change this later. */
    @Column(nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false)
    private Long doctorId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(length = 200)
    private String note;

    /** JPA needs an empty constructor to create the object from a table row. */
    protected Appointment() {
    }

    public Appointment(Long ownerId, Long doctorId, LocalDate date, String note) {
        this.ownerId = ownerId;
        update(doctorId, date, note);
    }

    public final void update(Long doctorId, LocalDate date, String note) {
        this.doctorId = doctorId;
        this.date = date;
        this.note = note;
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getNote() {
        return note;
    }
}
