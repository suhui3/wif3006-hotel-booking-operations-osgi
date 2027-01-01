package hotelbooking.experience.ifce;

import hotelbooking.model.dto.ServiceRequestDTO;
import hotelbooking.model.dto.ServiceRequestSubmissionDTO;
import hotelbooking.model.enums.ServiceRequestStatus;

import java.util.List;

public interface IServiceRequestService {

    List<ServiceRequestDTO> findByBookingForCustomer(Long bookingId, Long customerId);

    ServiceRequestDTO createForCustomer(
            Long bookingId, Long customerId, ServiceRequestSubmissionDTO submission);

    List<ServiceRequestDTO> findByStaffHotel(Long staffUserId);

    ServiceRequestDTO updateStatus(
            Long requestId, Long staffUserId, ServiceRequestStatus newStatus);
}
