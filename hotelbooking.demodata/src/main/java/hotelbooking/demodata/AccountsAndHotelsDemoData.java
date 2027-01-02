package hotelbooking.demodata;

import hotelbooking.login.ifce.IPasswordHasher;
import hotelbooking.model.Address;
import hotelbooking.model.Admin;
import hotelbooking.model.Customer;
import hotelbooking.model.Hotel;
import hotelbooking.model.HotelManager;
import hotelbooking.model.Role;
import hotelbooking.model.Room;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.Staff;
import hotelbooking.model.User;
import hotelbooking.model.enums.HousekeepingStatus;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IRoomNumbering;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The accounts, hotels and numbered rooms of the Spring Boot demo data. It runs only if the database has no roles yet, so
 * that a restart does not add them again.
 */
public class AccountsAndHotelsDemoData {

    static final String SMALL_HOTEL = "Camel Boutique Hotel Berlin";

    private final Map<RoleType, Role> roles = new EnumMap<>(RoleType.class);

    private JpaTemplate jpaTemplate;
    private IPasswordHasher passwordHasher;
    private IRoomNumbering roomNumbering;

    private EntityManager em;
    private String password;

    public void setJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void setPasswordHasher(IPasswordHasher passwordHasher) {
        this.passwordHasher = passwordHasher;
    }

    public void setRoomNumbering(IRoomNumbering roomNumbering) {
        this.roomNumbering = roomNumbering;
    }

    public void activate() {
        jpaTemplate.tx(em -> {
            if (em.createQuery("SELECT COUNT(r) FROM Role r", Long.class).getSingleResult() > 0) {
                System.out.println("Demo data: already in the database");
                return;
            }
            this.em = em;
            create();
            System.out.println("Demo data: created the accounts, hotels and rooms");
        });
    }

    private void create() {
        for (RoleType roleType : RoleType.values()) {
            Role role = new Role(roleType);
            em.persist(role);
            roles.put(roleType, role);
        }

        // Hashing is slow on purpose, so all accounts with the password "1" share one hash
        password = passwordHasher.hash("1");

        em.persist(Admin.builder().user(newUser("admin@hotel.com", "Admin", "Admin", RoleType.ADMIN)).build());
        HotelManager manager1 = addManager("manager1@hotel.com", "John", "Doe");
        HotelManager manager2 = addManager("manager2@hotel.com", "Max", "Mustermann");
        addCustomer("customer1@hotel.com", "Kaya Alp", "Koker");
        addCustomer("customer2@hotel.com", "Erika", "Musterfrau");
        addCustomer("guest1@hotel.com", "Aisha", "Rahman");
        addCustomer("guest2@hotel.com", "Daniel", "Lee");
        addCustomer("guest3@hotel.com", "Priya", "Nair");
        addCustomer("guest4@hotel.com", "Marco", "Rossi");
        addCustomer("loyalty@hotel.com", "Loyalty", "Guest").getUser().setPassword(passwordHasher.hash("demo123"));

        // The numbers of rooms and the prices are in the order Single, Double, Deluxe, Suite
        Hotel swissotel = addHotel(manager1, "Swissotel The Bosphorus Istanbul", "Acısu Sokağı No:19, 34357",
                "Istanbul", "Turkey", new int[]{35, 45, 12, 5}, new double[]{370, 459, 620, 1150});
        Hotel fourSeasons = addHotel(manager1, "Four Seasons Hotel Istanbul", "Çırağan Cd. No:28, 34349 Beşiktaş",
                "Istanbul", "Turkey", new int[]{25, 30, 10, 4}, new double[]{700, 890, 1200, 2100});
        Hotel ciragan = addHotel(manager1, "Ciragan Palace Kempinski Istanbul", "Çırağan Cd. No:32, 34349 Beşiktaş",
                "Istanbul", "Turkey", new int[]{30, 75, 15, 6}, new double[]{691, 800, 1050, 1900});
        Hotel adlon = addHotel(manager2, "Hotel Adlon Kempinski Berlin", "Unter den Linden 77",
                "Berlin", "Germany", new int[]{25, 15, 8, 3}, new double[]{120, 250, 380, 750});
        Hotel ritzCarlton = addHotel(manager2, "The Ritz-Carlton Berlin", "Potsdamer Platz 3, Mitte, 10785",
                "Berlin", "Germany", new int[]{50, 50, 15, 5}, new double[]{300, 400, 560, 980});
        // This hotel has no suites
        Hotel interContinental = addHotel(manager2, "InterContinental Berlin", "Budapester Str. 2, Mitte, 10787",
                "Berlin", "Germany", new int[]{45, 25, 10, 0}, new double[]{179, 256, 340, 0});
        // A small hotel, so that a room type sells out with a few bookings
        Hotel camel = addHotel(manager2, SMALL_HOTEL, "Rosenthaler Str. 40, Mitte, 10178",
                "Berlin", "Germany", new int[]{4, 4, 2, 1}, new double[]{100, 160, 240, 400});
        markDirty(camel, Set.of("102", "203", "301"));

        // The small hotel has two, to show two staff members working on the same room
        addStaff("staff1@hotel.com", "Anna", "Schmidt", camel);
        addStaff("staff2@hotel.com", "Lukas", "Weber", camel);
        addStaff("staff3@hotel.com", "Mia", "Fischer", adlon);
        addStaff("staff4@hotel.com", "Jonas", "Wagner", ritzCarlton);
        addStaff("staff5@hotel.com", "Lena", "Becker", interContinental);
        addStaff("staff6@hotel.com", "Elif", "Yilmaz", swissotel);
        addStaff("staff7@hotel.com", "Emre", "Demir", fourSeasons);
        addStaff("staff8@hotel.com", "Zeynep", "Kaya", ciragan);
    }

