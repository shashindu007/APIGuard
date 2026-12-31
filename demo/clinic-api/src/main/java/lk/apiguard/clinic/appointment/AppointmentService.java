package lk.apiguard.clinic.appointment;

import java.util.List;

import lk.apiguard.clinic.bug.Bug;
import lk.apiguard.clinic.bug.BugSwitches;
import lk.apiguard.clinic.doctor.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The first parameter is always the logged-in user. */
@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final BugSwitches bugs;

    public AppointmentService(AppointmentRepository appointmentRepository, DoctorRepository doctorRepository,
            BugSwitches bugs) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.bugs = bugs;
    }

    public AppointmentResponse create(Long ownerId, AppointmentRequest request) {
        checkDoctorExists(request.doctorId());
        Appointment appointment = new Appointment(ownerId, request.doctorId(), request.date(), request.note());
        return AppointmentResponse.from(appointmentRepository.save(appointment));
    }

    public List<AppointmentResponse> list(Long ownerId) {
        return appointmentRepository.findByOwnerIdOrderById(ownerId).stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    /** A patient may search only with their own ID. */
    public List<AppointmentResponse> search(Long ownerId, Long patientId) {
        if (!bugs.isOn(Bug.B09) && !patientId.equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return list(patientId);
    }

    public AppointmentResponse get(Long ownerId, Long id) {
        Appointment appointment = bugs.isOn(Bug.B01) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        return AppointmentResponse.from(appointment);
    }

    public AppointmentResponse update(Long ownerId, Long id, AppointmentRequest request) {
        Appointment appointment = bugs.isOn(Bug.B02) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        checkDoctorExists(request.doctorId());
        appointment.update(request.doctorId(), request.date(), request.note());
        return AppointmentResponse.from(appointmentRepository.save(appointment));
    }

    public void delete(Long ownerId, Long id) {
        Appointment appointment = bugs.isOn(Bug.B03) ? findWithoutOwnerCheck(id) : findOwn(ownerId, id);
        appointmentRepository.delete(appointment);
    }

    /** The owner check. Another patient's record gives the same 404 as a record that does not exist. */
    private Appointment findOwn(Long ownerId, Long id) {
        return appointmentRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** A bug on purpose: any logged-in patient gets the record. */
    private Appointment findWithoutOwnerCheck(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void checkDoctorExists(Long doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This doctor does not exist.");
        }
    }
}
