package movies.service.impl;

import java.util.Objects;
import java.util.HashMap;
import java.util.StringJoiner;
import movies.entity.vo.FoodOrderHistoryVO;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import movies.dao.FoodProviderDao;
import movies.entity.Money;
import movies.entity.dto.FoodOrderDTO;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;
import movies.exception.BookingException;
import movies.service.FoodService;
import movies.service.PaymentService;

public final class FoodServiceImpl implements FoodService {
    private final FoodProviderDao providers;
    private final MemberServices members;
    private final PaymentService payments;

    public FoodServiceImpl(FoodProviderDao providers, MemberServices members, PaymentService payments) {
        this.providers = providers;
        this.members = members;
        this.payments = payments;
    }

    @Override
    public List<FoodProviderVO> getProviders(String theaterId) {
        return members.read(connection -> providers.findByTheater(connection, theaterId));
    }

    @Override
    public List<MenuItemVO> getMenu(String theaterId, String providerId) {
        return members.read(connection -> {
            requireProvider(connection, theaterId, providerId);
            return providers.findMenu(connection, providerId);
        });
    }

    @Override
    public String order(FoodOrderDTO request) {
        return members.inTransaction(connection -> {
            BookingExtraVO ticket = members.requireTicket(connection, request.customerId(), request.ticketId());
            members.lockConfirmedBooking(connection, request.customerId(), ticket.bookingId());
            FoodProviderVO provider = requireProvider(connection, ticket.theaterId(), request.providerId());
            String destination = destination(ticket, provider, request.seatDelivery());

            Map<String, Money> prices = new HashMap<>();
            for (MenuItemVO item : providers.findMenu(connection, provider.providerId())) {
                if (prices.containsKey(item.name())) {
                    throw new IllegalStateException("Duplicate menu item: " + item.name());
                }
                prices.put(item.name(), Objects.requireNonNull(item.price()));
            }
            if (request.quantities().isEmpty()) {
                throw new BookingException("Select at least one menu item.");
            }
            Money subtotal = Money.ZERO;
            StringJoiner items = new StringJoiner("\n");
            for (Map.Entry<String, Integer> item : request.quantities().entrySet()) {
                Money price = prices.get(item.getKey());
                int quantity = item.getValue();
                if (price == null || quantity < 1 || quantity > 99) {
                    throw new BookingException("Invalid menu item or quantity.");
                }
                subtotal = subtotal.plus(price.times(quantity));
                items.add(quantity + " x " + item.getKey());
            }

            boolean preferred = members.getCustomer(connection, request.customerId()).level() == 1;
            Money total = applyDiscount(subtotal, preferred);
            String reference = payments.pay(total, request.paymentMethod());
            providers.insertOrder(connection, ticket.bookingId(),
                    new FoodOrderHistoryVO(items.toString(), total, destination, reference,
                            preferred ? subtotal.minus(total) : null));
            return "Order confirmed (" + reference + ")\nTotal: $" + total + "\n" + destination;
        });
    }

    public static Money applyDiscount(Money subtotal, boolean preferred) {
        return preferred ? Money.of(subtotal.getAmount().multiply(new BigDecimal("0.95"))) : subtotal;
    }

    private FoodProviderVO requireProvider(Connection connection, String theaterId, String providerId) throws SQLException {
        for (FoodProviderVO provider : providers.findByTheater(connection, theaterId)) {
            if (provider.providerId().equals(providerId)) {
                return provider;
            }
        }
        throw new BookingException("That food provider does not serve this theater.");
    }

    // Seat Delivery is a seat service, so it has the same window as the others: from the start of the show up to, not including, start + 15 minutes.
    public static boolean canDeliverToSeat(BookingExtraVO ticket, FoodProviderVO provider, LocalDateTime now) {
        boolean indoorConcession = "INDOOR".equals(ticket.venueType()) && "CONCESSION".equals(provider.fulfillmentType());
        boolean luxurySeat = "LUXURY".equals(ticket.seatCategory());
        boolean showHasStarted = !now.isBefore(ticket.startTime());
        boolean beforeDeliveryCloses = now.isBefore(ticket.startTime().plusMinutes(15));
        return indoorConcession && luxurySeat && showHasStarted && beforeDeliveryCloses;
    }

    private String destination(BookingExtraVO ticket, FoodProviderVO provider, boolean seatDelivery) {
        boolean concession = "CONCESSION".equals(provider.fulfillmentType());
        if (seatDelivery) {
            if (!canDeliverToSeat(ticket, provider, members.currentTime())) {
                throw new BookingException("Seat delivery is available for indoor Luxury tickets during the first 15 minutes of the show.");
            }
            return "Delivery to " + ticket.location();
        }
        if (concession) {
            return "Pickup at " + (provider.location() == null || provider.location().trim().isEmpty() ? provider.name() : provider.location());
        }
        if ("DRIVE_IN".equals(ticket.venueType())) {
            return "Delivery to " + ticket.location();
        }
        if (ticket.pickupPoint() != null && !ticket.pickupPoint().trim().isEmpty()) {
            return "Delivery to " + ticket.pickupPoint();
        }
        throw new BookingException("This screening area has no food pickup point.");
    }

    @Override
    public List<FoodOrderHistoryVO> findFoodOrders(String customerId, String bookingId) {
        return members.read(connection -> providers.findOrders(connection, customerId, bookingId));
    }
}
