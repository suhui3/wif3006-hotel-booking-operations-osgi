package hotelbooking.experience.ifce;

import hotelbooking.model.dto.HotelReviewSummaryDTO;
import hotelbooking.model.dto.ReviewDTO;
import hotelbooking.model.dto.ReviewEligibilityDTO;
import hotelbooking.model.dto.ReviewPageDTO;
import hotelbooking.model.dto.ReviewSubmissionDTO;

public interface IReviewService {

    HotelReviewSummaryDTO getHotelReviewSummary(Long hotelId);

    /**
     * @param page the first page is 1. A page that does not exist gives the nearest one.
     */
    ReviewPageDTO getHotelReviews(Long hotelId, int page);

    ReviewEligibilityDTO getReviewEligibility(Long bookingId, Long customerId);

    ReviewDTO submitReview(Long bookingId, Long customerId, ReviewSubmissionDTO submission);
}
