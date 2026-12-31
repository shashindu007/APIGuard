package lk.apiguard.clinic.doctor;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    public List<DoctorResponse> findAll() {
        // A database does not promise any order unless we ask for one.
        return doctorRepository.findAll(Sort.by("id")).stream()
                .map(DoctorResponse::from)
                .toList();
    }
}
