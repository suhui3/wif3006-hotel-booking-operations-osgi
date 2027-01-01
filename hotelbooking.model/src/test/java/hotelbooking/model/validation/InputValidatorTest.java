package hotelbooking.model.validation;

import hotelbooking.model.dto.AddressDTO;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.PaymentDetailsDTO;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.dto.UserRegistrationDTO;
import hotelbooking.model.enums.FpxBank;
import hotelbooking.model.enums.PaymentMethod;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.enums.WalletProvider;
import hotelbooking.model.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InputValidatorTest {

    // Boundary values: 6 to 20 characters
    @Test
    void passwordLengthIsChecked() {
        assertEquals(Set.of("password"), invalidFields(registration("12345")));
        assertEquals(Set.of(), invalidFields(registration("123456")));
        assertEquals(Set.of(), invalidFields(registration("1".repeat(20))));
        assertEquals(Set.of("password"), invalidFields(registration("1".repeat(21))));
    }

    @Test
    void messageCanBeShownToTheUser() {
        InvalidInputException e = assertThrows(InvalidInputException.class, () -> InputValidator.requireValid(registration("12345")));

        assertEquals("Password must be between 6 to 20 characters", e.getMessage());
    }

    @Test
    void nestedFieldsAreChecked() {
        HotelDTO hotel = HotelDTO.builder().name("Camel").addressDTO(new AddressDTO(null, "Street 1", "B3rlin", "Germany"))
                .roomDTOs(List.of(new RoomDTO(null, null, RoomType.SINGLE, -1, 100.0))).build();

        assertEquals(Set.of("addressDTO.city", "roomDTOs[0].roomCount"), invalidFields(hotel));
    }

    @Test
    void typeWithRoomsNeedsAPriceAboveZero() {
        assertEquals(Set.of("priceSetForRooms"), invalidFields(room(5, 0.0)));
        assertEquals(Set.of(), invalidFields(room(5, 0.01)));
        assertEquals(Set.of(), invalidFields(room(0, 0.0)));
        assertEquals(Set.of("roomCount", "pricePerNight"), invalidFields(room(null, null)));
    }

    @Test
    void onlyTheFieldsOfTheChosenPaymentMethodAreChecked() {
        assertEquals(Set.of("fpxBank"), invalidFields(PaymentDetailsDTO.builder().paymentMethod(PaymentMethod.FPX).build()));
        assertEquals(Set.of(), invalidFields(PaymentDetailsDTO.builder().paymentMethod(PaymentMethod.FPX).fpxBank(FpxBank.CIMB).build()));
        assertEquals(Set.of(), invalidFields(PaymentDetailsDTO.builder().paymentMethod(PaymentMethod.E_WALLET)
                .walletProvider(WalletProvider.BOOST).walletPhone("0123456789").build()));
        assertEquals(Set.of("cardholderName", "cardNumber", "expirationDate", "cvc"), invalidFields(new PaymentDetailsDTO()));
    }

    @Test
    void cardIsCheckedUntilTheEndOfItsLastMonth() {
        assertEquals(Set.of(), invalidFields(card("4111111111111111", YearMonth.now())));
        assertEquals(Set.of("expirationDate"), invalidFields(card("4111111111111111", YearMonth.now().minusMonths(1))));
        assertEquals(Set.of("cardNumber"), invalidFields(card("4111111111111112", YearMonth.now())));
    }

    private Set<String> invalidFields(Object input) {
        try {
            InputValidator.requireValid(input);
            return Set.of();
        } catch (InvalidInputException e) {
            return e.getFieldErrors().keySet();
        }
    }

    private UserRegistrationDTO registration(String password) {
        return UserRegistrationDTO.builder().username("test@hotel.com").password(password).name("Test").lastName("Guest").build();
    }

    private RoomDTO room(Integer roomCount, Double price) {
        return new RoomDTO(null, null, RoomType.SUITE, roomCount, price);
    }

    private PaymentDetailsDTO card(String cardNumber, YearMonth expiry) {
        return PaymentDetailsDTO.builder().cardholderName("Test Guest").cardNumber(cardNumber).cvc("123")
                .expirationDate(expiry.format(DateTimeFormatter.ofPattern("MM/yy"))).build();
    }

}
