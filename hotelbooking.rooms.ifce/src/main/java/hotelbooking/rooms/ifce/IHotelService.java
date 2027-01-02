package hotelbooking.rooms.ifce;

import hotelbooking.model.Hotel;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.HotelRegistrationDTO;

import java.util.List;
import java.util.Optional;

public interface IHotelService {

    /**
     * Saves a hotel of this manager, with its numbered rooms.
     *
     * @throws hotelbooking.model.exception.HotelAlreadyExistsException if another hotel has this name
     */
    HotelDTO saveHotel(HotelRegistrationDTO hotelRegistrationDTO, Long managerId);

    HotelDTO findHotelDtoByName(String name);

    HotelDTO findHotelDtoById(Long id);

    /**
     * Call it inside a transaction, because the hotel loads its rooms only when they are used.
     */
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
