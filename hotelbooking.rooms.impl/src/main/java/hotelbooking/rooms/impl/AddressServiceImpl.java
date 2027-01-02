package hotelbooking.rooms.impl;

import hotelbooking.model.Address;
import hotelbooking.model.dto.AddressDTO;
import hotelbooking.model.exception.NotFoundException;
import hotelbooking.rooms.ifce.IAddressService;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;

/**
 * Provides the IAddressService service, see META-INF/component.xml.
 */
public class AddressServiceImpl implements IAddressService {

    private JpaTemplate jpaTemplate;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    @Override
    public Address saveAddress(AddressDTO addressDTO) {
        return jpaTemplate.txExpr(em -> {
            Address address = mapAddressDtoToAddress(addressDTO);
            em.persist(address);
            return address;
        });
    }

    @Override
    public AddressDTO findAddressById(Long id) {
        return jpaTemplate.txExpr(em -> mapAddressToAddressDto(requireAddress(em, id)));
    }

    @Override
    public Address updateAddress(AddressDTO addressDTO) {
        return jpaTemplate.txExpr(em -> {
            Address address = requireAddress(em, addressDTO.getId());
            address.setAddressLine(TextFormat.capitalise(addressDTO.getAddressLine()));
            address.setCity(TextFormat.capitalise(addressDTO.getCity()));
            address.setCountry(TextFormat.capitalise(addressDTO.getCountry()));
            return address;
        });
    }

    @Override
    public void deleteAddress(Long id) {
        jpaTemplate.tx(em -> em.remove(requireAddress(em, id)));
    }

    @Override
    public Address mapAddressDtoToAddress(AddressDTO dto) {
        return Address.builder()
                .addressLine(TextFormat.capitalise(dto.getAddressLine()))
                .city(TextFormat.capitalise(dto.getCity()))
                .country(TextFormat.capitalise(dto.getCountry()))
                .build();
    }

    @Override
    public AddressDTO mapAddressToAddressDto(Address address) {
        return AddressDTO.builder()
                .id(address.getId())
                .addressLine(address.getAddressLine())
                .city(address.getCity())
                .country(address.getCountry())
                .build();
    }

    private Address requireAddress(EntityManager em, Long id) {
        Address address = em.find(Address.class, id);
        if (address == null) {
            throw new NotFoundException("Address not found");
        }
        return address;
    }

}
