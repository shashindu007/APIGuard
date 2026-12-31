package lk.apiguard.clinic.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reports")
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The patient who created it. There is no way to change this later. */
    @Column(nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, length = 100)
    private String title;

    /** Without a length, the column holds only 255 letters. */
    @Column(nullable = false, length = 2000)
    private String content;

    /** JPA needs an empty constructor to create the object from a table row. */
    protected Report() {
    }

    public Report(Long ownerId, String title, String content) {
        this.ownerId = ownerId;
        this.title = title;
        this.content = content;
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }
}
