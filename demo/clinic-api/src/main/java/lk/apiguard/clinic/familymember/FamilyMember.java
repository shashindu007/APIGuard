package lk.apiguard.clinic.familymember;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "family_members")
public class FamilyMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The patient who created it. There is no way to change this later. */
    @Column(nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Relationship relationship;

    private Integer birthYear;

    @Column(length = 200)
    private String note;

    /** JPA needs an empty constructor to create the object from a table row. */
    protected FamilyMember() {
    }

    public FamilyMember(Long ownerId, String name, Relationship relationship, Integer birthYear, String note) {
        this.ownerId = ownerId;
        update(name, relationship, birthYear, note);
    }

    public final void update(String name, Relationship relationship, Integer birthYear, String note) {
        this.name = name;
        this.relationship = relationship;
        this.birthYear = birthYear;
        this.note = note;
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public Relationship getRelationship() {
        return relationship;
    }

    public Integer getBirthYear() {
        return birthYear;
    }

    public String getNote() {
        return note;
    }
}
