package com.salon.catalog;

import com.salon.booking.BookingRepository;
import com.salon.common.DuplicateResourceException;
import com.salon.common.InvalidOperationException;
import com.salon.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ServiceCatalogService {

    private final SalonServiceRepository repository;
    private final BookingRepository bookingRepository;

    public ServiceCatalogService(SalonServiceRepository repository, BookingRepository bookingRepository) {
        this.repository = repository;
        this.bookingRepository = bookingRepository;
    }

    // ---- public ----

    public List<PublicServiceResponse> listPublic() {
        return repository.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .map(PublicServiceResponse::from)
                .toList();
    }

    // ---- admin ----

    public List<AdminServiceResponse> listAdmin() {
        return repository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(AdminServiceResponse::from)
                .toList();
    }

    public AdminServiceResponse getAdmin(Long id) {
        return AdminServiceResponse.from(find(id));
    }

    @Transactional
    public AdminServiceResponse create(ServiceRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A service named '" + name + "' already exists");
        }
        SalonService service = new SalonService();
        apply(service, request, name);
        return AdminServiceResponse.from(repository.save(service));
    }

    @Transactional
    public AdminServiceResponse update(Long id, ServiceRequest request) {
        SalonService service = find(id);
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("A service named '" + name + "' already exists");
        }
        apply(service, request, name);
        return AdminServiceResponse.from(repository.save(service));
    }

    @Transactional
    public AdminServiceResponse setActive(Long id, boolean active) {
        SalonService service = find(id);
        service.setActive(active);
        return AdminServiceResponse.from(repository.save(service));
    }

    /** Blocked once any booking uses the service - deactivate it instead. */
    @Transactional
    public void delete(Long id) {
        SalonService service = find(id);
        if (bookingRepository.existsByServiceId(id)) {
            throw new InvalidOperationException(
                    "This service has bookings and cannot be deleted. Deactivate it instead.");
        }
        repository.delete(service);
    }

    // ---- helpers ----

    private SalonService find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service " + id + " not found"));
    }

    private void apply(SalonService service, ServiceRequest request, String trimmedName) {
        service.setName(trimmedName);
        service.setDescription(request.description() == null ? null : request.description().trim());
        service.setDurationMinutes(request.durationMinutes());
        service.setPrice(request.price());
        service.setActive(request.active() == null || request.active());
        service.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
    }
}
