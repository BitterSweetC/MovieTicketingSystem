package movies.ui;

import java.awt.BorderLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import movies.entity.Money;
import movies.entity.dto.FoodOrderDTO;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;
import movies.service.BookingSystem;
import movies.service.impl.FoodServiceImpl;

public final class FoodOrderDialog extends JDialog {
    private static final String PICKUP = "Counter pickup";
    private static final String SEAT_DELIVERY = "Delivery to my seat";
    private static final String SEAT_DELIVERY_DEADLINE = "Seat delivery orders close 15 minutes after showtime.";

    private final BookingSystem system;
    private final String customerId;
    private final BookingExtraVO ticket;
    private final boolean preferred;
    private final Runnable onOrderConfirmed;
    private boolean seatDeliveryRequested;

    private final JComboBox<FoodProviderVO> providers = new JComboBox<>();
    private final JPanel menu = new JPanel(new GridLayout(0, 2, 12, 6));
    private final JPanel fulfillmentRow = new JPanel(new BorderLayout(8, 0));
    private final JComboBox<String> fulfillmentOptions = new JComboBox<>();
    private final JLabel fulfillment = new JLabel("Loading providers…");
    private final JLabel total = new JLabel();
    private final JButton confirm = new JButton("Confirm order");
    private final JButton close = new JButton("Close");
    private final Map<MenuItemVO, JSpinner> quantities = new LinkedHashMap<>();

