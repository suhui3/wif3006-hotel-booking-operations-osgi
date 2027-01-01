package hotelbooking.model.dto;

import hotelbooking.model.enums.LoyaltyTier;

public record LoyaltySummary(long balance, long lifetimePoints, LoyaltyTier tier) {
}
