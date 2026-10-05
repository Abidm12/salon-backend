package com.salon.staff;

import com.salon.common.DuplicateResourceException;
import com.salon.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StaffService {

    private final StaffRepository repository;

    public StaffService(StaffRepository repository) {
        this.repository = repository;
    }

    /** @param activeOnly when true, only active staff (handy for the booking-assignment dropdown) */
    public List<StaffResponse> list(boolean activeOnly) {
        List<Staff> staff = activeOnly
                ? repository.findByActiveTrueOrderByFullNameAsc()
                : repository.findAllByOrderByFullNameAsc();
        return staff.stream().map(StaffResponse::from).toList();
    }

    public StaffResponse get(Long id) {
        return StaffResponse.from(find(id));
    }

    @Transactional
    public StaffResponse create(StaffRequest request) {
        String phone = normalizePhone(request.phone());
        if (phone != null && repository.existsByPhone(phone)) {
            throw new DuplicateResourceException("A staff member with phone '" + phone + "' already exists");
        }
        Staff staff = new Staff();
        apply(staff, request, phone);
        return StaffResponse.from(repository.save(staff));
    }

    @Transactional
    public StaffResponse update(Long id, StaffRequest request) {
        Staff staff = find(id);
        String phone = normalizePhone(request.phone());
        if (phone != null && repository.existsByPhoneAndIdNot(phone, id)) {
            throw new DuplicateResourceException("A staff member with phone '" + phone + "' already exists");
        }
        apply(staff, request, phone);
        return StaffResponse.from(repository.save(staff));
    }

    @Transactional
    public StaffResponse setActive(Long id, boolean active) {
        Staff staff = find(id);
        staff.setActive(active);
        return StaffResponse.from(repository.save(staff));
    }

    /**
     * Hard delete. Once bookings reference staff (Phase 5) this must be blocked for staff
     * with bookings - deactivate instead.
     */
    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    // ---- helpers ----

    private Staff find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member " + id + " not found"));
    }

    private void apply(Staff staff, StaffRequest request, String phone) {
        staff.setFullName(request.fullName().trim());
        staff.setPhone(phone);
        staff.setDesignation(blankToNull(request.designation()));
        staff.setNotes(blankToNull(request.notes()));
        staff.setActive(request.active() == null || request.active());
    }

    private String normalizePhone(String phone) {
        return blankToNull(phone);
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
