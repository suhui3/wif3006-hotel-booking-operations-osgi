package hotelbooking.rooms.ifce;

import hotelbooking.model.dto.PricingSettingsDTO;

/**
 * The pricing rules that a manager sets for a hotel.
 */
public interface IPricingSettingsService {

    /**
     * The rules used to price a stay. A hotel without saved rules gets no surcharges and no discount.
     */
    PricingSettingsDTO findSettings(Long hotelId);

    /**
     * Saves the percentages and replaces all peak seasons of the hotel. If any value is invalid, nothing is saved.
     * The long-stay minimum is not changed.
     *
     * @throws hotelbooking.model.exception.NotFoundException if the manager does not own the hotel
     * @throws hotelbooking.model.exception.InvalidPricingException if a value is invalid or seasons overlap
     */
    void saveSettings(Long hotelId, Long managerId, PricingSettingsDTO settings);

}
