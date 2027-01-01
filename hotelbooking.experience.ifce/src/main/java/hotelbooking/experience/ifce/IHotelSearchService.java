package hotelbooking.experience.ifce;

import hotelbooking.model.Hotel;
import hotelbooking.model.dto.HotelAvailabilityDTO;
import hotelbooking.model.dto.HotelSearchCriteria;

import java.time.LocalDate;
import java.util.List;

public interface IHotelSearchService {

    List<HotelAvailabilityDTO> findAvailableHotelsByCityAndDate(String city, LocalDate checkinDate, LocalDate checkoutDate);

    List<HotelAvailabilityDTO> findAvailableHotelsByCityAndDate(
            String city, LocalDate checkinDate, LocalDate checkoutDate, boolean recommended);

    List<HotelAvailabilityDTO> findAvailableHotelsByCityAndDate(
            String city, LocalDate checkinDate, LocalDate checkoutDate,
            boolean recommended, HotelSearchCriteria criteria);

    HotelAvailabilityDTO findAvailableHotelById(Long hotelId, LocalDate checkinDate, LocalDate checkoutDate);

    HotelAvailabilityDTO mapHotelToHotelAvailabilityDto(Hotel hotel, LocalDate checkinDate, LocalDate checkoutDate);
}