    public FoodOrderDialog(Frame owner, BookingSystem system, String customerId,
                           BookingExtraVO ticket, boolean preferred, boolean seatDeliveryRequested,
                           Runnable onOrderConfirmed) {
        super(owner, "Order food", true);
        this.system = system;
        this.customerId = customerId;
        this.ticket = ticket;
        this.preferred = preferred;
        this.onOrderConfirmed = onOrderConfirmed;
        this.seatDeliveryRequested = seatDeliveryRequested;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 6));
        heading.add(new JLabel(ticket.theaterName()));
        heading.add(providers);
        JLabel fulfillmentLabel = new JLabel("Fulfillment");
        fulfillmentLabel.setLabelFor(fulfillmentOptions);
        fulfillmentRow.add(fulfillmentLabel, BorderLayout.WEST);
        fulfillmentRow.add(fulfillmentOptions, BorderLayout.CENTER);
        fulfillmentOptions.setEnabled(false);
        fulfillmentRow.setVisible(false);
        heading.add(fulfillmentRow);
        heading.add(fulfillment);
        page.add(heading, BorderLayout.NORTH);
        page.add(new JScrollPane(menu), BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.add(total);
        actions.add(close);
        actions.add(confirm);
        page.add(actions, BorderLayout.SOUTH);
        setContentPane(page);
        setSize(560, 420);
        setLocationRelativeTo(owner);

        fulfillmentOptions.addActionListener(event -> updateFulfillment());
        close.addActionListener(event -> dispose());
        confirm.addActionListener(event -> order());
        confirm.setEnabled(false);
        updateTotal();
        MovieUiWork.run(page, () -> system.getFoodProviders(ticket.theaterId()), result -> {
            if (result == null || result.isEmpty()) {
                fulfillment.setText("No food providers are available for this theater.");
                return;
            }
            // Install the whole model before firing a selection event.
            providers.setModel(new javax.swing.DefaultComboBoxModel<>(result.toArray(FoodProviderVO[]::new)));
            if (seatDeliveryRequested) {
                result.stream().filter(provider -> "CONCESSION".equals(provider.fulfillmentType()))
                        .findFirst().ifPresent(providers::setSelectedItem);
            }
            providers.addActionListener(event -> loadMenu());
            loadMenu();
        });
    }

    private void loadMenu() {
        FoodProviderVO provider = (FoodProviderVO) providers.getSelectedItem();
        if (provider == null) {
            return;
        }
        loadFulfillmentOptions(provider);
        quantities.clear();
        menu.removeAll();
        menu.revalidate();
        menu.repaint();
        updateTotal();
        providers.setEnabled(false);
        confirm.setEnabled(false);
        MovieUiWork.run(menu, () -> system.getFoodMenu(ticket.theaterId(), provider.providerId()), items -> {
            providers.setEnabled(true);
            if (items == null) {
                return;
            }
            for (MenuItemVO item : items) {
                JSpinner quantity = new JSpinner(new SpinnerNumberModel(0, 0, 99, 1));
                quantity.addChangeListener(event -> updateTotal());
                quantities.put(item, quantity);
                menu.add(new JLabel(item.name() + "  $" + item.price()));
                menu.add(quantity);
            }
            if (items.isEmpty()) {
                menu.add(new JLabel("No items are available."));
            }
            menu.revalidate();
            menu.repaint();
            updateTotal();
        });
    }

    private void loadFulfillmentOptions(FoodProviderVO provider) {
        boolean canChooseDelivery = FoodServiceImpl.canDeliverToSeat(ticket, provider, LocalDateTime.now());
        String[] options = canChooseDelivery ? new String[]{PICKUP, SEAT_DELIVERY} : new String[]{PICKUP};
        fulfillmentOptions.setModel(new javax.swing.DefaultComboBoxModel<>(options));
        if (seatDeliveryRequested && canChooseDelivery) {
            fulfillmentOptions.setSelectedItem(SEAT_DELIVERY);
        }
        fulfillmentRow.setVisible(canChooseDelivery);
        seatDeliveryRequested = false;
        fulfillmentOptions.setEnabled(options.length > 1);
        updateFulfillment();
    }

    private boolean isSeatDeliverySelected() {
        return SEAT_DELIVERY.equals(fulfillmentOptions.getSelectedItem());
    }

    private void updateFulfillment() {
        FoodProviderVO provider = (FoodProviderVO) providers.getSelectedItem();
        if (provider == null) {
            return;
        }
        if (isSeatDeliverySelected()) {
            fulfillment.setText("Delivery to " + ticket.location() + " · " + SEAT_DELIVERY_DEADLINE);
        } else if ("CONCESSION".equals(provider.fulfillmentType())) {
            fulfillment.setText("Pickup at " + (provider.location().isBlank() ? provider.name() : provider.location()));
        } else if ("DRIVE_IN".equals(ticket.venueType())) {
            fulfillment.setText("Delivery to " + ticket.location());
        } else {
            fulfillment.setText("Delivery to " + ticket.pickupPoint());
        }
    }

    private void updateTotal() {
        Money subtotal = Money.ZERO;
        for (var entry : quantities.entrySet()) {
            subtotal = subtotal.plus(entry.getKey().price().times((Integer) entry.getValue().getValue()));
        }
        total.setText("Total: $" + FoodServiceImpl.applyDiscount(subtotal, preferred)
                + (preferred ? " (5% member discount)" : ""));
        confirm.setEnabled(quantities.values().stream().anyMatch(spinner -> (Integer) spinner.getValue() > 0));
    }

    private void order() {
        FoodProviderVO provider = (FoodProviderVO) providers.getSelectedItem();
        if (provider == null) {
            return;
        }
        Map<String, Integer> selected = new LinkedHashMap<>();
        quantities.forEach((item, spinner) -> {
            int quantity = (Integer) spinner.getValue();
            if (quantity > 0) {
                selected.put(item.name(), quantity);
            }
        });
        if (selected.isEmpty()) {
            return;
        }
        FoodOrderDTO request = new FoodOrderDTO(
                customerId, ticket.ticketId(), provider.providerId(), selected, isSeatDeliverySelected(), "CARD");
        confirm.setEnabled(false);
        close.setEnabled(false);
        providers.setEnabled(false);
        fulfillmentOptions.setEnabled(false);
        quantities.values().forEach(spinner -> spinner.setEnabled(false));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        MovieUiWork.run(menu, () -> system.orderFood(request), confirmation -> {
            if (confirmation != null) {
                String message = request.seatDelivery()
                        ? confirmation + "\n" + SEAT_DELIVERY_DEADLINE : confirmation;
                JOptionPane.showOptionDialog(this, message, "Order confirmation",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                        null, new Object[]{"OK"}, "OK");
                dispose();
                onOrderConfirmed.run();
                return;
            }
            close.setEnabled(true);
            providers.setEnabled(true);
            fulfillmentOptions.setEnabled(fulfillmentOptions.getItemCount() > 1);
            quantities.values().forEach(spinner -> spinner.setEnabled(true));
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            updateTotal();
        });
    }
}
