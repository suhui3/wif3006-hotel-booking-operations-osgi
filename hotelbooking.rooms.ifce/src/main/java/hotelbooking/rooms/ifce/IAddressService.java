package hotelbooking.rooms.ifce;

import hotelbooking.model.Address;
import hotelbooking.model.dto.AddressDTO;

public interface IAddressService {

    Address saveAddress(AddressDTO addressDTO);

    AddressDTO findAddressById(Long id);

    Address updateAddress(AddressDTO addressDTO);

    void deleteAddress(Long id);

    Address mapAddressDtoToAddress(AddressDTO dto);

    AddressDTO mapAddressToAddressDto(Address address);


}
