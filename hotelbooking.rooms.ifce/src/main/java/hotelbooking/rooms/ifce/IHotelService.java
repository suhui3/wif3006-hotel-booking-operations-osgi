package hotelbooking.rooms.ifce;

import hotelbooking.model.Hotel;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.HotelRegistrationDTO;

import java.util.List;
import java.util.Optional;

public interface IHotelService {

    Hotel saveHotel(HotelRegistrationDTO hotelRegistrationDTO);

    HotelDTO findHotelDtoByName(String name);

    HotelDTO findHotelDtoById(Long id);

    Optional<Hotel> findHotelById(Long id);

    List<HotelDTO> findAllHotels();

    HotelDTO updateHotel(HotelDTO hotelDTO);

    /**
     * @throws IllegalStateException if the hotel has bookings. The message can be shown to the user.
     */
    void deleteHotelById(Long id);

    List<Hotel> findAllHotelsByManagerId(Long managerId);

    List<HotelDTO> findAllHotelDtosByManagerId(Long managerId);

    HotelDTO findHotelByIdAndManagerId(Long hotelId, Long managerId);

    HotelDTO updateHotelByManagerId(HotelDTO hotelDTO, Long managerId);

    /**
     * @throws IllegalStateException if the hotel has bookings. The message can be shown to the user.
     */
    void deleteHotelByIdAndManagerId(Long hotelId, Long managerId);

    HotelDTO mapHotelToHotelDto(Hotel hotel);

}