    private User newUser(String username, String name, String lastName, RoleType roleType) {
        return User.builder().username(username).password(password).name(name).lastName(lastName).role(roles.get(roleType)).build();
    }

    private HotelManager addManager(String username, String name, String lastName) {
        HotelManager manager = HotelManager.builder().user(newUser(username, name, lastName, RoleType.HOTEL_MANAGER)).build();
        em.persist(manager);
        return manager;
    }

    private Customer addCustomer(String username, String name, String lastName) {
        Customer customer = Customer.builder().user(newUser(username, name, lastName, RoleType.CUSTOMER)).build();
        em.persist(customer);
        return customer;
    }

    private void addStaff(String username, String name, String lastName, Hotel hotel) {
        User user = newUser(username, name, lastName, RoleType.HOTEL_STAFF);
        em.persist(user);
        em.persist(Staff.builder().user(user).hotel(hotel).build());
    }

    private Hotel addHotel(HotelManager manager, String name, String addressLine, String city, String country,
                           int[] roomCounts, double[] prices) {
        Hotel hotel = Hotel.builder().name(name).hotelManager(manager)
                .address(Address.builder().addressLine(addressLine).city(city).country(country).build()).build();
        for (RoomType roomType : RoomType.values()) {
            hotel.getRooms().add(Room.builder().hotel(hotel).roomType(roomType).pricePerNight(prices[roomType.ordinal()]).build());
        }
        em.persist(hotel);

        Set<String> usedNumbers = new HashSet<>();
        for (RoomType roomType : RoomType.values()) {
            for (String number : roomNumbering.nextNumbers(roomType, roomCounts[roomType.ordinal()], usedNumbers)) {
                em.persist(RoomUnit.builder().hotel(hotel).roomType(roomType).roomNumber(number).build());
                usedNumbers.add(number);
            }
        }
        return hotel;
    }

    private void markDirty(Hotel hotel, Set<String> roomNumbers) {
        em.createQuery("SELECT u FROM RoomUnit u WHERE u.hotel = :hotel AND u.roomNumber IN :roomNumbers", RoomUnit.class)
                .setParameter("hotel", hotel).setParameter("roomNumbers", roomNumbers)
                .getResultStream().forEach(unit -> unit.setHousekeepingStatus(HousekeepingStatus.DIRTY));
    }

}
