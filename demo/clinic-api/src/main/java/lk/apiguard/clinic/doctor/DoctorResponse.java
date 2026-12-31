package lk.apiguard.clinic.doctor;

/** The JSON that we send. The Doctor entity itself never leaves the service. */
public record DoctorResponse(Long id, String name, String speciality) {

    static DoctorResponse from(Doctor doctor) {
        return new DoctorResponse(doctor.getId(), doctor.getName(), doctor.getSpeciality());
    }
}
