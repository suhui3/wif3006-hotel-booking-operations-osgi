package hotelbooking.experience.ifce;

import hotelbooking.model.dto.HotelAvailabilityDTO;

import java.util.List;

public interface IHotelRankingService {

    /**
     * Adds the average rating, review count and weighted score to each hotel. If the reviews cannot be loaded, the
     * hotels are left without them, so the search still works.
     */
    void enrichWithReviewData(List<HotelAvailabilityDTO> hotels);

    /**
     * Sorts hotels that already have their review data, best score first. Keeps the existing order if a score is missing.
     */
    void rankRecommended(List<HotelAvailabilityDTO> hotels);

    boolean hasValidConfiguration();

}
